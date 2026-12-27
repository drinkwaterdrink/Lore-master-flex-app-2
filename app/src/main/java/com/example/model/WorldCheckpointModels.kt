package com.example.model

import java.util.UUID

/**
 * Durable point-in-time snapshot of a UniverseProject stored independently from short-term Undo.
 */
data class WorldCheckpoint(
    val id: String = UUID.randomUUID().toString(),
    val worldId: String,
    val label: String,
    val origin: String = "MANUAL",
    val revision: Long,
    val entryCount: Int,
    val cardCount: Int,
    val timelineCount: Int,
    val createdAt: Long = System.currentTimeMillis(),
    val snapshotJson: String
)

data class WorldCheckpointDiffSummary(
    val addedEntryTitles: List<String>,
    val removedEntryTitles: List<String>,
    val modifiedEntryTitles: List<String>,
    val cardDelta: Int,
    val timelineDelta: Int
) {
    val hasChanges: Boolean
        get() = addedEntryTitles.isNotEmpty() ||
            removedEntryTitles.isNotEmpty() ||
            modifiedEntryTitles.isNotEmpty() ||
            cardDelta != 0 ||
            timelineDelta != 0
}

object WorldCheckpointDiff {
    fun compare(current: UniverseProject, snapshot: UniverseProject): WorldCheckpointDiffSummary {
        val currentMap = current.lorebook.entries.associateBy { it.uid }
        val snapMap = snapshot.lorebook.entries.associateBy { it.uid }

        val added = currentMap
            .filterKeys { it !in snapMap }
            .values
            .map { "#${it.uid} ${it.comment.ifBlank { "Untitled" }}" }
        val removed = snapMap
            .filterKeys { it !in currentMap }
            .values
            .map { "#${it.uid} ${it.comment.ifBlank { "Untitled" }}" }
        val modified = currentMap
            .filterKeys { it in snapMap }
            .values
            .filter { entry ->
                val old = snapMap.getValue(entry.uid)
                old.comment != entry.comment ||
                    old.content != entry.content ||
                    old.key != entry.key ||
                    old.disable != entry.disable
            }
            .map { "#${it.uid} ${it.comment.ifBlank { "Untitled" }}" }

        return WorldCheckpointDiffSummary(
            addedEntryTitles = added,
            removedEntryTitles = removed,
            modifiedEntryTitles = modified,
            cardDelta = current.characterCards.size - snapshot.characterCards.size,
            timelineDelta = current.timelineEvents.size - snapshot.timelineEvents.size
        )
    }
}
