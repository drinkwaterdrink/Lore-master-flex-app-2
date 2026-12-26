package com.example

import com.example.data.LorebookAndCardCodec
import com.example.data.StarterUniverseSeeds
import com.example.data.UniversalExporter
import com.example.domain.ActivationSimulatorEngine
import com.example.domain.CrossRefAndAuditEngine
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
import com.example.model.UniverseProject
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import com.example.ai.GeminiLoreService
import com.example.model.ForgeModule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.JUnit4

@RunWith(JUnit4::class)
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

    @Test
    fun `SelectiveLogicCodec and entry rawExtensionsJson survive SillyTavern round-trip`() {
        val customVendorExt = """{"risu_custom_flag":true,"custom_vendor_note":"preserve-me"}"""
        val original = STEntry(
            uid = 501,
            comment = "Vendor Extension Test",
            key = listOf("  arcane_sigil  "),
            keysecondary = listOf("  lunar_phase  "),
            selective = true,
            selectiveLogic = 0, // Lumiverse 0 = AND_ALL -> ST 3
            rawExtensionsJson = customVendorExt
        )

        val exportedJson = LorebookAndCardCodec.entryToJson(original, forSillyTavernExport = true)
        assertEquals(3, exportedJson.optInt("selectiveLogic"))
        val extObj = exportedJson.getJSONObject("extensions")
        assertTrue("Unknown vendor extension flag should be preserved", extObj.optBoolean("risu_custom_flag"))
        assertEquals("preserve-me", extObj.optString("custom_vendor_note"))

        val reimported = LorebookAndCardCodec.entryFromJson(exportedJson, 501)
        assertEquals("Lumiverse AND_ALL (0) should round-trip from ST (3)", 0, reimported.selectiveLogic)
        assertTrue(reimported.rawExtensionsJson.contains("risu_custom_flag"))
        assertTrue(reimported.rawExtensionsJson.contains("preserve-me"))
    }

    @Test
    fun `ActivationSimulatorEngine restricts groupOverride winner to override pool and trims keys`() {
        val highOrderNonOverride = STEntry(
            uid = 601,
            comment = "Passive Weather",
            key = listOf("  storm  "),
            content = "Rain falls.",
            group = "weather_group",
            groupOverride = false,
            order = 900 // High order, but NOT an override!
        )
        val lowerOrderOverride = STEntry(
            uid = 602,
            comment = "Override Arcane Tempest",
            key = listOf("  tempest  "),
            content = "Arcane lightning strikes.",
            group = "weather_group",
            groupOverride = true,
            order = 200 // Lower order, but has groupOverride = true!
        )
        val blockedSelective = STEntry(
            uid = 603,
            comment = "Blocked Secret",
            key = listOf("storm"),
            keysecondary = listOf("missing_password"),
            selective = true,
            selectiveLogic = 0, // AND_ALL
            content = "Hidden vault."
        )
        val dummyProject = StarterUniverseSeeds.createDefaultUniverses().first().copy(
            lorebook = STLorebookRoot(
                tokenBudget = 3000,
                entries = listOf(highOrderNonOverride, lowerOrderOverride, blockedSelective)
            )
        )

        val sim = com.example.domain.ActivationSimulatorEngine.simulateActivation(
            project = dummyProject,
            sampleInput = "A fierce storm and tempest rage across the ward."
        )
        assertEquals(1, sim.activatedSteps.size)
        assertEquals("groupOverride candidate must win over non-override sibling regardless of non-override order", 602, sim.activatedSteps.first().entry.uid)
        assertTrue(sim.suppressedEntries.any { it.entry.uid == 601 && it.reason.contains("override winner") })
        assertTrue(sim.suppressedEntries.any { it.entry.uid == 603 && it.reason.contains("Secondary Gate") })
    }

    @Test
    fun `CustomForgeModules and enabledCustomModuleIds survive project serialization round-trip`() {
        val customMod = com.example.model.CustomForgeModule(
            id = "custom_alchemy_01",
            name = "Alchemical Reagents",
            description = "Rare herbs, catalysts, and volatile tinctures.",
            defaultType = com.example.model.EntryTemplateType.ITEM
        )
        val baseProject = StarterUniverseSeeds.createDefaultUniverses().first()
        val mutatedProject = baseProject.copy(
            revision = 7L,
            forgeConfig = baseProject.forgeConfig.copy(
                customModules = listOf(customMod),
                enabledCustomModuleIds = setOf("custom_alchemy_01"),
                castSize = 11,
                temperature = 0.92f
            )
        )

        val jsonStr = LorebookAndCardCodec.serializeProject(mutatedProject)
        val restored = LorebookAndCardCodec.deserializeProject(jsonStr)

        assertEquals(7L, restored.revision)
        assertEquals(1, restored.forgeConfig.customModules.size)
        assertEquals("Alchemical Reagents", restored.forgeConfig.customModules.first().name)
        assertTrue(restored.forgeConfig.enabledCustomModuleIds.contains("custom_alchemy_01"))
        assertEquals(11, restored.forgeConfig.castSize)
        assertEquals(0.92f, restored.forgeConfig.temperature, 0.001f)
    }

    @Test
    fun `ActivationSimulatorEngine and RecursionLinterEngine honor wi-exclude tags during recursion`() {
        val parentEntry = STEntry(
            uid = 701,
            comment = "High Citadel",
            key = listOf("Citadel"),
            content = "----\nThe High Citadel overlooks the <wi-exclude>Sunken Catacombs</wi-exclude> below.",
            preventRecursion = false
        )
        val childEntry = STEntry(
            uid = 702,
            comment = "Sunken Catacombs",
            key = listOf("Sunken Catacombs"),
            content = "----\nAncient vaults beneath the city.",
            preventRecursion = false
        )
        val dummyProject = StarterUniverseSeeds.createDefaultUniverses().first().copy(
            lorebook = STLorebookRoot(
                recursiveScanning = true,
                entries = listOf(parentEntry, childEntry)
            )
        )

        val sim = com.example.domain.ActivationSimulatorEngine.simulateActivation(
            project = dummyProject,
            sampleInput = "We approach the Citadel at dusk.",
            maxRecursionDepth = 3
        )
        assertEquals("Child entry wrapped in <wi-exclude> must not recursively trigger", 1, sim.activatedSteps.size)
        assertEquals(701, sim.activatedSteps.first().entry.uid)
    }

    @Test
    fun `MultiTurnSimulatorEngine tracks sticky, cooldown, and delay timers across turns`() {
        val stickyCooldownEntry = STEntry(
            uid = 801,
            comment = "Eclipse Tempest",
            key = listOf("tempest"),
            content = "----\nA supernatural tempest rages.",
            sticky = 1,
            cooldown = 1
        )
        val delayedEntry = STEntry(
            uid = 802,
            comment = "Late Act Boss",
            key = listOf("archon"),
            content = "----\nThe Archon descends.",
            delay = 3
        )
        val baseProject = StarterUniverseSeeds.createDefaultUniverses().first()
        val stProject = baseProject.copy(
            forgeConfig = baseProject.forgeConfig.copy(targetPlatform = TargetPlatform.SILLYTAVERN_V2_V3),
            lorebook = STLorebookRoot(
                tokenBudget = 3000,
                entries = listOf(stickyCooldownEntry, delayedEntry)
            )
        )

        // Turn 1: "tempest" triggers 801; "archon" is blocked by delay=3 (turn 1 < 3)
        val turn1 = listOf(
            SimulatorTurn(turnNumber = 1, role = "user", content = "The tempest begins as the archon watches.")
        )
        val res1 = MultiTurnSimulatorEngine.runMultiTurnSimulation(stProject, turn1)
        assertTrue(res1.triggeredSteps.any { it.entry.uid == 801 })
        assertFalse(res1.triggeredSteps.any { it.entry.uid == 802 })
        assertTrue(res1.suppressedEntries.any { it.entry.uid == 802 && it.reason.contains("delay") })

        // Turn 2: "tempest" is NOT mentioned, but sticky=1 keeps 801 active!
        val turn2 = turn1 + SimulatorTurn(turnNumber = 2, role = "assistant", content = "We seek shelter indoors.")
        val res2 = MultiTurnSimulatorEngine.runMultiTurnSimulation(stProject, turn2)
        assertTrue(
            "Entry 801 should stay active on Turn 2 via Sticky Persistence",
            res2.triggeredSteps.any { it.entry.uid == 801 && it.triggeredBySource.contains("Sticky Persistence") }
        )

        // Turn 3: Sticky expired after Turn 2, so Turn 3 enters cooldown=1 for 801; meanwhile Turn 3 satisfies delay=3 for 802!
        val turn3 = turn2 + SimulatorTurn(turnNumber = 3, role = "user", content = "The tempest howls as the archon steps forward.")
        val res3 = MultiTurnSimulatorEngine.runMultiTurnSimulation(stProject, turn3)
        assertFalse("Entry 801 should be on cooldown on Turn 3", res3.triggeredSteps.any { it.entry.uid == 801 })
        assertTrue(res3.suppressedEntries.any { it.entry.uid == 801 && it.reason.contains("cooldown") })
        assertTrue("Entry 802 should activate on Turn 3 once delay=3 is met", res3.triggeredSteps.any { it.entry.uid == 802 })
    }

    @Test
    fun `CrossRefAndAuditEngine honors wi-exclude for circular recursion and avoids shared groups on SPLIT_NPC_3_PART`() {
        val entryA = STEntry(
            uid = 901,
            comment = "[FACTION] Iron Guild",
            key = listOf("Iron Guild"),
            content = "----\n[Entity: Iron Guild (Faction)]\nRivals of the <wi-exclude>Shadow Syndicate</wi-exclude> in the lower docks with extensive lore that exceeds the minimum length threshold.",
            preventRecursion = false
        )
        val entryB = STEntry(
            uid = 902,
            comment = "[FACTION] Shadow Syndicate",
            key = listOf("Shadow Syndicate"),
            content = "----\n[Entity: Shadow Syndicate (Faction)]\nConstantly sabotages the Iron Guild across the harbor with extensive lore that exceeds the minimum length threshold.",
            preventRecursion = false
        )
        val oversizedNpc = STEntry(
            uid = 903,
            comment = "[NPC] Commander Vaelen",
            key = listOf("Commander Vaelen"),
            content = "----\n[Entity: Commander Vaelen (Character)]\n" + "Veteran tactician of the citadel watch. ".repeat(45),
            preventRecursion = true
        )
        val baseProject = StarterUniverseSeeds.createDefaultUniverses().first()
        val testProject = baseProject.copy(
            lorebook = STLorebookRoot(
                tokenBudget = 3000,
                entries = listOf(entryA, entryB, oversizedNpc)
            )
        )

        val issues = com.example.domain.CrossRefAndAuditEngine.runCanonAudit(testProject)
        assertFalse(
            "Circular recursion must not be flagged when one side wraps the keyword in <wi-exclude>",
            issues.any { it.category == com.example.model.IssueCategory.CIRCULAR_RECURSION }
        )

        val splitIssue = issues.firstOrNull { it.autoFixAction == "SPLIT_NPC_3_PART" }
        assertNotNull("Oversized NPC should produce SPLIT_NPC_3_PART issue", splitIssue)
        val repairedProject = com.example.domain.CrossRefAndAuditEngine.repairCanonIssue(testProject, splitIssue!!)
        val splitEntries = repairedProject.lorebook.entries.filter { it.comment.contains("Commander Vaelen") }
        assertEquals(3, splitEntries.size)
        assertTrue(
            "Split NPC parts must not default to shared mutual-exclusion groups",
            splitEntries.all { it.group.isBlank() }
        )
    }

    @Test
    fun `NanoGPT model catalog parser extracts models and subscription badges accurately`() {
        val hostRoot = com.example.ai.GeminiLoreService.resolveNanoGptHostRoot("https://nano-gpt.com/api/v1/")
        assertEquals("https://nano-gpt.com", hostRoot)

        val sampleJson = """
            {
              "object": "list",
              "data": [
                {
                  "id": "deepseek-r1",
                  "name": "DeepSeek R1",
                  "owned_by": "DeepSeek",
                  "context_length": 64000
                },
                {
                  "id": "claude-3-7-sonnet",
                  "name": "Claude 3.7 Sonnet",
                  "owned_by": "Anthropic",
                  "context_length": 200000
                }
              ]
            }
        """.trimIndent()

        val allParsed = com.example.ai.GeminiLoreService.parseOpenAiModelsPayload(
            rawBody = sampleJson,
            defaultSubscriptionFlag = false,
            knownSubscriptionIds = setOf("deepseek-r1")
        )
        assertEquals(2, allParsed.size)
        // Subscription-included models are sorted first
        assertEquals("deepseek-r1", allParsed[0].id)
        assertTrue(allParsed[0].isSubscriptionIncluded)
        assertEquals(64000, allParsed[0].contextLength)
        assertEquals("claude-3-7-sonnet", allParsed[1].id)
        assertFalse(allParsed[1].isSubscriptionIncluded)
    }

    @Test
    fun `Re-analyzing an edited idea replaces old lockedCanonEntities and pillars cleanly`() = kotlinx.coroutines.runBlocking {
        val firstIdea = "Solomon's Academy has 6 houses: House Ignis, House Vesper, House Solis, House Thalassa, House Aether, and House Umbra."
        val firstWizard = GeminiLoreService.fleshOutIdeaSpark(
            worldName = "Solomon's Academy",
            rawIdea = firstIdea,
            useMockMode = true
        ).getOrThrow()

        assertTrue(firstWizard.lockedCanonEntities.any { it.contains("Ignis") })
        assertTrue(firstWizard.lockedCanonEntities.any { it.contains("Vesper") })

        // User edits their idea with 6 brand-new houses and re-analyzes
        val editedIdea = "Solomon's Academy has 6 new houses: House Pyre, House Frost, House Storm, House Verdant, House Chrono, and House Void."
        val secondWizard = GeminiLoreService.fleshOutIdeaSpark(
            worldName = "Solomon's Academy",
            rawIdea = editedIdea,
            useMockMode = true
        ).getOrThrow()

        // Ensure new houses are locked and old houses from first run are completely gone
        assertTrue(secondWizard.lockedCanonEntities.any { it.contains("Pyre") })
        assertTrue(secondWizard.lockedCanonEntities.any { it.contains("Chrono") })
        assertFalse(
            "Old house names from previous analysis must not bleed into re-analyzed lockedCanonEntities",
            secondWizard.lockedCanonEntities.any { it.contains("Ignis") || it.contains("Vesper") || it.contains("Thalassa") }
        )
    }

    @Test
    fun `Module taxonomy assigns module-specific tags and groups`() {
        assertEquals("[Rules]", ForgeModule.resolveModuleTag(ForgeModule.FOUNDATION))
        assertEquals("[Rules]", ForgeModule.resolveModuleTag(ForgeModule.LAW))
        assertEquals("[Magic]", ForgeModule.resolveModuleTag(ForgeModule.SYSTEMS))
        assertEquals("[Magic]", ForgeModule.resolveModuleTag(null, "Magic/Abilities/Rituals"))
        assertEquals("[Locations]", ForgeModule.resolveModuleTag(ForgeModule.LOCATIONS))
        assertEquals("[Factions]", ForgeModule.resolveModuleTag(ForgeModule.FACTIONS))
        assertEquals("[Lore]", ForgeModule.resolveModuleTag(ForgeModule.HISTORY))
        assertEquals("[Secrets]", ForgeModule.resolveModuleTag(ForgeModule.SECRETS))
        assertEquals("[Culture]", ForgeModule.resolveModuleTag(ForgeModule.SOCIOLOGY))
        assertEquals("[Speech]", ForgeModule.resolveModuleTag(ForgeModule.LEXICON))
        assertEquals("[Flora/Fauna]", ForgeModule.resolveModuleTag(ForgeModule.BIOLOGY))
        assertEquals("[Items]", ForgeModule.resolveModuleTag(null, "CustomRelics"))
        assertEquals("[CustomAesthetics]", ForgeModule.resolveModuleTag(null, "CustomAesthetics"))

        val magicEntry = STEntry(
            uid = 1,
            comment = "[Magic] The Solomonic Method: Four Circumstances",
            group = "[Magic]"
        )
        assertEquals("[Magic]", magicEntry.detectModuleTag())
        assertEquals("01. Systems & Magic", magicEntry.resolvedLumiverseFolder())
        assertTrue(magicEntry.resolvedLumiverseTags().contains("magic"))

        val locEntry = STEntry(
            uid = 2,
            comment = "[Locations] The Alder Gate",
            group = "[Locations]"
        )
        assertEquals("[Locations]", locEntry.detectModuleTag())
        assertEquals("03. Atlas & Locations", locEntry.resolvedLumiverseFolder())
        assertTrue(locEntry.resolvedLumiverseTags().contains("locations"))
    }

    @Test
    fun `Contextual classification reserves CHARACTER strictly for people and routes doctrines and thresholds`() {
        // True individual characters
        assertTrue(GeminiLoreService.isLikelyPersonName("Provost Bohumil Hlas"))
        assertTrue(GeminiLoreService.isLikelyPersonName("Soren Valen"))
        assertTrue(GeminiLoreService.isLikelyPersonName("Linnea Sorrel"))
        assertTrue(GeminiLoreService.isLikelyPersonName("Caspian Severin"))
        assertTrue(GeminiLoreService.isLikelyPersonName("Dean Valeria Bram"))

        // Places, doctrines, artifacts, and systems must NOT be classified as person names
        assertFalse(GeminiLoreService.isLikelyPersonName("The Bohemian Fold"))
        assertFalse(GeminiLoreService.isLikelyPersonName("The Ossuary"))
        assertFalse(GeminiLoreService.isLikelyPersonName("The Prague Door"))
        assertFalse(GeminiLoreService.isLikelyPersonName("The Alder Gate"))
        assertFalse(GeminiLoreService.isLikelyPersonName("The Solomonic Method"))
        assertFalse(GeminiLoreService.isLikelyPersonName("The Seal of Seventy-Two"))
        assertFalse(GeminiLoreService.isLikelyPersonName("The Undervolt"))
        assertFalse(GeminiLoreService.isLikelyPersonName("Unfettered"))
        assertFalse(GeminiLoreService.isLikelyPersonName("Adult Cast Directive"))
    }

    @Test
    fun `Trigger key sanitization strips parentheticals and rejects template placeholders`() {
        val rawKeys = listOf(
            "The Tenth Vellum (the classification-breaking nature of {{user}}'s power)",
            "...",
            "---",
            "the undercroft (the student-run black market)",
            "House Drazhan, House Solenne"
        )
        val sanitized = GeminiLoreService.sanitizeTriggerKeys(rawKeys, "Fallback Title")

        assertTrue(sanitized.contains("The Tenth Vellum"))
        assertTrue(sanitized.contains("the undercroft"))
        assertTrue(sanitized.contains("House Drazhan"))
        assertTrue(sanitized.contains("House Solenne"))
        assertFalse(sanitized.contains("..."))
        assertFalse(sanitized.contains("---"))
        assertFalse(sanitized.any { it.contains("(") || it.contains(")") })
    }

    @Test
    fun `extractCanonEntitiesFromText discards directive verbs and placeholder dots`() {
        val userPrompt = """
            Create a story about Solomons Academy. Make sure that 5% of students are non-humans.
            Also throughout the Bohemian Fold, look into Lev Grossman and Harry Potter for ideas.
            ...
        """.trimIndent()
        val extracted = GeminiLoreService.extractCanonEntitiesFromText(userPrompt, "Solomons Academy")

        assertTrue(extracted.contains("Solomons Academy"))
        assertTrue(extracted.contains("Bohemian Fold"))
        assertFalse(extracted.contains("Create"))
        assertFalse(extracted.contains("Make"))
        assertFalse(extracted.contains("Also"))
        assertFalse(extracted.contains("Throughout"))
        assertFalse(extracted.contains("..."))
    }

    @Test
    fun `WorldDnaAnalysis recommendations and extracted entities round-trip through LorebookAndCardCodec`() {
        val baseProject = StarterUniverseSeeds.createDefaultUniverses().first()
        val customRecs = GeminiLoreService.buildStoryTailoredRecommendations(
            archetype = "Magic Academy",
            rawText = "Solomons Academy with House Ignis and House Vesper.",
            genre = "Magic Academy",
            pillars = emptyList()
        )
        val updatedDna = baseProject.dnaAnalysis!!.copy(
            extractedEntities = listOf(
                com.example.model.WorldDnaEntity(
                    name = "Solomons Academy",
                    type = com.example.model.EntryTemplateType.LOCATION,
                    importance = "CORE",
                    summary = "Hidden magic university."
                ),
                com.example.model.WorldDnaEntity(
                    name = "Dean Valeria Bram",
                    type = com.example.model.EntryTemplateType.CHARACTER,
                    importance = "MAJOR",
                    summary = "Dean of discipline."
                )
            ),
            recommendations = customRecs.mapIndexed { idx, r ->
                r.copy(id = "rec_$idx", selected = idx == 0)
            }
        )
        val projectToSave = baseProject.copy(dnaAnalysis = updatedDna)
        val json = LorebookAndCardCodec.serializeProject(projectToSave)
        val restored = LorebookAndCardCodec.deserializeProject(json)

        assertNotNull(restored.dnaAnalysis)
        assertEquals(2, restored.dnaAnalysis!!.extractedEntities.size)
        assertEquals("Solomons Academy", restored.dnaAnalysis!!.extractedEntities[0].name)
        assertEquals("Dean Valeria Bram", restored.dnaAnalysis!!.extractedEntities[1].name)
        assertEquals(customRecs.size, restored.dnaAnalysis!!.recommendations.size)
        assertEquals("rec_0", restored.dnaAnalysis!!.recommendations[0].id)
        assertTrue(restored.dnaAnalysis!!.recommendations[0].selected)
        assertFalse(restored.dnaAnalysis!!.recommendations[1].selected)
        assertNotNull(restored.dnaAnalysis!!.recommendations[0].recommendedModulesSet)

        val taxonomyRules = DynamicPromptBuilder.buildNamingTaxonomyPromptRules(
            enableSmartNaming = true,
            namingStyle = com.example.model.NamingTaxonomyStyle.BRACKETED,
            insertSectionHeaders = false
        )
        assertTrue(taxonomyRules.contains("[Magic]"))
        assertTrue(taxonomyRules.contains("[Rules]"))
        assertTrue(taxonomyRules.contains("[Locations]"))
        assertTrue(taxonomyRules.contains("[Factions]"))
        assertTrue(taxonomyRules.contains("[Flora/Fauna]"))
    }

    @Test
    fun `isGenuineInWorldEntityName rejects real-world inspirations and blueprint honors only enabled Core Entities`() = kotlinx.coroutines.runBlocking {
        assertFalse(GeminiLoreService.isGenuineInWorldEntityName("Lev Grossman"))
        assertFalse(GeminiLoreService.isGenuineInWorldEntityName("Harry Potter"))
        assertFalse(GeminiLoreService.isGenuineInWorldEntityName("The Magicians"))
        assertFalse(GeminiLoreService.isGenuineInWorldEntityName("Unfettered"))
        assertFalse(GeminiLoreService.isGenuineInWorldEntityName("Examine"))
        assertTrue(GeminiLoreService.isGenuineInWorldEntityName("House Drazhan"))
        assertTrue(GeminiLoreService.isGenuineInWorldEntityName("Provost Bohumil Hlas"))

        // Verify Stage 2 generateBlueprint never resurrects unchecked/deleted entities from raw premise text
        val baseProject = StarterUniverseSeeds.createDefaultUniverses().first()
        val dnaWithUnchecked = baseProject.dnaAnalysis!!.copy(
            extractedEntities = listOf(
                com.example.model.WorldDnaEntity(
                    name = "House Drazhan",
                    type = com.example.model.EntryTemplateType.FACTION,
                    importance = "CORE",
                    summary = "Academic college of binding.",
                    enabled = true
                ),
                com.example.model.WorldDnaEntity(
                    name = "The Alder Gate",
                    type = com.example.model.EntryTemplateType.LOCATION,
                    importance = "MAJOR",
                    summary = "Hidden threshold gate.",
                    enabled = true
                ),
                com.example.model.WorldDnaEntity(
                    name = "Unwanted Deleted Thing",
                    type = com.example.model.EntryTemplateType.CHARACTER,
                    importance = "MAJOR",
                    summary = "Removed by author.",
                    enabled = false
                )
            )
        )
        val wizardState = baseProject.wizardState.copy(
            freeformScenario = "Solomon's Academy features House Drazhan, The Alder Gate, and Unwanted Deleted Thing.",
            lockedCanonEntities = listOf("House Drazhan", "The Alder Gate")
        )
        val testProject = baseProject.copy(
            name = "Solomon's Academy",
            wizardState = wizardState,
            dnaAnalysis = dnaWithUnchecked
        )
        val blueprint = GeminiLoreService.generateBlueprint(
            project = testProject,
            wizard = wizardState,
            config = testProject.forgeConfig.copy(targetEntryCount = 12),
            useMockMode = true
        ).getOrThrow()

        assertFalse(
            "Unchecked or deleted Core Entities must never be resurrected into the Stage 2 Blueprint",
            blueprint.plannedEntries.any { it.title.contains("Unwanted Deleted Thing", ignoreCase = true) }
        )
        val alderNode = blueprint.plannedEntries.firstOrNull { it.title.contains("Alder Gate", ignoreCase = true) }
        assertNotNull(alderNode)
        assertEquals("The Alder Gate must be routed to LOCATIONS, not CAST", ForgeModule.LOCATIONS, alderNode!!.module)
    }

    @Test
    fun `AI Deep Audit detects and repairs miscategorized NPC tags, redundant entries, and dirty trigger keys`() {
        val miscategorizedDoor = STEntry(
            uid = 1001,
            comment = "[NPC] The Prague Door",
            key = listOf("The Prague Door (hidden threshold in Prague)", "..."),
            content = "----\nName: The Prague Door\nType: Location\nAn iron-bound threshold hidden behind a blind brick arch in old Prague.",
            group = "[NPC]"
        )
        val duplicateDoor = STEntry(
            uid = 1002,
            comment = "[Locations] The Prague Door",
            key = listOf("Prague Door", "Old Prague Arch"),
            content = "----\nName: The Prague Door\nType: Location\nRequires three bronze keys at dusk to open into the lower courtyard.",
            group = "[Locations]"
        )
        val miscategorizedDoctrine = STEntry(
            uid = 1003,
            comment = "[NPC] The Solomonic Method",
            key = listOf("Solomonic Method"),
            content = "----\nName: The Solomonic Method\nType: Magic System\nCeremonial spellcasting governed by the Four Circumstances.",
            group = "[NPC]"
        )

        val baseProject = StarterUniverseSeeds.createDefaultUniverses().first()
        val auditProject = baseProject.copy(
            lorebook = STLorebookRoot(
                entries = listOf(miscategorizedDoor, duplicateDoor, miscategorizedDoctrine)
            )
        )

        val issues = com.example.domain.CrossRefAndAuditEngine.runCanonAudit(auditProject)

        // 1. Miscategorized tag detected on [NPC] The Solomonic Method -> [Magic]
        val doctrineTagIssue = issues.firstOrNull {
            it.entryUid == 1003 && it.category == com.example.model.IssueCategory.MISCATEGORIZED_TAG
        }
        assertNotNull("Expected MISCATEGORIZED_TAG issue for [NPC] The Solomonic Method", doctrineTagIssue)
        assertEquals("[Magic]", doctrineTagIssue!!.proposedGroup)

        val afterTagFix = com.example.domain.CrossRefAndAuditEngine.repairCanonIssue(auditProject, doctrineTagIssue)
        val fixedDoctrine = afterTagFix.lorebook.entries.first { it.uid == 1003 }
        assertEquals("[Magic] The Solomonic Method", fixedDoctrine.comment)
        assertEquals("[Magic]", fixedDoctrine.group)

        // 2. Dirty parenthetical trigger keys detected and repaired
        val keyIssue = issues.firstOrNull {
            it.entryUid == 1001 && it.autoFixAction == "REPAIR_AI_KEYWORDS"
        }
        assertNotNull("Expected REPAIR_AI_KEYWORDS issue for parenthetical gloss & '...' key", keyIssue)
        val afterKeyFix = com.example.domain.CrossRefAndAuditEngine.repairCanonIssue(afterTagFix, keyIssue!!)
        val fixedDoorKeys = afterKeyFix.lorebook.entries.first { it.uid == 1001 }.key
        assertTrue(fixedDoorKeys.contains("The Prague Door"))
        assertFalse(fixedDoorKeys.any { it.contains("(") || it == "..." })

        // 3. Redundant / duplicate entry detected and merged cleanly
        val redundantIssue = issues.firstOrNull {
            it.category == com.example.model.IssueCategory.REDUNDANT_ENTRY &&
                ((it.entryUid == 1001 && it.secondaryEntryUid == 1002) || (it.entryUid == 1002 && it.secondaryEntryUid == 1001))
        }
        assertNotNull("Expected REDUNDANT_ENTRY issue for duplicate Prague Door entries", redundantIssue)
        val afterMerge = com.example.domain.CrossRefAndAuditEngine.repairCanonIssue(afterKeyFix, redundantIssue!!)
        val remainingDoorEntries = afterMerge.lorebook.entries.filter { it.comment.contains("Prague Door") }
        assertEquals("Duplicate entry should be removed after merge", 1, remainingDoorEntries.size)
        assertTrue("Merged entry should combine unique lore details", remainingDoorEntries.first().content.contains("three bronze keys"))
    }

    @Test
    fun `Universal importer parses BOM JSON arrays, UniverseProject backups, Markdown databanks, and PNG iTXt cards`() {
        // 1. UTF-8 BOM + top-level JSONArray + comma-separated keys string
        val bomArrayJson = "\uFEFF" + """
            [
              {
                "id": "401",
                "comment": "[Locations] The Clockwork Cistern",
                "keys": "Clockwork Cistern, lower cistern",
                "content": "----\nA submerged brass reservoir beneath the abbey."
              }
            ]
        """.trimIndent()
        val (arrBook, arrCard) = LorebookAndCardCodec.importUniversalBytes(
            bomArrayJson.toByteArray(Charsets.UTF_8),
            "clockwork_cistern_array.json"
        )
        assertNotNull(arrBook)
        assertEquals(null, arrCard)
        assertEquals(1, arrBook!!.entries.size)
        assertEquals(401, arrBook.entries.first().uid)
        assertEquals(listOf("Clockwork Cistern", "lower cistern"), arrBook.entries.first().key)

        // 2. Full UniverseProject JSON backup round-trip through universal importer
        val sampleProject = StarterUniverseSeeds.createDefaultUniverses().first()
        val serializedProject = LorebookAndCardCodec.serializeProject(sampleProject)
        val (backupBook, backupCard) = LorebookAndCardCodec.importUniversalBytes(
            serializedProject.toByteArray(Charsets.UTF_8),
            "full_world_backup.json"
        )
        assertNotNull(backupBook)
        assertEquals(sampleProject.lorebook.entries.size, backupBook!!.entries.size)
        if (sampleProject.characterCards.isNotEmpty()) {
            assertNotNull(backupCard)
        }

        // 3. Lumiverse Databank Markdown import
        val mdExport = UniversalExporter.export(sampleProject.lorebook, UniversalExportTarget.LUMIVERSE_DATABANK_MD)
        val (mdBook, _) = LorebookAndCardCodec.importUniversalBytes(
            mdExport.payloadString.toByteArray(Charsets.UTF_8),
            mdExport.fileName
        )
        assertNotNull(mdBook)
        assertTrue("Expected Markdown Databank entries to import", mdBook!!.entries.isNotEmpty())

        // 4. PNG iTXt chunk extraction (CCV3 Base64 payload)
        val cardJson = """{"spec":"chara_card_v3","data":{"name":"Lady Evelina","first_mes":"Welcome to the conservatory.","description":"Botanist of forbidden glasshouses."}}"""
        val b64 = java.util.Base64.getEncoder().encodeToString(cardJson.toByteArray(Charsets.UTF_8))
        val itxtData = java.io.ByteArrayOutputStream().apply {
            write("ccv3".toByteArray(Charsets.ISO_8859_1))
            write(0) // null after keyword
            write(0) // compressionFlag = 0 (uncompressed)
            write(0) // compressionMethod = 0
            write(0) // empty language tag
            write(0) // empty translated keyword
            write(b64.toByteArray(Charsets.UTF_8))
        }.toByteArray()
        val fakePng = java.io.ByteArrayOutputStream().apply {
            // PNG signature
            write(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A))
            // iTXt chunk
            write(java.nio.ByteBuffer.allocate(4).putInt(itxtData.size).array())
            write("iTXt".toByteArray(Charsets.US_ASCII))
            write(itxtData)
            write(byteArrayOf(0, 0, 0, 0)) // dummy CRC
            // IEND chunk
            write(byteArrayOf(0, 0, 0, 0))
            write("IEND".toByteArray(Charsets.US_ASCII))
            write(byteArrayOf(0, 0, 0, 0))
        }.toByteArray()

        val (_, pngCard) = LorebookAndCardCodec.importUniversalBytes(fakePng, "evelina.png")
        assertNotNull("Expected PNG iTXt card to be extracted", pngCard)
        assertEquals("Lady Evelina", pngCard!!.name)
    }

    @Test
    fun `Large 250-entry densely cross-referenced lorebook completes all scans without ANR or exponential blowup`() {
        val count = 250
        val entries = (1..count).map { idx ->
            val next1 = (idx % count) + 1
            val next2 = ((idx + 1) % count) + 1
            val next3 = ((idx + 2) % count) + 1
            val prev = if (idx == 1) count else idx - 1
            STEntry(
                uid = idx,
                comment = "[Lore] Sector_$idx Archive",
                key = listOf("Sector_$idx", "Beacon_$idx", "Guild_$idx"),
                keysecondary = listOf("Relic_$idx"),
                content = "----\n[Entity: Sector_$idx (Location)]\nSector_$idx borders Sector_$next1, Sector_$next2, and Sector_$next3, trading with Guild_$prev via Beacon_$next1.",
                preventRecursion = false,
                excludeRecursion = false,
                order = 100
            )
        }
        val heavyProject = UniverseProject(
            name = "Heavy 250-Entry Stress World",
            description = "Dense cycle and cascade benchmark",
            lorebook = STLorebookRoot(name = "Heavy 250", entries = entries)
        )

        val startMs = System.currentTimeMillis()
        val mentions = CrossRefAndAuditEngine.scanCrossReferences(heavyProject)
        val issues = CrossRefAndAuditEngine.runCanonAudit(heavyProject)
        val alerts = RecursionLinterEngine.auditRecursionAlerts(heavyProject)
        val sim = ActivationSimulatorEngine.simulateActivation(heavyProject, "We travel to Sector_1 and meet Guild_2.", 3)
        val elapsedMs = System.currentTimeMillis() - startMs

        assertTrue("Expected cross-references to be detected", mentions.isNotEmpty())
        assertTrue("Expected canon issues (including circular recursion) to be detected", issues.isNotEmpty())
        assertTrue("Expected recursion alerts (circular + deep cascade) to be detected", alerts.isNotEmpty())
        assertTrue("Expected activation simulator to trigger entries", sim.activatedSteps.isNotEmpty())
        assertTrue(
            "Expected all 4 analysis engines on 250 dense entries to complete well under 3000ms, took ${elapsedMs}ms",
            elapsedMs < 3000L
        )
    }

    @Test
    fun `Standalone BYOK profiles never initialize or require FirebaseApp`() {
        val nanoNoKey = com.example.model.ConnectionProfile(
            id = "test-nanogpt",
            name = "NanoGPT Test",
            providerType = com.example.model.AiProviderType.NANOGPT,
            baseUrl = com.example.model.AiProviderType.NANOGPT.defaultBaseUrl,
            apiKey = "",
            modelId = "deepseek-r1"
        )
        val nanoResult = kotlinx.coroutines.runBlocking {
            GeminiLoreService.testConnectionProfile(nanoNoKey)
        }
        val nanoErr = nanoResult.exceptionOrNull()?.message.orEmpty()
        assertFalse(
            "BYOK NanoGPT must never fail with FirebaseApp not initialized, got: $nanoErr",
            nanoErr.contains("FirebaseApp", ignoreCase = true)
        )
        assertTrue(
            "Expected missing API key validation error instead of Firebase crash, got: $nanoErr",
            nanoErr.contains("API key", ignoreCase = true)
        )

        val builtInProfile = com.example.model.ConnectionProfile(
            id = "test-builtin",
            name = "Built-in Gemini",
            providerType = com.example.model.AiProviderType.BUILT_IN_GEMINI,
            apiKey = ""
        )
        val builtInResult = kotlinx.coroutines.runBlocking {
            GeminiLoreService.testConnectionProfile(builtInProfile)
        }
        val builtInErr = builtInResult.exceptionOrNull()?.message.orEmpty()
        assertFalse(
            "Built-in Gemini without Firebase should return friendly standalone guidance, got: $builtInErr",
            builtInErr.contains("Default FirebaseApp is not initialized", ignoreCase = true)
        )
        assertTrue(
            "Expected clear standalone BYOK guidance message, got: $builtInErr",
            builtInErr.contains("standalone", ignoreCase = true)
        )
    }
}





