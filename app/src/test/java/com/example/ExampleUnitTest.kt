package com.example

import com.example.data.LorebookAndCardCodec
import com.example.data.StarterUniverseSeeds
import com.example.data.UniversalExporter
import com.example.domain.DynamicPromptBuilder
import com.example.domain.MultiTurnSimulatorEngine
import com.example.domain.RecursionLinterEngine
import com.example.model.CreationWizardConfig
import com.example.model.RecursionIssueType
import com.example.model.STEntry
import com.example.model.STLorebookRoot
import com.example.model.SimulatorTurn
import com.example.model.TargetPlatform
import com.example.model.UniversalExportTarget
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import com.example.ai.GeminiLoreService
import com.example.model.ForgeModule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class ExampleUnitTest {

    @Test
    fun `DynamicPromptBuilder dynamically injects only enabled modules`() {
        val standardConfig = CreationWizardConfig(
            targetPlatform = TargetPlatform.SILLYTAVERN_V2_V3,
            enableThreeBookSplit = false,
            enableNpcSplit = false,
            enableInclusionGroups = false,
            enableTemporalTimers = false,
            enableMacros = false,
            enableLumiverseRouting = false
        )
        val standardPrompt = DynamicPromptBuilder.buildLorebookSynthesisPrompt(
            config = standardConfig,
            universeTitle = "Test World",
            premiseText = "A clockwork noir city."
        )
        assertTrue(standardPrompt.contains("STANDARD LOREBOOK STRUCTURE"))
        assertTrue(standardPrompt.contains("STANDARD NPC ENTRIES"))
        assertFalse(standardPrompt.contains("3-BOOK 'DREAM WEAVER' ARCHITECTURE (ACTIVE)"))
        assertFalse(standardPrompt.contains("3-PART NPC SPLITTER (ACTIVE)"))
        assertFalse(standardPrompt.contains("INCLUSION GROUPS & STATE MACHINES (ACTIVE)"))

        val advancedConfig = CreationWizardConfig(
            targetPlatform = TargetPlatform.LUMIVERSE_NATIVE,
            enableThreeBookSplit = true,
            enableNpcSplit = true,
            enableInclusionGroups = true,
            enableTemporalTimers = true,
            enableMacros = true,
            enableLumiverseRouting = true
        )
        val advancedPrompt = DynamicPromptBuilder.buildLorebookSynthesisPrompt(
            config = advancedConfig,
            universeTitle = "Lumiverse Realm",
            premiseText = "A high-concept world."
        )
        assertTrue(advancedPrompt.contains("3-BOOK 'DREAM WEAVER' ARCHITECTURE (ACTIVE)"))
        assertTrue(advancedPrompt.contains("=== RULES ==="))
        assertTrue(advancedPrompt.contains("=== ATLAS ==="))
        assertTrue(advancedPrompt.contains("=== CAST ==="))
        assertTrue(advancedPrompt.contains("3-PART NPC SPLITTER (ACTIVE)"))
        assertTrue(advancedPrompt.contains("Part 1: Identity"))
        assertTrue(advancedPrompt.contains("Part 2: Presence"))
        assertTrue(advancedPrompt.contains("Part 3: Secrets"))
        assertTrue(advancedPrompt.contains("INCLUSION GROUPS & STATE MACHINES (ACTIVE)"))
        assertTrue(advancedPrompt.contains("TEMPORAL STATE TIMERS (ACTIVE)"))
        assertTrue(advancedPrompt.contains("DYNAMIC MACROS & SCRIPTING (ACTIVE)"))
        assertTrue(advancedPrompt.contains("ADVANCED LUMIVERSE ROUTING (ACTIVE)"))
    }

    @Test
    fun `RecursionLinterEngine flags circular bombs and applies one-click fixes`() {
        val entryA = STEntry(
            uid = 101,
            comment = "Obsidian Belltower",
            key = listOf("Belltower", "resonant chime"),
            content = "----\nInside the Belltower, the Shadow Synod maintains a direct listening post.",
            preventRecursion = false
        )
        val entryB = STEntry(
            uid = 102,
            comment = "Shadow Synod",
            key = listOf("Shadow Synod", "synod"),
            content = "----\nThe Shadow Synod guards the Belltower from outside intrusion.",
            preventRecursion = false
        )
        val dummyProject = StarterUniverseSeeds.createDefaultUniverses().first().copy(
            lorebook = STLorebookRoot(entries = listOf(entryA, entryB))
        )

        val alerts = RecursionLinterEngine.auditRecursionAlerts(dummyProject)
        assertTrue("Expected circular recursion bomb alert", alerts.any { it.issueType == RecursionIssueType.CIRCULAR_BOMB })

        // Apply Fix 1: preventRecursion
        val repairedProject = RecursionLinterEngine.applyPreventRecursion(dummyProject, 102)
        val postAlerts = RecursionLinterEngine.auditRecursionAlerts(repairedProject)
        assertFalse("Expected circular alert resolved by preventRecursion", postAlerts.any { it.issueType == RecursionIssueType.CIRCULAR_BOMB })

        // Apply Fix 2: Wrap in <wi-exclude>
        val wiExcludedProject = RecursionLinterEngine.applyWiExcludeWrap(dummyProject, 101, "Shadow Synod")
        val fixedEntryA = wiExcludedProject.lorebook.entries.first { it.uid == 101 }
        assertTrue("Expected <wi-exclude> wrap", fixedEntryA.content.contains("<wi-exclude>Shadow Synod</wi-exclude>"))
    }

    @Test
    fun `MultiTurnSimulatorEngine resolves selective logic and inclusion group overrides`() {
        val baseState = STEntry(
            uid = 201,
            comment = "Vesper (Base Form)",
            key = listOf("Vesper"),
            content = "----\nVesper is in calm baseline form.",
            group = "vesper_state",
            groupOverride = false,
            order = 100
        )
        val transformedState = STEntry(
            uid = 202,
            comment = "Vesper (Awakened Form)",
            key = listOf("Vesper"),
            keysecondary = listOf("awakened", "crisis"),
            selective = true,
            selectiveLogic = 2, // AND ANY
            content = "----\nVesper is in Awakened Form with energized sigils.",
            group = "vesper_state",
            groupOverride = true,
            order = 250 // Higher order!
        )
        val dummyProject = StarterUniverseSeeds.createDefaultUniverses().first().copy(
            lorebook = STLorebookRoot(tokenBudget = 3000, entries = listOf(baseState, transformedState))
        )

        val turns = listOf(
            SimulatorTurn(turnNumber = 1, role = "user", content = "Vesper faces a major crisis as the alarm sounds!"),
            SimulatorTurn(turnNumber = 2, role = "assistant", content = "The room trembles.")
        )

        val simResult = MultiTurnSimulatorEngine.runMultiTurnSimulation(
            project = dummyProject,
            turns = turns
        )

        assertEquals("Only highest-order state should inject due to groupOverride", 1, simResult.triggeredSteps.size)
        assertEquals(202, simResult.triggeredSteps.first().entry.uid)
        assertTrue(
            "Base state should be marked as suppressed by override",
            simResult.suppressedEntries.any { it.entry.uid == 201 && it.reason.contains("Overridden") }
        )
    }

    @Test
    fun `UniversalExporter exports Lumiverse WorldBookEntryDTO and flags databank triage`() {
        val normalEntry = STEntry(
            uid = 301,
            comment = "Sunken Ward Outpost",
            key = listOf("Sunken Ward"),
            content = "----\nName: Sunken Ward Outpost\nType: Location\nAtmosphere: Damp cobblestones.",
            outletName = "location_outlet",
            excludeGreeting = true
        )
        val longContent = buildString {
            appendLine("----\nName: Ancient Archival History\n")
            repeat(1600) { append("Extensive historical chronicles recording five hundred cycles of lore. ") }
        }
        val oversizedEntry = STEntry(
            uid = 302,
            comment = "Ancient Archival History",
            key = listOf("archival history"),
            content = longContent
        )

        val lorebook = STLorebookRoot(
            name = "Test Universe",
            entries = listOf(normalEntry, oversizedEntry)
        )

        val lumiResult = UniversalExporter.export(lorebook, UniversalExportTarget.LUMIVERSE_WORLDBOOK_DTO)
        assertNotNull(lumiResult.payloadString)
        val json = JSONObject(lumiResult.payloadString)
        assertEquals("Lumiverse Native", json.optString("platform"))
        val entriesArr = json.getJSONArray("entries")
        assertEquals(2, entriesArr.length())

        // Databank triage check: entry > 1500 tokens flagged
        assertTrue("Oversized entry should be triaged", lumiResult.databankTriageAlerts.any { it.isOversized && it.entryUid == 302 })

        // Test auto-split
        val splitEntries = UniversalExporter.autoSplitOversizedEntry(oversizedEntry, 400)
        assertEquals(2, splitEntries.size)
        assertTrue(splitEntries[0].comment.contains("Part 1"))
        assertTrue(splitEntries[1].comment.contains("Part 2"))
    }

    @Test
    fun `extractCanonEntitiesFromText and inferStoryArchetypeAndPillars lock academy houses and adapt to slice of life`() {
        val academyPremise = "Astralith Academy is divided into House Ignis, House Vesper, and House Thalassa."
        val locked = GeminiLoreService.extractCanonEntitiesFromText(academyPremise, "Astralith Academy")
        assertTrue(locked.any { it.contains("Astralith Academy") })
        assertTrue(locked.any { it.contains("House Ignis") })
        assertTrue(locked.any { it.contains("House Vesper") })
        assertTrue(locked.any { it.contains("House Thalassa") })

        val (academyArch, academyPillars) = GeminiLoreService.inferStoryArchetypeAndPillars(
            worldName = "Astralith Academy",
            rawText = academyPremise,
            genreHint = "Magic Academy",
            lockedEntities = locked
        )
        assertTrue(academyArch.contains("Magic Academy"))
        assertTrue(academyPillars.any { it.categoryHint == "HOUSES" && it.content.contains("House Ignis") })

        val slicePremise = "A cozy slice of life romance in a neighborhood coffee shop with roommates and coworkers."
        val (sliceArch, slicePillars) = GeminiLoreService.inferStoryArchetypeAndPillars(
            worldName = "Corner Roast",
            rawText = slicePremise,
            genreHint = "Slice of Life",
            lockedEntities = listOf("Corner Roast")
        )
        assertTrue(sliceArch.contains("Slice of Life"))
        assertTrue(slicePillars.none { it.targetModule == ForgeModule.BIOLOGY || it.targetModule == ForgeModule.FOUNDATION })
    }
}
