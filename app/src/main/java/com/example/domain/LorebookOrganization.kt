package com.example.domain

import com.example.model.STEntry
import com.example.model.UniverseProject
import org.json.JSONObject

enum class OrganizationFolder(val label: String) {
    RULES("Systems & Rules"),
    PLACES("Places"),
    CAST("Cast"),
    FACTIONS("Factions"),
    ITEMS("Items & Artifacts"),
    BACKGROUND("History & Culture"),
    SCENES("Scenes & Events"),
    SECRETS("Secrets"),
    STATE("Current State")
}

data class FolderSuggestion(
    val entry: STEntry,
    val folder: OrganizationFolder,
    val quote: String,
    val reason: String
)

data class OrganizationReview(
    val project: UniverseProject,
    val suggestions: List<FolderSuggestion>,
    val reviewed: Int,
    val eligible: Int,
    val incompleteBatches: Int
)

internal object LorebookOrganization {
    fun parse(response: JSONObject, entries: List<STEntry>): List<FolderSuggestion> {
        val rows = response.getJSONArray("suggestions")
        val seen = mutableSetOf<Int>()
        return buildList {
            for (index in 0 until rows.length()) {
                val row = rows.getJSONObject(index)
                val uid = row.getInt("uid")
                val entry = entries.singleOrNull { it.uid == uid } ?: error("Unknown or ambiguous entry")
                require(seen.add(uid))
                val folder = OrganizationFolder.valueOf(row.getString("folder"))
                val quote = row.getString("quote").trim()
                val reason = row.getString("reason").trim()
                require(quote.length in 1..240 && entry.content.contains(quote))
                require(reason.length in 1..400)
                if (!entry.folder.trim().equals(folder.label, ignoreCase = true)) {
                    add(FolderSuggestion(entry, folder, quote, reason))
                }
            }
        }
    }

    fun apply(project: UniverseProject, suggestions: List<FolderSuggestion>): UniverseProject {
        val entries = project.lorebook.entries
        val uniqueEntries = entries.groupBy { it.uid }
        val accepted = suggestions.filter { suggestion ->
            uniqueEntries[suggestion.entry.uid]?.singleOrNull() == suggestion.entry
        }.associateBy { it.entry.uid }
        if (accepted.isEmpty()) return project
        return project.copy(lorebook = project.lorebook.copy(entries = entries.map { entry ->
            accepted[entry.uid]?.let { entry.copy(folder = it.folder.label) } ?: entry
        }))
    }
}
