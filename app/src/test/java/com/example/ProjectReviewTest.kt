package com.example

import com.example.model.ProjectReviewBase
import com.example.model.TableReadDraft
import com.example.model.TableReadQuestion
import com.example.model.UniverseProject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
}
