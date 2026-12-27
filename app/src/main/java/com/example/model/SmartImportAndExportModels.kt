package com.example.model

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class ImportConflictStrategy(val label: String) {
    KEEP_BOTH("Keep Both"),
    REPLACE_EXISTING("Replace"),
    SKIP_IMPORTED("Skip")
}

enum class StagedExportStatus(val label: String) {
    READY("Ready"),
    SAVED("Saved"),
    FAILED("Failed")
}

data class StagedBatchExportItem(
    val target: UniversalExportTarget,
    val fileName: String,
    val mimeType: String,
    val payloadString: String,
    val byteSize: Int,
    val status: StagedExportStatus = StagedExportStatus.READY,
    val errorDetail: String = ""
)

data class SmartImportEntryConflict(
    val importedIndex: Int,
    val importedEntry: STEntry,
    val matchedExistingUid: Int,
    val matchedExistingTitle: String,
    val matchReason: String
)

data class SmartImportCardConflict(
    val importedCard: CharacterCardV2,
    val matchedExistingId: String,
    val matchedExistingName: String,
    val matchReason: String
)

data class PendingSmartImportPreview(
    val fileName: String,
    val targetWorldId: String,
    val targetWorldName: String,
    val baseRevision: Long,
    val importedLorebook: STLorebookRoot?,
    val importedCard: CharacterCardV2?,
    val entryConflicts: List<SmartImportEntryConflict>,
    val cardConflict: SmartImportCardConflict?,
    val cleanEntryCount: Int,
    val hasEmbeddedPortrait: Boolean
)

