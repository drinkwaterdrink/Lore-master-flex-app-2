package com.example.model

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class SmartCollectionKind(val label: String) {
    MISSING_TRIGGERS("Missing triggers"),
    OVERSIZED("Oversized (>500t)"),
    THIN_STUBS("Short stubs"),
    HAS_AUDIT_ISSUES("Flagged in Audit"),
    UNFOLDERED("No folder");

    fun matches(entry: STEntry, flaggedUids: Set<Int> = emptySet()): Boolean {
        if (entry.disable || entry.isSectionDivider()) return false
        return when (this) {
            MISSING_TRIGGERS -> !entry.constant && entry.key.none { it.isNotBlank() }
            OVERSIZED -> entry.estimateTokens() > 500
            THIN_STUBS -> entry.content.trim().length < 40
            HAS_AUDIT_ISSUES -> entry.uid in flaggedUids
            UNFOLDERED -> entry.folder.isBlank()
        }
    }

    fun countIn(entries: List<STEntry>, flaggedUids: Set<Int> = emptySet()): Int =
        entries.count { matches(it, flaggedUids) }
}

data class SavedCodexSearch(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val query: String = "",
    val statusFilter: LorebookStatusFilter = LorebookStatusFilter.ALL,
    val sortOption: LorebookSortOption = LorebookSortOption.CATEGORY_AND_PRIORITY,
    val smartCollection: SmartCollectionKind? = null
) {
    companion object {
        fun serializeListToJson(list: List<SavedCodexSearch>): String {
            val arr = JSONArray()
            list.forEach { item ->
                val obj = JSONObject()
                    .put("id", item.id)
                    .put("name", item.name)
                    .put("query", item.query)
                    .put("statusFilter", item.statusFilter.name)
                    .put("sortOption", item.sortOption.name)
                if (item.smartCollection != null) {
                    obj.put("smartCollection", item.smartCollection.name)
                }
                arr.put(obj)
            }
            return arr.toString()
        }

        fun deserializeListFromJson(raw: String): List<SavedCodexSearch> = runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { idx ->
                val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
                val name = obj.optString("name").trim()
                if (name.isEmpty()) return@mapNotNull null
                val status = obj.optString("statusFilter")
                    .takeIf { it.isNotBlank() }
                    ?.let { s -> runCatching { LorebookStatusFilter.valueOf(s) }.getOrNull() }
                    ?: LorebookStatusFilter.ALL
                val sort = obj.optString("sortOption")
                    .takeIf { it.isNotBlank() }
                    ?.let { s -> runCatching { LorebookSortOption.valueOf(s) }.getOrNull() }
                    ?: LorebookSortOption.CATEGORY_AND_PRIORITY
                val smart = obj.optString("smartCollection")
                    .takeIf { it.isNotBlank() }
                    ?.let { s -> runCatching { SmartCollectionKind.valueOf(s) }.getOrNull() }
                SavedCodexSearch(
                    id = obj.optString("id").takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString(),
                    name = name,
                    query = obj.optString("query"),
                    statusFilter = status,
                    sortOption = sort,
                    smartCollection = smart
                )
            }
        }.getOrDefault(emptyList())
    }
}
