package com.example

import com.example.data.LorebookAndCardCodec
import com.example.model.CanonTimelineEngine
import com.example.model.CanonTimelineEvent
import com.example.model.DeltaLorebookProposal
import com.example.model.DeltaUpdateType
import com.example.model.STEntry
import com.example.model.STLorebookRoot
import com.example.model.TimelineConflictState
import com.example.model.TimelineEventKind
import com.example.model.UniverseProject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CanonTimelineTest {
    private val sampleEntries = listOf(
        STEntry(uid = 10, comment = "[NPC] Seraphina Vance", key = listOf("seraphina", "vance"), content = "Envoy."),
        STEntry(uid = 11, comment = "[LOC] Hangar 18", key = listOf("hangar 18", "obsidian seal"), content = "Docking bay.")
    )

    @Test
    fun serializeAndDeserializePreservesTimelineEventsAndHandlesLegacyJson() {
        val event = CanonTimelineEvent(
            id = "evt-1",
            title = "Belltower Pact",
            summary = "Seraphina handed over the Obsidian Seal.",
            storyTimeLabel = "Day 4 · Midnight",
            sequenceOrder = 2,
            kind = TimelineEventKind.FACT,
            sourceTurnRef = "Turn 12",
            involvedEntryUids = listOf(10, 11),
            isInferred = true,
            expiresAfterStoryLabel = "End of Act 1",
            conflictState = TimelineConflictState.CONFLICT,
            conflictNote = "Contradicts older dossier."
        )
        val project = UniverseProject(
            id = "world-tl",
            name = "Timeline World",
            lorebook = STLorebookRoot(name = "Timeline World", entries = sampleEntries),
            timelineEvents = listOf(event)
        )
        val roundTripped = LorebookAndCardCodec.deserializeProject(LorebookAndCardCodec.serializeProject(project))
        assertEquals(1, roundTripped.timelineEvents.size)
        val restored = roundTripped.timelineEvents.single()
        assertEquals("evt-1", restored.id)
        assertEquals("Belltower Pact", restored.title)
        assertEquals("Day 4 · Midnight", restored.storyTimeLabel)
        assertEquals(TimelineEventKind.FACT, restored.kind)
        assertEquals(TimelineConflictState.CONFLICT, restored.conflictState)
        assertEquals(listOf(10, 11), restored.involvedEntryUids)
        assertTrue(restored.isInferred)
        assertEquals("End of Act 1", restored.expiresAfterStoryLabel)

        val legacy = LorebookAndCardCodec.deserializeProject("""{"id":"legacy-1","name":"Old World"}""")
        assertTrue(legacy.timelineEvents.isEmpty())
    }

    @Test
    fun moveEventReordersDeterministicallyAndNormalizesSequence() {
        val e1 = CanonTimelineEvent(id = "1", title = "First", summary = "", sequenceOrder = 0, createdAt = 1L)
        val e2 = CanonTimelineEvent(id = "2", title = "Second", summary = "", sequenceOrder = 1, createdAt = 2L)
        val e3 = CanonTimelineEvent(id = "3", title = "Third", summary = "", sequenceOrder = 2, createdAt = 3L)

        val movedUp = CanonTimelineEngine.moveEvent(listOf(e1, e2, e3), "3", -1)
        assertEquals(listOf("1", "3", "2"), movedUp.map { it.id })
        assertEquals(listOf(0, 1, 2), movedUp.map { it.sequenceOrder })

        val movedDown = CanonTimelineEngine.moveEvent(movedUp, "1", 2)
        assertEquals(listOf("3", "2", "1"), movedDown.map { it.id })
        assertEquals(listOf(0, 1, 2), movedDown.map { it.sequenceOrder })
    }

    @Test
    fun filterEventsMatchesQueryKindAndFlaggedExpiry() {
        val clearEvent = CanonTimelineEvent(
            id = "a", title = "Arrival", summary = "Ship docks.",
            storyTimeLabel = "Day 1", kind = TimelineEventKind.EVENT
        )
        val rumor = CanonTimelineEvent(
            id = "b", title = "Dock Whisper", summary = "Rumor of syndicate.",
            storyTimeLabel = "Day 2", sourceTurnRef = "Turn 7",
            kind = TimelineEventKind.BELIEF, expiresAfterStoryLabel = "After raid"
        )
        val conflict = CanonTimelineEvent(
            id = "c", title = "Seal Ownership", summary = "Two holders named.",
            kind = TimelineEventKind.FACT, conflictState = TimelineConflictState.CONFLICT
        )
        val all = listOf(clearEvent, rumor, conflict)

        assertEquals(listOf("b"), CanonTimelineEngine.filterEvents(all, query = "turn 7").map { it.id })
        assertEquals(listOf("a"), CanonTimelineEngine.filterEvents(all, kindFilter = TimelineEventKind.EVENT).map { it.id })
        assertEquals(listOf("b", "c"), CanonTimelineEngine.filterEvents(all, flaggedOnly = true).map { it.id })
    }

    @Test
    fun fromDeltaProposalAndDetectInvolvedEntryUidsLinkMatchingEntries() {
        val proposal = DeltaLorebookProposal(
            updateType = DeltaUpdateType.UPDATE_EXISTING_ENTRY,
            targetEntryUid = 10,
            entryTitle = "[NPC] Seraphina Vance",
            afterContent = "Updated bio",
            rationale = "Revealed syndicate alliance."
        )
        val event = CanonTimelineEngine.fromDeltaProposal(proposal, "Turn 12 · Hangar", nextOrder = 3)
        assertEquals("[NPC] Seraphina Vance", event.title)
        assertEquals("Turn 12 · Hangar", event.storyTimeLabel)
        assertEquals(listOf(10), event.involvedEntryUids)
        assertTrue(event.isInferred)
        assertEquals(3, event.sequenceOrder)
        assertEquals(TimelineEventKind.FACT, event.kind)

        val matched = CanonTimelineEngine.detectInvolvedEntryUids("Seraphina met inside Hangar 18.", sampleEntries)
        assertEquals(listOf(10, 11), matched)
    }
}
