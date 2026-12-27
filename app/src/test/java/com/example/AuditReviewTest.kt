package com.example

import com.example.ai.AuditReview
import com.example.ai.AuditGuide
import com.example.ai.AuditPhase
import com.example.domain.ActivationSimulatorEngine
import com.example.domain.CrossRefAndAuditEngine
import com.example.model.*
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class AuditReviewTest {
    private val scenes = (0 until 196).map { id ->
        STEntry(uid = id, comment = "Arc / Scene $id", position = 1,
            key = listOf("Academy", "Citadel"),
            content = "An intentional common scene introduction. ".repeat(55) + "Unique ending $id.")
    }
    private val project = UniverseProject(lorebook = STLorebookRoot(entries = scenes, tokenBudget = 12000))

    @Test fun differentScenesWithSharedPathKeysAndOpeningDoNotSuggestMerges() {
        val book = project.copy(lorebook = project.lorebook.copy(entries = scenes.take(11)))
        val issues = CrossRefAndAuditEngine.runCanonAudit(book, AuditOptions(profile = AuditRuntimeProfile.LUMIVERSE))
        assertFalse(issues.any { it.category in setOf(IssueCategory.REDUNDANT_ENTRY, IssueCategory.OVERSIZED_NPC, IssueCategory.GREETING_OVERFLOW) })
        assertTrue(issues.any { it.category == IssueCategory.HEAVY_ENTRY && it.description.contains("12,000") })
        val copies = book.copy(lorebook = book.lorebook.copy(entries = scenes.take(3).map { it.copy(content = "Same factual text.") }))
        val duplicate = CrossRefAndAuditEngine.runCanonAudit(copies).single { it.category == IssueCategory.REDUNDANT_ENTRY }
        assertEquals(AuditFixSafety.ADVISORY, duplicate.fixSafety)
        assertEquals(copies, CrossRefAndAuditEngine.repairCanonIssue(copies, duplicate))
    }

    @Test fun everyEntryReachesAReviewBatchWithItsEndingAndNoSampleRules() {
        val batches = AuditReview.batches(scenes)
        assertEquals(scenes, batches.flatten())
        assertTrue(batches.size > 1)
        val last = AuditReview.context(project, batches.last())
        assertTrue(last.contains("Unique ending 195."))
        assertFalse(last.contains("Chrono-resonance"))
        assertTrue(AuditReview.comparisons(batches).any { it.contains(scenes.first()) && it.contains(scenes.last()) })
        val ownRules = project.copy(wizardState = PremiseWizardState(hardRules = "The river never freezes."))
        assertTrue(AuditReview.context(ownRules, scenes.take(1)).contains("river never freezes"))
    }

    @Test fun evidenceIsValidatedAndModelCommandsAreInert() {
        val issue = JSONObject().put("entryUid", 0).put("category", "BROAD_KEY")
            .put("quote", "Unique ending 0.").put("reason", "Check context")
            .put("suggestion", "Test a near miss").put("autoFixAction", "DELETE_REDUNDANT_ENTRY")
        val result = JSONObject().put("issues", JSONArray().put(issue))
        val parsed = AuditReview.parse(result, scenes).single()
        assertEquals("ADVISORY_ONLY", parsed.autoFixAction)
        assertTrue(parsed.isAiDetected)
        assertThrows(IllegalArgumentException::class.java) {
            AuditReview.parse(result, scenes, AuditPhase.COMPARISON)
        }
        issue.put("category", "CONTRADICTION")
        assertThrows(IllegalArgumentException::class.java) { AuditReview.parse(result, scenes) }
        issue.put("category", "BROAD_KEY")
        issue.put("quote", "fabricated")
        assertThrows(IllegalArgumentException::class.java) { AuditReview.parse(result, scenes) }
        issue.put("entryUid", 8000)
        assertThrows(IllegalStateException::class.java) { AuditReview.parse(result, scenes) }
    }

    @Test fun phaseGuidanceSelectsRelevantTopicsAndRuntime() {
        val entryGuide = AuditGuide.forPhase(AuditRuntimeProfile.LUMIVERSE, AuditPhase.ENTRY_REVIEW)
        assertTrue(entryGuide.contains("exclude_greeting"))
        assertTrue(entryGuide.contains("A scene with dialogue"))
        assertFalse(entryGuide.contains("WRITING:"))

        val comparisonGuide = AuditGuide.forPhase(AuditRuntimeProfile.LUMIVERSE, AuditPhase.COMPARISON)
        assertTrue(comparisonGuide.contains("evidence from both entries"))
        assertFalse(comparisonGuide.contains("ORGANIZATION:"))

        val adviceGuide = AuditGuide.forPhase(AuditRuntimeProfile.SILLYTAVERN, AuditPhase.FINDING_ADVICE)
        assertTrue(adviceGuide.contains("WRITING:"))
        assertFalse(adviceGuide.contains("exclude_greeting"))
    }

    @Test fun greetingExclusionOnlyAffectsTheGreetingScan() {
        val entry = scenes.first().copy(key = listOf("citadel"), excludeGreeting = true, content = "A city")
        val book = project.copy(lorebook = project.lorebook.copy(entries = listOf(entry)))
        assertTrue(ActivationSimulatorEngine.simulateActivation(book, "citadel", isGreetingTurn = true).activatedSteps.isEmpty())
        assertEquals(1, ActivationSimulatorEngine.simulateActivation(book, "citadel").activatedSteps.size)
    }

    @Test fun describeOmitsDefaultNoiseAndPreservesNonDefaultFields() {
        val obj = JSONObject(AuditReview.describe(scenes.first()))
        assertEquals(0, obj.getInt("uid"))
        assertEquals("Arc / Scene 0", obj.getString("title"))
        assertTrue(obj.has("estimatedTokens"))
        assertFalse(obj.has("constant"))
        assertFalse(obj.has("excludeGreeting"))
        assertFalse(obj.has("sticky"))

        val custom = scenes.first().copy(constant = true, excludeGreeting = true, sticky = 3, group = "deck")
        val customObj = JSONObject(AuditReview.describe(custom))
        assertTrue(customObj.getBoolean("constant"))
        assertTrue(customObj.getBoolean("excludeGreeting"))
        assertEquals(3, customObj.getInt("sticky"))
        assertEquals("deck", customObj.getString("group"))
    }

    @Test fun parseAuditAiFixJsonHandlesStructuredEditAndPlainFallback() {
        val entry = scenes.first().copy(key = listOf("old phrase", "citadel"), content = "Old intro text.")
        val json = """{"verdict":"SUGGESTED_CHANGE","explanation":"Trim fluff.","revisedContent":"Tight text.","revisedKeys":["citadel"]}"""
        val draft = com.example.ai.GeminiLoreService.parseAuditAiFixJson(entry, json, "Thought trace")
        assertEquals("SUGGESTED_CHANGE", draft.verdict)
        assertEquals("Trim fluff.", draft.explanation)
        assertEquals("Tight text.", draft.revisedContent)
        assertEquals(listOf("citadel"), draft.revisedKeys)
        assertEquals("Thought trace", draft.reasoningText)

        val fallback = com.example.ai.GeminiLoreService.parseAuditAiFixJson(entry, "Keep as written. Looks balanced.", "")
        assertEquals("ADVICE", fallback.verdict)
        assertNull(fallback.revisedContent)
        assertNull(fallback.revisedKeys)
        assertTrue(fallback.explanation.contains("Keep as written"))
    }

    @Test fun buildAuditPhasesSplitsLargeBookIntoOrderedNonOverlappingPhasesStartingAtEntryOne() {
        val primary = AuditReview.batches(scenes)
        val comparisons = AuditReview.comparisons(primary)
        val phases = AuditReview.buildAuditPhases(primary, comparisons)
        val scanPhases = phases.filterNot { it.isComparison }

        assertTrue(scanPhases.size >= 2)
        assertEquals(1, scanPhases.first().startEntry)
        assertEquals(scenes.size, scanPhases.last().endEntry)
        assertEquals(primary.indices.toList(), scanPhases.flatMap { it.batchIndices })
        for (i in 1 until scanPhases.size) {
            assertEquals(scanPhases[i - 1].endEntry + 1, scanPhases[i].startEntry)
        }
        assertTrue(phases.last().isComparison)
        assertEquals("Cross-Check", phases.last().label)
    }

    @Test fun buildAuditPhasesScalesBeyondFivePhasesForMegaLorebooks() {
        val primary = AuditReview.batches(scenes)
        val phases = AuditReview.buildAuditPhases(primary, emptyList(), targetTokensPerPhase = 12000)
        assertTrue("Expected >5 scan phases for high token budget, got ${phases.size}", phases.size > 5)
        assertEquals(1, phases.first().startEntry)
        assertEquals(scenes.size, phases.last().endEntry)
        assertEquals(primary.indices.toList(), phases.flatMap { it.batchIndices })
        for (i in 1 until phases.size) {
            assertEquals(phases[i - 1].endEntry + 1, phases[i].startEntry)
        }
    }

    @Test fun buildAuditPhasesKeepsSmallBookCompact() {
        val small = scenes.take(8)
        val primary = AuditReview.batches(small)
        val phases = AuditReview.buildAuditPhases(primary, emptyList())
        assertEquals(1, phases.size)
        assertEquals("#1–8", phases.single().label)
        assertEquals(1, phases.single().startEntry)
        assertEquals(8, phases.single().endEntry)
        assertFalse(phases.single().isComparison)
    }

    @Test fun batchesCapEntriesAtTenForReasoningModels() {
        val compact = (101..126).map { id ->
            STEntry(uid = id, comment = "Entry $id", position = 1, key = listOf("key$id"), content = "Short body $id.")
        }
        val batches = AuditReview.batches(compact)
        assertTrue("Expected at least 3 batches for 26 entries, got ${batches.size}", batches.size >= 3)
        assertTrue(batches.all { it.size <= 10 })
        assertEquals(compact, batches.flatten())
    }

    @Test fun parseResilientSkipsMalformedRowsWhileKeepingValidFindings() {
        val valid = JSONObject().put("entryUid", 0).put("category", "BROAD_KEY")
            .put("quote", "Unique ending 0.").put("reason", "Triggers too broadly")
            .put("suggestion", "Narrow the key")
        val badQuote = JSONObject().put("entryUid", 1).put("category", "BROAD_KEY")
            .put("quote", "not verbatim text").put("reason", "Paraphrased")
            .put("suggestion", "Fix quote")
        val unknownUid = JSONObject().put("entryUid", 9999).put("category", "BROAD_KEY")
            .put("quote", "anything").put("reason", "Bad uid")
            .put("suggestion", "Skip")
        val payload = JSONObject().put("issues", JSONArray().put(valid).put(badQuote).put(unknownUid))

        assertThrows(IllegalArgumentException::class.java) {
            AuditReview.parse(payload, scenes)
        }
        val resilient = AuditReview.parseResilient(payload, scenes)
        assertEquals(1, resilient.size)
        assertEquals(0, resilient.single().entryUid)
        assertEquals("ADVISORY_ONLY", resilient.single().autoFixAction)
    }
}
