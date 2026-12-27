package com.example

import com.example.model.ProposalQueueEngine
import com.example.model.ProposalQueueStatus
import com.example.model.ProposalSource
import com.example.model.QueuedProposalItem
import com.example.model.STEntry
import com.example.model.STLorebookRoot
import com.example.model.UniverseProject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProposalReviewQueueTest {
    @Test
    fun applyAcceptedItemsBlocksManualEditConflictWithoutOverwriting() {
        val project = UniverseProject(
            id = "w1",
            name = "Test World",
            revision = 5L,
            lorebook = STLorebookRoot(
                entries = listOf(STEntry(uid = 1, comment = "Harbor", content = "Manually edited text."))
            )
        )
        val stale = QueuedProposalItem(
            id = "q1",
            worldId = "w1",
            source = ProposalSource.CHAT_DELTA,
            title = "Harbor update",
            summary = "Stale delta",
            targetEntryUid = 1,
            beforeText = "Old text before edit.",
            afterText = "Overwrite attempt.",
            baseRevision = 2L,
            status = ProposalQueueStatus.ACCEPTED
        )

        val (resultProject, resultItems) = ProposalQueueEngine.applyAcceptedItems(project, listOf(stale))
        assertEquals("Manually edited text.", resultProject.lorebook.entries.single().content)
        assertEquals(ProposalQueueStatus.CONFLICT, resultItems.single().status)
        assertTrue(resultItems.single().errorDetail.contains("edited manually"))
    }

    @Test
    fun applyAcceptedItemsPreservesSkippedAppliedAndCreatesNewEntries() {
        val project = UniverseProject(
            id = "w1",
            name = "Test World",
            revision = 3L,
            lorebook = STLorebookRoot(entries = listOf(STEntry(uid = 1, comment = "Existing", content = "Keep")))
        )
        val skipped = QueuedProposalItem(
            id = "s1", worldId = "w1", source = ProposalSource.AUDIT_AI,
            title = "Skip me", summary = "", baseRevision = 3L,
            status = ProposalQueueStatus.SKIPPED, dismissalReason = "Keep canon"
        )
        val newItem = QueuedProposalItem(
            id = "n1", worldId = "w1", source = ProposalSource.CANON_EXPANDER,
            title = "Iron Bridge", summary = "Missing bridge lore",
            afterText = "The bridge spans the gorge.", proposedKeys = listOf("iron bridge"),
            baseRevision = 3L, status = ProposalQueueStatus.ACCEPTED
        )

        val (nextProject, nextItems) = ProposalQueueEngine.applyAcceptedItems(project, listOf(skipped, newItem))
        assertEquals(2, nextProject.lorebook.entries.size)
        assertTrue(nextProject.lorebook.entries.any { it.comment == "Iron Bridge" })
        assertEquals(ProposalQueueStatus.SKIPPED, nextItems[0].status)
        assertEquals("Keep canon", nextItems[0].dismissalReason)
        assertEquals(ProposalQueueStatus.APPLIED, nextItems[1].status)
    }

    @Test
    fun proposalQueueSerializesAndDeserializesWithDismissalReasons() {
        val items = listOf(
            QueuedProposalItem(
                id = "p1", worldId = "w1", source = ProposalSource.AUDIT_DETERMINISTIC,
                title = "Broad key", summary = "Narrow trigger", targetEntryUid = 7,
                beforeText = "a", afterText = "b", proposedKeys = listOf("vault"),
                baseRevision = 4L, status = ProposalQueueStatus.SKIPPED, dismissalReason = "Duplicate"
            )
        )
        val restored = ProposalQueueEngine.deserializeListFromJson(ProposalQueueEngine.serializeListToJson(items))
        assertEquals(1, restored.size)
        assertEquals("p1", restored.single().id)
        assertEquals(ProposalSource.AUDIT_DETERMINISTIC, restored.single().source)
        assertEquals(ProposalQueueStatus.SKIPPED, restored.single().status)
        assertEquals("Duplicate", restored.single().dismissalReason)
        assertEquals(7, restored.single().targetEntryUid)
        assertEquals(listOf("vault"), restored.single().proposedKeys)
    }
}
