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
        val defaultJson = AuditReview.describe(scenes.first())
        assertTrue(defaultJson.contains("\"uid\":0"))
        assertTrue(defaultJson.contains("\"title\":\"Arc / Scene 0\""))
        assertTrue(defaultJson.contains("\"estimatedTokens\""))
        assertFalse(defaultJson.contains("\"constant\""))
        assertFalse(defaultJson.contains("\"excludeGreeting\""))
        assertFalse(defaultJson.contains("\"sticky\""))

        val custom = scenes.first().copy(constant = true, excludeGreeting = true, sticky = 3, group = "deck")
        val customJson = AuditReview.describe(custom)
        assertTrue(customJson.contains("\"constant\":true"))
        assertTrue(customJson.contains("\"excludeGreeting\":true"))
        assertTrue(customJson.contains("\"sticky\":3"))
        assertTrue(customJson.contains("\"group\":\"deck\""))
    }
}
