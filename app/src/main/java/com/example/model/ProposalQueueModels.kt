package com.example.model

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class ProposalSource(val label: String, val isMachineGenerated: Boolean) {
    AUDIT_DETERMINISTIC("Audit · Rule", false),
    AUDIT_AI("Audit · AI", true),
    ARCHITECT("World Architect", true),
    FORGE("AI Forge", true),
    CANON_EXPANDER("Canon Expander", true),
    CHAT_DELTA("Chat-to-Delta", true)
}

enum class ProposalQueueStatus(val label: String) {
    PENDING("Pending"),
    ACCEPTED("Accepted"),
    SKIPPED("Skipped"),
    CONFLICT("Conflict"),
    FAILED("Failed"),
    APPLIED("Applied")
}

data class QueuedProposalItem(
    val id: String = UUID.randomUUID().toString(),
    val worldId: String,
    val source: ProposalSource,
    val title: String,
    val summary: String,
    val targetEntryUid: Int? = null,
    val targetEntryTitle: String = "",
    val beforeText: String = "",
    val afterText: String = "",
    val proposedKeys: List<String> = emptyList(),
    val baseRevision: Long,
    val status: ProposalQueueStatus = ProposalQueueStatus.PENDING,
    val dismissalReason: String = "",
    val errorDetail: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

object ProposalQueueEngine {
    fun detectConflict(item: QueuedProposalItem, project: UniverseProject): String? {
        if (item.worldId != project.id) return "Proposal belongs to another world."
        val uid = item.targetEntryUid ?: return null
        val existing = project.lorebook.entries.find { it.uid == uid }
        if (existing == null && item.beforeText.isNotBlank()) {
            return "Target entry #$uid was deleted."
        }
        if (existing != null &&
            item.beforeText.isNotBlank() &&
            existing.content != item.beforeText &&
            project.revision > item.baseRevision
        ) {
            return "Entry #$uid was edited manually (rev ${item.baseRevision} → ${project.revision})."
        }
        return null
    }

    /**
     * Applies only ACCEPTED items in order. Non-ACCEPTED items (PENDING, SKIPPED, APPLIED,
     * CONFLICT, FAILED) are preserved untouched so retries never lose prior decisions.
     */
    fun applyAcceptedItems(
        project: UniverseProject,
        items: List<QueuedProposalItem>
    ): Pair<UniverseProject, List<QueuedProposalItem>> {
        var working = project
        val now = System.currentTimeMillis()
        val updatedItems = items.map { item ->
            if (item.status != ProposalQueueStatus.ACCEPTED) return@map item

            val conflict = detectConflict(item, working)
            if (conflict != null) {
                return@map item.copy(
                    status = ProposalQueueStatus.CONFLICT,
                    errorDetail = conflict,
                    updatedAt = now
                )
            }

            val uid = item.targetEntryUid
            if (uid != null) {
                val existing = working.lorebook.entries.find { it.uid == uid }
                if (existing != null) {
                    val revisedContent = item.afterText.ifBlank { existing.content }
                    val mergedKeys = if (item.proposedKeys.isNotEmpty()) {
                        (existing.key + item.proposedKeys).distinct()
                    } else {
                        existing.key
                    }
                    working = working.copy(
                        lorebook = working.lorebook.copy(
                            entries = working.lorebook.entries.map { entry ->
                                if (entry.uid == uid) entry.copy(content = revisedContent, key = mergedKeys) else entry
                            }
                        )
                    )
                    return@map item.copy(
                        status = ProposalQueueStatus.APPLIED,
                        errorDetail = "",
                        updatedAt = now
                    )
                }
            }

            if (item.afterText.isNotBlank()) {
                val nextUid = (working.lorebook.entries.maxOfOrNull { it.uid } ?: 100) + 1
                val newEntry = STEntry(
                    uid = nextUid,
                    comment = item.targetEntryTitle.ifBlank { item.title },
                    key = item.proposedKeys.ifEmpty { listOf(item.title.trim().lowercase()) },
                    content = item.afterText,
                    displayIndex = working.lorebook.entries.size
                )
                working = working.copy(
                    lorebook = working.lorebook.copy(entries = working.lorebook.entries + newEntry)
                )
                return@map item.copy(
                    status = ProposalQueueStatus.APPLIED,
                    errorDetail = "",
                    updatedAt = now
                )
            }

            item.copy(
                status = ProposalQueueStatus.FAILED,
                errorDetail = "No proposed text to apply.",
                updatedAt = now
            )
        }
        return working to updatedItems
    }

    fun serializeListToJson(items: List<QueuedProposalItem>): String {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject()
                    .put("id", item.id)
                    .put("worldId", item.worldId)
                    .put("source", item.source.name)
                    .put("title", item.title)
                    .put("summary", item.summary)
                    .apply { if (item.targetEntryUid != null) put("targetEntryUid", item.targetEntryUid) }
                    .put("targetEntryTitle", item.targetEntryTitle)
                    .put("beforeText", item.beforeText)
                    .put("afterText", item.afterText)
                    .put("proposedKeys", JSONArray(item.proposedKeys))
                    .put("baseRevision", item.baseRevision)
                    .put("status", item.status.name)
                    .put("dismissalReason", item.dismissalReason)
                    .put("errorDetail", item.errorDetail)
                    .put("createdAt", item.createdAt)
                    .put("updatedAt", item.updatedAt)
            )
        }
        return arr.toString()
    }

    fun deserializeListFromJson(raw: String): List<QueuedProposalItem> = runCatching {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val source = runCatching {
                    ProposalSource.valueOf(o.optString("source", ProposalSource.AUDIT_AI.name))
                }.getOrDefault(ProposalSource.AUDIT_AI)
                val status = runCatching {
                    ProposalQueueStatus.valueOf(o.optString("status", ProposalQueueStatus.PENDING.name))
                }.getOrDefault(ProposalQueueStatus.PENDING)
                val keysArr = o.optJSONArray("proposedKeys")
                val keys = if (keysArr == null) emptyList() else (0 until keysArr.length()).mapNotNull {
                    keysArr.optString(it).takeIf { k -> k.isNotBlank() }
                }
                add(
                    QueuedProposalItem(
                        id = o.optString("id").ifBlank { continue },
                        worldId = o.optString("worldId", ""),
                        source = source,
                        title = o.optString("title", "Proposal"),
                        summary = o.optString("summary", ""),
                        targetEntryUid = if (o.has("targetEntryUid")) o.optInt("targetEntryUid") else null,
                        targetEntryTitle = o.optString("targetEntryTitle", ""),
                        beforeText = o.optString("beforeText", ""),
                        afterText = o.optString("afterText", ""),
                        proposedKeys = keys,
                        baseRevision = o.optLong("baseRevision", 1L),
                        status = status,
                        dismissalReason = o.optString("dismissalReason", ""),
                        errorDetail = o.optString("errorDetail", ""),
                        createdAt = o.optLong("createdAt", 0L),
                        updatedAt = o.optLong("updatedAt", 0L)
                    )
                )
            }
        }
    }.getOrDefault(emptyList())
}
