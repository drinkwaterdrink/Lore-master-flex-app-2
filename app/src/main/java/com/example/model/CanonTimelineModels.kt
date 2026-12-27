package com.example.model

import java.util.UUID

enum class TimelineEventKind(val label: String) {
    EVENT("Event"),
    FACT("Canon Fact"),
    BELIEF("Belief / Rumor"),
    THREAD("Open Thread")
}

enum class TimelineConflictState(val label: String) {
    CLEAR("Clear"),
    CONFLICT("Conflict"),
    EXPIRED("Expired")
}

/**
 * Story-time ordered canon memory record linked to lorebook entries and optional source turns.
 * Story time (`storyTimeLabel` / `sequenceOrder`) is kept distinct from edit timestamps (`createdAt` / `updatedAt`).
 */
data class CanonTimelineEvent(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val summary: String,
    val storyTimeLabel: String = "",
    val sequenceOrder: Int = 0,
    val kind: TimelineEventKind = TimelineEventKind.EVENT,
    val sourceTurnRef: String = "",
    val involvedEntryUids: List<Int> = emptyList(),
    val isInferred: Boolean = false,
    val expiresAfterStoryLabel: String = "",
    val conflictState: TimelineConflictState = TimelineConflictState.CLEAR,
    val conflictNote: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

object CanonTimelineEngine {
    fun sortedEvents(events: List<CanonTimelineEvent>): List<CanonTimelineEvent> =
        events.sortedWith(compareBy<CanonTimelineEvent> { it.sequenceOrder }.thenBy { it.createdAt })

    fun filterEvents(
        events: List<CanonTimelineEvent>,
        query: String = "",
        kindFilter: TimelineEventKind? = null,
        flaggedOnly: Boolean = false
    ): List<CanonTimelineEvent> {
        val needle = query.trim().lowercase()
        return sortedEvents(events).filter { event ->
            val matchesKind = kindFilter == null || event.kind == kindFilter
            val matchesFlag = !flaggedOnly ||
                event.conflictState != TimelineConflictState.CLEAR ||
                event.expiresAfterStoryLabel.isNotBlank()
            val matchesQuery = needle.isEmpty() ||
                event.title.lowercase().contains(needle) ||
                event.summary.lowercase().contains(needle) ||
                event.storyTimeLabel.lowercase().contains(needle) ||
                event.sourceTurnRef.lowercase().contains(needle) ||
                event.conflictNote.lowercase().contains(needle) ||
                event.expiresAfterStoryLabel.lowercase().contains(needle)
            matchesKind && matchesFlag && matchesQuery
        }
    }

    fun moveEvent(
        events: List<CanonTimelineEvent>,
        eventId: String,
        delta: Int
    ): List<CanonTimelineEvent> {
        val ordered = sortedEvents(events).toMutableList()
        val idx = ordered.indexOfFirst { it.id == eventId }
        if (idx < 0 || ordered.size <= 1) return ordered
        val targetIdx = (idx + delta).coerceIn(0, ordered.lastIndex)
        if (targetIdx == idx) return ordered
        val moved = ordered.removeAt(idx)
        ordered.add(targetIdx, moved)
        return ordered.mapIndexed { index, item -> item.copy(sequenceOrder = index) }
    }

    fun normalizeSequence(events: List<CanonTimelineEvent>): List<CanonTimelineEvent> =
        sortedEvents(events).mapIndexed { index, item -> item.copy(sequenceOrder = index) }

    fun fromDeltaProposal(
        proposal: DeltaLorebookProposal,
        sourceTurnRef: String,
        nextOrder: Int,
        linkedEntryUid: Int? = proposal.targetEntryUid
    ): CanonTimelineEvent {
        val now = System.currentTimeMillis()
        val cleanSummary = proposal.changeSummary.trim()
            .ifBlank { proposal.addedLines.joinToString(" ").trim() }
            .ifBlank { proposal.proposedFullContent.trim().take(280) }
        val kind = if (proposal.updateType == DeltaUpdateType.CREATE_NEW_ENTRY) {
            TimelineEventKind.EVENT
        } else {
            TimelineEventKind.FACT
        }
        return CanonTimelineEvent(
            title = proposal.targetEntryTitle.ifBlank { "Chat Delta Update" },
            summary = cleanSummary,
            storyTimeLabel = sourceTurnRef.trim(),
            sequenceOrder = nextOrder,
            kind = kind,
            sourceTurnRef = sourceTurnRef.trim(),
            involvedEntryUids = listOfNotNull(linkedEntryUid).distinct(),
            isInferred = true,
            createdAt = now,
            updatedAt = now
        )
    }

    fun detectInvolvedEntryUids(text: String, entries: List<STEntry>, limit: Int = 8): List<Int> {
        val haystack = text.lowercase()
        if (haystack.isBlank()) return emptyList()
        return entries
            .asSequence()
            .filterNot { it.isSectionDivider() }
            .filter { entry ->
                val titleCandidates = buildList {
                    val cleanTitle = entry.comment.substringAfter("]").substringBefore("—").trim().lowercase()
                    if (cleanTitle.length >= 4) add(cleanTitle)
                    entry.key.forEach { key ->
                        val clean = key.trim().lowercase()
                        if (clean.length >= 4) add(clean)
                    }
                }
                titleCandidates.any { term -> haystack.contains(term) }
            }
            .map { it.uid }
            .distinct()
            .take(limit)
            .toList()
    }
}