data class ExportHistoryRecord(
    val id: String = UUID.randomUUID().toString(),
    val worldId: String,
    val formatLabel: String,
    val fileName: String,
    val sourceRevision: Long,
    val byteSize: Int,
    val createdAt: Long = System.currentTimeMillis()
) {
    companion object {
        fun serializeListToJson(records: List<ExportHistoryRecord>): String {
            val arr = JSONArray()
            records.forEach { r ->
                arr.put(
                    JSONObject()
                        .put("id", r.id)
                        .put("worldId", r.worldId)
                        .put("formatLabel", r.formatLabel)
                        .put("fileName", r.fileName)
                        .put("sourceRevision", r.sourceRevision)
                        .put("byteSize", r.byteSize)
                        .put("createdAt", r.createdAt)
                )
            }
            return arr.toString()
        }

        fun deserializeListFromJson(raw: String): List<ExportHistoryRecord> = runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        ExportHistoryRecord(
                            id = o.optString("id").ifBlank { continue },
                            worldId = o.optString("worldId", ""),
                            formatLabel = o.optString("formatLabel", "Export"),
                            fileName = o.optString("fileName", "export"),
                            sourceRevision = o.optLong("sourceRevision", 1L),
                            byteSize = o.optInt("byteSize", 0),
                            createdAt = o.optLong("createdAt", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}

object SmartImportEngine {
    fun analyzeMergeConflicts(
        target: UniverseProject,
        fileName: String,
        importedLorebook: STLorebookRoot?,
        importedCard: CharacterCardV2?
    ): PendingSmartImportPreview {
        val entries = importedLorebook?.entries.orEmpty()
        val existingByTitle = target.lorebook.entries
            .filter { it.comment.isNotBlank() }
            .associateBy { it.comment.trim().lowercase() }
        val existingByUid = target.lorebook.entries.associateBy { it.uid }

        val conflicts = mutableListOf<SmartImportEntryConflict>()
        var cleanCount = 0
        entries.forEachIndexed { idx, entry ->
            val titleKey = entry.comment.trim().lowercase()
            val titleMatch = if (titleKey.isNotEmpty()) existingByTitle[titleKey] else null
            val uidMatch = if (titleMatch == null && titleKey.isEmpty()) existingByUid[entry.uid] else null
            val match = titleMatch ?: uidMatch
            if (match != null) {
                val reason = if (titleMatch != null) {
                    "Matching title '${match.comment}'"
                } else {
                    "Matching UID #${match.uid}"
                }
                conflicts.add(
                    SmartImportEntryConflict(
                        importedIndex = idx,
                        importedEntry = entry,
                        matchedExistingUid = match.uid,
                        matchedExistingTitle = match.comment.ifBlank { "Entry #${match.uid}" },
                        matchReason = reason
                    )
                )
            } else {
                cleanCount++
            }
        }

        val cardConflict = importedCard?.let { card ->
            val byId = target.characterCards.find { it.id == card.id }
            val byName = if (byId == null && card.name.isNotBlank()) {
                target.characterCards.find { it.name.trim().equals(card.name.trim(), ignoreCase = true) }
            } else null
            val matched = byId ?: byName
            matched?.let {
                SmartImportCardConflict(
                    importedCard = card,
                    matchedExistingId = it.id,
                    matchedExistingName = it.name,
                    matchReason = if (byId != null) "Matching card ID" else "Matching card name '${it.name}'"
                )
            }
        }

        return PendingSmartImportPreview(
            fileName = fileName,
            targetWorldId = target.id,
            targetWorldName = target.name,
            baseRevision = target.revision,
            importedLorebook = importedLorebook,
            importedCard = importedCard,
            entryConflicts = conflicts,
            cardConflict = cardConflict,
            cleanEntryCount = cleanCount,
            hasEmbeddedPortrait = importedCard?.portraitAssetHash?.isNotBlank() == true
        )
    }

    fun applyMerge(
        target: UniverseProject,
        preview: PendingSmartImportPreview,
        entryStrategies: Map<Int, ImportConflictStrategy> = emptyMap(),
        cardStrategy: ImportConflictStrategy = ImportConflictStrategy.KEEP_BOTH,
        defaultStrategy: ImportConflictStrategy = ImportConflictStrategy.KEEP_BOTH
    ): UniverseProject {
        val conflictByIndex = preview.entryConflicts.associateBy { it.importedIndex }
        val replaceByExistingUid = mutableMapOf<Int, STEntry>()
        val entriesToAppend = mutableListOf<STEntry>()

        preview.importedLorebook?.entries.orEmpty().forEachIndexed { idx, entry ->
            val conflict = conflictByIndex[idx]
            if (conflict == null) {
                entriesToAppend.add(entry)
            } else {
                val chosen = entryStrategies[idx] ?: defaultStrategy
                when (chosen) {
                    ImportConflictStrategy.REPLACE_EXISTING -> {
                        replaceByExistingUid[conflict.matchedExistingUid] = entry
                    }
                    ImportConflictStrategy.KEEP_BOTH -> {
                        entriesToAppend.add(entry)
                    }
                    ImportConflictStrategy.SKIP_IMPORTED -> Unit
                }
            }
        }

        val updatedExisting = target.lorebook.entries.map { existing ->
            val replacement = replaceByExistingUid[existing.uid]
            if (replacement != null) {
                replacement.copy(uid = existing.uid, displayIndex = existing.displayIndex)
            } else {
                existing
            }
        }

        var nextUid = (updatedExisting.maxOfOrNull { it.uid } ?: 100) + 1
        val remappedAppended = entriesToAppend.mapIndexed { offset, entry ->
            entry.copy(uid = nextUid++, displayIndex = updatedExisting.size + offset)
        }

        val updatedCards = if (preview.importedCard == null) {
            target.characterCards
        } else {
            val conflict = preview.cardConflict
            if (conflict == null) {
                target.characterCards + preview.importedCard
            } else {
                when (cardStrategy) {
                    ImportConflictStrategy.REPLACE_EXISTING -> {
                        target.characterCards.map { c ->
                            if (c.id == conflict.matchedExistingId) preview.importedCard.copy(id = c.id) else c
                        }
                    }
                    ImportConflictStrategy.KEEP_BOTH -> {
                        val safeId = if (target.characterCards.any { it.id == preview.importedCard.id }) {
                            UUID.randomUUID().toString()
                        } else {
                            preview.importedCard.id
                        }
                        target.characterCards + preview.importedCard.copy(id = safeId)
                    }
                    ImportConflictStrategy.SKIP_IMPORTED -> target.characterCards
                }
            }
        }

        return target.copy(
            lorebook = target.lorebook.copy(entries = updatedExisting + remappedAppended),
            characterCards = updatedCards
        )
    }
}
