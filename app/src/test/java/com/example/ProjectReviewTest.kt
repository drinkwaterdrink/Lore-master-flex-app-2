package com.example

import com.example.ai.GeminiLoreService
import com.example.model.CharacterCardV2
import com.example.model.ForgeModule
import com.example.model.LorebookTableReadApproval
import com.example.model.LorebookTableReadDraft
import com.example.model.LorebookTableReadQuestion
import com.example.model.ProjectReviewBase
import com.example.model.TableReadDraft
import com.example.model.TableReadExpansionGoal
import com.example.model.TableReadMode
import com.example.model.TableReadQuestion
import com.example.model.UniverseProject
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProjectReviewTest {
    private val world = UniverseProject(id = "world", revision = 11, name = "Original")
    private val base = ProjectReviewBase(world)

    @Test
    fun anInvalidSecondChangePreventsTheWholeBatch() {
        val result = base.prepare(world, listOf("Rename", "")) { current, name ->
            name.takeIf { it.isNotBlank() }?.let { current.copy(name = it) }
        }
        assertNull(result)
        assertEquals("Original", world.name)
    }

    @Test
    fun aValidBatchStagesChangesInOrderAndRejectsAStaleWorld() {
        val changes = listOf("one", "two")
        val append: (UniverseProject, String) -> UniverseProject = { current, suffix ->
            current.copy(name = "${current.name} $suffix")
        }
        assertEquals("Original one two", base.prepare(world, changes, append)?.name)
        assertNull(base.prepare(world.copy(revision = 12), changes, append))
    }

    @Test
    fun tableReadKeepsDraftIdentityAndPreservesUnansweredFields() {
        val draft = TableReadDraft("draft", mapOf(TableReadQuestion.NAME to " Mira ", TableReadQuestion.VOICE to "Quiet"))
        val card = checkNotNull(draft.toCard())
        assertEquals("draft", card.id)
        assertEquals("Mira", card.name)
        assertEquals("Quiet", card.voiceCadence)
        assertEquals("", card.firstMes)
        assertNull(TableReadDraft().toCard())
    }

    @Test
    fun tableReadAiSuggestionsNeverOverwriteAuthorAnswersOrLockedBlanks() {
        val draft = TableReadDraft(
            id = "draft-ai",
            answers = mapOf(TableReadQuestion.NAME to "Mira"),
            lockedFields = setOf(TableReadQuestion.GREETING)
        ).mergeAiSuggestions(
            proposed = mapOf(
                TableReadQuestion.NAME to "Overwritten Name",
                TableReadQuestion.GREETING to "Hello there!",
                TableReadQuestion.VOICE to "  Dry and clipped  "
            ),
            followUp = "What do they fear?"
        )

        assertEquals("Mira", draft.answers[TableReadQuestion.NAME])
        assertEquals(mapOf(TableReadQuestion.VOICE to "Dry and clipped"), draft.aiSuggestions)
        assertFalse(TableReadQuestion.GREETING in draft.aiSuggestions)
        assertEquals("What do they fear?", draft.lastFollowUpQuestion)

        // Unaccepted AI suggestions never reach the card.
        val beforeAccept = checkNotNull(draft.toCard())
        assertEquals("", beforeAccept.voiceCadence)

        val accepted = draft.acceptSuggestion(TableReadQuestion.VOICE)
        assertTrue(accepted.aiSuggestions.isEmpty())
        assertEquals("Dry and clipped", checkNotNull(accepted.toCard()).voiceCadence)
    }

    @Test
    fun tableReadDraftJsonRoundTripsAndReadsLegacyFormat() {
        val original = TableReadDraft(
            id = "draft-json",
            answers = mapOf(TableReadQuestion.NAME to "Sera", TableReadQuestion.ROLE to "Archivist"),
            mode = TableReadMode.DEEP,
            lockedFields = setOf(TableReadQuestion.AGENDA),
            aiSuggestions = mapOf(TableReadQuestion.VOICE to "Measured"),
            lastFollowUpQuestion = "Who taught them?"
        )
        val restored = checkNotNull(TableReadDraft.deserializeFromJson(original.serializeToJson()))
        assertEquals(original, restored)

        val legacy = TableReadDraft.deserializeFromJson("""{"id":"legacy-1","NAME":"Kael","VOICE":"Low"}""")
        assertNotNull(legacy)
        assertEquals("legacy-1", legacy?.id)
        assertEquals(TableReadMode.QUICK, legacy?.mode)
        assertEquals("Kael", legacy?.answers?.get(TableReadQuestion.NAME))
        assertEquals("Low", legacy?.answers?.get(TableReadQuestion.VOICE))
        assertTrue(legacy?.lockedFields?.isEmpty() == true)
    }

    @Test
    fun parseTableReadAiJsonFiltersUnknownAndBlankFields() {
        val parsed = GeminiLoreService.parseTableReadAiJson(
            JSONObject(
                """
                {
                  "suggestions": {
                    "role": " Smuggler ",
                    "VOICE": "   ",
                    "UNKNOWN_FIELD": "Ignored"
                  },
                  "followUpQuestion": " What debt do they owe? "
                }
                """.trimIndent()
            )
        )
        assertEquals(mapOf(TableReadQuestion.ROLE to "Smuggler"), parsed.suggestions)
        assertEquals("What debt do they owe?", parsed.followUpQuestion)
    }

    @Test
    fun lorebookTableReadPreservesAuthorAnswersAndLockedBlanks() {
        val draft = LorebookTableReadDraft(
            id = "lb-ai",
            answers = mapOf(LorebookTableReadQuestion.PREMISE to "A flooded library city."),
            lockedFields = setOf(LorebookTableReadQuestion.WORLD_RULES)
        ).mergeAiSuggestions(
            proposed = mapOf(
                LorebookTableReadQuestion.PREMISE to "Different premise",
                LorebookTableReadQuestion.WORLD_RULES to "No fire magic",
                LorebookTableReadQuestion.FACTIONS to "  Bellkeepers vs. Divers  "
            ),
            followUp = "Who controls the locks?"
        )

        assertEquals("A flooded library city.", draft.answers[LorebookTableReadQuestion.PREMISE])
        assertEquals(mapOf(LorebookTableReadQuestion.FACTIONS to "Bellkeepers vs. Divers"), draft.aiSuggestions)
        assertFalse(LorebookTableReadQuestion.WORLD_RULES in draft.aiSuggestions)
        assertEquals("Who controls the locks?", draft.lastFollowUpQuestion)

        val accepted = draft.acceptSuggestion(LorebookTableReadQuestion.FACTIONS)
        assertTrue(accepted.aiSuggestions.isEmpty())
        assertEquals("Bellkeepers vs. Divers", accepted.answers[LorebookTableReadQuestion.FACTIONS])
    }

    @Test
    fun lorebookTableReadToForgeHandoffBuildsPillarsAndStarterIdeas() {
        assertNull(LorebookTableReadDraft().toForgeHandoff())

        val explicit = LorebookTableReadDraft(
            id = "lb-1",
            answers = mapOf(
                LorebookTableReadQuestion.PREMISE to "Sunken archive city.",
                LorebookTableReadQuestion.PILLARS to "- Flooded Vaults\n2. Ink Guilds",
                LorebookTableReadQuestion.STARTER_ENTRIES to "- The Tide Gate\n- Guild Ledger"
            )
        )
        val explicitHandoff = checkNotNull(explicit.toForgeHandoff())
        assertEquals(listOf("Flooded Vaults", "Ink Guilds"), explicitHandoff.pillars.map { it.title })
        assertEquals(listOf("The Tide Gate", "Guild Ledger"), explicitHandoff.starterIdeas)

        val fallback = LorebookTableReadDraft(
            id = "lb-2",
            answers = mapOf(
                LorebookTableReadQuestion.PREMISE to "Sunken archive city.",
                LorebookTableReadQuestion.LOCATIONS to "The Brass Cistern",
                LorebookTableReadQuestion.FACTIONS to "The Bellkeepers"
            )
        )
        val fallbackHandoff = checkNotNull(fallback.toForgeHandoff())
        assertEquals(listOf(ForgeModule.LOCATIONS, ForgeModule.FACTIONS), fallbackHandoff.pillars.map { it.targetModule })
    }

    @Test
    fun lorebookTableReadJsonRoundTrips() {
        val original = LorebookTableReadDraft(
            id = "lb-json",
            answers = mapOf(LorebookTableReadQuestion.PREMISE to "Skyships over salt flats"),
            mode = TableReadMode.DEEP,
            lockedFields = setOf(LorebookTableReadQuestion.TONE_AND_AVOID),
            aiSuggestions = mapOf(LorebookTableReadQuestion.LOCATIONS to "Salt Spire"),
            lastFollowUpQuestion = "What powers the hulls?"
        )
        assertEquals(original, LorebookTableReadDraft.deserializeFromJson(original.serializeToJson()))
    }

    @Test
    fun parseLorebookTableReadAiJsonFiltersUnknownAndBlankFields() {
        val parsed = GeminiLoreService.parseLorebookTableReadAiJson(
            JSONObject(
                """
                {
                  "suggestions": {
                    "locations": " Glass Dock ",
                    "FACTIONS": "   ",
                    "UNKNOWN": "Ignored"
                  },
                  "followUpQuestion": " Who taxes the harbor? "
                }
                """.trimIndent()
            )
        )
        assertEquals(mapOf(LorebookTableReadQuestion.LOCATIONS to "Glass Dock"), parsed.suggestions)
        assertEquals("Who taxes the harbor?", parsed.followUpQuestion)
    }

    @Test
    fun lorebookTableReadSelectiveApprovalSendsOnlyCheckedItemsAndIsIdempotentOnRetry() {
        val originalWorld = world.copy(
            wizardState = world.wizardState.copy(hardRules = "Keep original rule")
        )
        val draft = LorebookTableReadDraft(
            id = "lb-selective",
            answers = mapOf(
                LorebookTableReadQuestion.PREMISE to "A city of sunken bells.",
                LorebookTableReadQuestion.WORLD_RULES to "New unapproved rule",
                LorebookTableReadQuestion.PILLARS to "- Bellkeepers\n- Tide Courts",
                LorebookTableReadQuestion.STARTER_ENTRIES to "- The Drowned Spire\n- Salt Ledger"
            )
        )
        val full = checkNotNull(draft.toForgeHandoff())
        val approved = checkNotNull(
            full.filterApproved(
                LorebookTableReadApproval(
                    includePremise = true,
                    includeWorldRules = false,
                    includeToneAndAvoid = false,
                    approvedPillarIds = setOf(full.pillars.first().id),
                    approvedStarterIdeas = setOf("The Drowned Spire")
                )
            )
        )
        val updated = checkNotNull(
            ProjectReviewBase(originalWorld).prepare(originalWorld, listOf(approved)) { current, brief ->
                brief.applyTo(current)
            }
        )

        assertEquals("A city of sunken bells.", updated.wizardState.freeformScenario)
        assertEquals("Keep original rule", updated.wizardState.hardRules)
        assertEquals(listOf("Bellkeepers"), updated.wizardState.storyPillars.map { it.title })
        assertEquals("The Drowned Spire", updated.wizardState.mustInclude)
        assertTrue(updated.lorebook.entries.isEmpty())

        // Duplicate save / retry is idempotent and creates no duplicate pillars.
        assertEquals(updated, approved.applyTo(updated))
    }

    @Test
    fun lorebookTableReadRejectsEmptyApprovalStaleRevisionAndSwitchedWorld() {
        val draft = LorebookTableReadDraft(
            id = "lb-guard",
            answers = mapOf(LorebookTableReadQuestion.PREMISE to "Clockwork harbor.")
        )
        val full = checkNotNull(draft.toForgeHandoff())
        assertNull(
            full.filterApproved(
                LorebookTableReadApproval(
                    includePremise = false,
                    includeWorldRules = false,
                    includeToneAndAvoid = false
                )
            )
        )
        assertNull(
            base.prepare(world.copy(revision = world.revision + 1), listOf(full)) { w, b -> b.applyTo(w) }
        )
        assertNull(
            base.prepare(world.copy(id = "other-world"), listOf(full)) { w, b -> b.applyTo(w) }
        )
    }

    @Test
    fun tableReadExistingCardExpansionPreservesUnrelatedFieldsAndAppliesOnlyApprovedChanges() {
        val existing = CharacterCardV2(
            id = "card-elena",
            name = "Elena",
            roleTitle = "Courier",
            portraitAssetHash = "hash-portrait-1",
            alternateGreetings = listOf("Alt greeting 1"),
            linkedLoreEntryUid = 42,
            rawExtensionsJson = """{"custom":true}""",
            voiceCadence = "",
            hiddenAgenda = "Old secret"
        )
        val draft = TableReadDraft.fromExistingCard(existing, TableReadExpansionGoal.EXPAND_DEPTH).copy(
            answers = TableReadDraft.fromExistingCard(existing).answers + mapOf(
                TableReadQuestion.VOICE to "Dry wit, clipped sentences",
                TableReadQuestion.AGENDA to "New secret"
            )
        )
        val updated = checkNotNull(draft.applyToExistingCard(existing, setOf(TableReadQuestion.VOICE)))
        assertEquals("Dry wit, clipped sentences", updated.voiceCadence)
        assertEquals("Old secret", updated.hiddenAgenda)
        assertEquals("hash-portrait-1", updated.portraitAssetHash)
        assertEquals(listOf("Alt greeting 1"), updated.alternateGreetings)
        assertEquals(42, updated.linkedLoreEntryUid)
        assertEquals("""{"custom":true}""", updated.rawExtensionsJson)

        // Idempotent on retry: applying the same approved fields again returns null.
        assertNull(draft.applyToExistingCard(updated, setOf(TableReadQuestion.VOICE)))
    }

    @Test
    fun tableReadExistingCardCannotClearNameAndRoundTripsJson() {
        val existing = CharacterCardV2(id = "card-1", name = "Kael")
        val blankNameDraft = TableReadDraft.fromExistingCard(existing).let {
            it.copy(answers = it.answers + (TableReadQuestion.NAME to "   "))
        }
        assertNull(blankNameDraft.applyToExistingCard(existing))

        val roundTripped = checkNotNull(
            TableReadDraft.deserializeFromJson(
                TableReadDraft.fromExistingCard(existing, TableReadExpansionGoal.CHECK_CONSISTENCY).serializeToJson()
            )
        )
        assertEquals("card-1", roundTripped.targetCardId)
        assertEquals(TableReadExpansionGoal.CHECK_CONSISTENCY, roundTripped.expansionGoal)
    }
}
