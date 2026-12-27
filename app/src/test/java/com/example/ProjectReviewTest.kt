package com.example

import com.example.ai.GeminiLoreService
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
}
