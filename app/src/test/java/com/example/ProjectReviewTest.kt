package com.example

import com.example.ai.GeminiLoreService
import com.example.model.ForgeModule
import com.example.model.LorebookTableReadDraft
import com.example.model.LorebookTableReadQuestion
import com.example.model.ProjectReviewBase
import com.example.model.TableReadDraft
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
}
