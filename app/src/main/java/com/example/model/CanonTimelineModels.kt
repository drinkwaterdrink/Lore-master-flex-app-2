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

    fun extractDeterministicTimelineCandidates(
        transcript: String,
        sourceTurnRef: String,
        entries: List<STEntry>,
        nextOrder: Int
    ): List<CanonTimelineEvent> {
        val now = System.currentTimeMillis()
        val lines = transcript
            .lines()
            .map { it.trim().removePrefix("-").removePrefix("*").trim() }
            .filter { it.length >= 12 }
            .take(6)
        if (lines.isEmpty()) return emptyList()
        return lines.mapIndexed { idx, line ->
            val lower = line.lowercase()
            val kind = when {
                lower.contains("rumor") || lower.contains("believes") || lower.contains("suspects") || lower.contains("thinks") ->
                    TimelineEventKind.BELIEF
                lower.contains("?") || lower.contains("promise") || lower.contains("vow") || lower.contains("unresolved") ->
                    TimelineEventKind.THREAD
                lower.contains("reveal") || lower.contains("learned") || lower.contains("discover") || lower.contains("secretly") ->
                    TimelineEventKind.FACT
                else -> TimelineEventKind.EVENT
            }
            val shortTitle = line.substringBefore(".").substringBefore("!").substringBefore("?").trim().take(54)
                .ifBlank { "Scene Beat ${idx + 1}" }
            CanonTimelineEvent(
                title = shortTitle,
                summary = line.take(280),
                storyTimeLabel = sourceTurnRef.trim(),
                sequenceOrder = nextOrder + idx,
                kind = kind,
                sourceTurnRef = sourceTurnRef.trim(),
                involvedEntryUids = detectInvolvedEntryUids(line, entries),
                isInferred = true,
                createdAt = now + idx,
                updatedAt = now + idx
            )
        }
    }

    fun parseTimelineSuggestionsJson(
        rawJson: String,
        sourceTurnRef: String,
        entries: List<STEntry>,
        nextOrder: Int
    ): List<CanonTimelineEvent> {
        val cleaned = rawJson.trim()
            .removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
        val validUids = entries.map { it.uid }.toSet()
        val now = System.currentTimeMillis()
        val array = runCatching {
            if (cleaned.startsWith("{")) {
                org.json.JSONObject(cleaned).optJSONArray("events") ?: org.json.JSONArray()
            } else {
                val start = cleaned.indexOf('[')
                val end = cleaned.lastIndexOf(']')
                if (start >= 0 && end > start) {
                    org.json.JSONArray(cleaned.substring(start, end + 1))
                } else org.json.JSONArray()
            }
        }.getOrDefault(org.json.JSONArray())

        return buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val title = obj.optString("title").trim()
                val summary = obj.optString("summary").trim()
                if (title.isBlank() && summary.isBlank()) continue
                val kind = runCatching {
                    TimelineEventKind.valueOf(obj.optString("kind", TimelineEventKind.EVENT.name).uppercase())
                }.getOrDefault(TimelineEventKind.EVENT)
                val uidsArr = obj.optJSONArray("involvedEntryUids")
                val parsedUids = if (uidsArr == null) emptyList() else (0 until uidsArr.length())
                    .map { uidsArr.optInt(it) }
                    .filter { it in validUids }
                    .distinct()
                val resolvedUids = parsedUids.ifEmpty { detectInvolvedEntryUids("$title $summary", entries) }
                add(
                    CanonTimelineEvent(
                        title = title.ifBlank { summary.take(48) },
                        summary = summary,
                        storyTimeLabel = obj.optString("storyTimeLabel").trim().ifBlank { sourceTurnRef.trim() },
                        sequenceOrder = nextOrder + i,
                        kind = kind,
                        sourceTurnRef = sourceTurnRef.trim(),
                        involvedEntryUids = resolvedUids,
                        isInferred = true,
                        expiresAfterStoryLabel = obj.optString("expiresAfterStoryLabel").trim(),
                        createdAt = now + i,
                        updatedAt = now + i
                    )
                )
            }
        }
    }
}
