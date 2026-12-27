package com.example.model

enum class ArchitectContextScope(val label: String) {
    WORLD_INDEX("World index"),
    CURRENT_ENTRY("Current entry"),
    CURRENT_CARD("Current card"),
    SELECTED_ENTRIES("Selected")
}

data class ArchitectContextPreview(
    val scope: ArchitectContextScope,
    val providerLabel: String,
    val modelId: String,
    val hostLabel: String,
    val includedItems: List<String>,
    val omittedNote: String,
    val estimatedTokens: Int,
    val isMockMode: Boolean,
    val payloadSummary: String
)

object ArchitectContextBuilder {
    private fun sanitizeHost(rawUrl: String, fallback: String): String {
        val candidate = rawUrl.trim().ifBlank { fallback.trim() }
        if (candidate.isBlank()) return "Built-in / Local"
        return candidate
            .substringBefore('?')
            .substringBefore('#')
            .let { url ->
                val schemeEnd = url.indexOf("://")
                if (schemeEnd >= 0) {
                    val rest = url.substring(schemeEnd + 3)
                    val atIdx = rest.indexOf('@')
                    if (atIdx >= 0 && atIdx < rest.indexOf('/').takeIf { it >= 0 } ?: rest.length) {
                        url.substring(0, schemeEnd + 3) + rest.substring(atIdx + 1)
                    } else url
                } else url
            }
    }

    fun buildPreview(
        project: UniverseProject,
        scope: ArchitectContextScope,
        activeEntry: STEntry?,
        activeCard: CharacterCardV2?,
        selectedEntryUids: Set<Int>,
        profile: ConnectionProfile,
        useMockAiMode: Boolean
    ): ArchitectContextPreview {
        val hostLabel = sanitizeHost(profile.baseUrl, profile.providerType.defaultBaseUrl)
        val modelId = profile.modelId.ifBlank { profile.providerType.defaultModel }
        val totalEntries = project.lorebook.entries.size
        val totalCards = project.characterCards.size

        val includedItems: List<String>
        val omittedNote: String
        val estimatedTokens: Int
        val payloadSummary: String

        when (scope) {
            ArchitectContextScope.WORLD_INDEX -> {
                includedItems = listOf(
                    "World: ${project.name} (${project.genre})",
                    "Lorebook index: $totalEntries entries",
                    "Character cards: $totalCards cards"
                )
                omittedNote = "Only world metadata and index counts are summarized; full entry bodies are omitted unless scoped."
                estimatedTokens = (project.description.length + totalEntries * 24 + totalCards * 30) / 4
                payloadSummary = "World '${project.name}' index ($totalEntries entries, $totalCards cards)"
            }
            ArchitectContextScope.CURRENT_ENTRY -> {
                if (activeEntry != null) {
                    val title = activeEntry.comment.ifBlank { "Entry #${activeEntry.uid}" }
                    val tokens = activeEntry.estimateTokens()
                    includedItems = listOf(
                        "#${activeEntry.uid} · $title (~${tokens}t)",
                        "Primary keys: ${activeEntry.key.joinToString(", ").ifBlank { "(none)" }}"
                    )
                    omittedNote = "${(totalEntries - 1).coerceAtLeast(0)} other lorebook entry(s) excluded from full-body scope."
                    estimatedTokens = tokens
                    payloadSummary = "Focused on entry #$title (~${tokens}t)"
                } else {
                    includedItems = listOf("No active entry selected in Codex.")
                    omittedNote = "Select an entry in Codex or switch to World index."
                    estimatedTokens = 0
                    payloadSummary = "No active entry selected"
                }
            }
            ArchitectContextScope.CURRENT_CARD -> {
                if (activeCard != null) {
                    val tokens = activeCard.estimateCardTokens()
                    includedItems = listOf(
                        "Card: ${activeCard.name} (${activeCard.roleTitle.ifBlank { "Character" }})",
                        "Estimated card budget: ~${tokens}t"
                    )
                    omittedNote = "${(totalCards - 1).coerceAtLeast(0)} other card(s) excluded from full-body scope."
                    estimatedTokens = tokens
                    payloadSummary = "Focused on card '${activeCard.name}' (~${tokens}t)"
                } else {
                    includedItems = listOf("No active character card selected.")
                    omittedNote = "Select a character card in Codex or switch to World index."
                    estimatedTokens = 0
                    payloadSummary = "No active card selected"
                }
            }
            ArchitectContextScope.SELECTED_ENTRIES -> {
                val chosen = project.lorebook.entries.filter { it.uid in selectedEntryUids }
                if (chosen.isNotEmpty()) {
                    val tokens = chosen.sumOf { it.estimateTokens() }
                    includedItems = chosen.take(10).map { entry ->
                        "#${entry.uid} · ${entry.comment.ifBlank { "Entry #${entry.uid}" }} (~${entry.estimateTokens()}t)"
                    } + if (chosen.size > 10) listOf("…and ${chosen.size - 10} more selected entry(s)") else emptyList()
                    omittedNote = "${(totalEntries - chosen.size).coerceAtLeast(0)} unselected entry(s) omitted."
                    estimatedTokens = tokens
                    payloadSummary = "${chosen.size} selected entry(s) (~${tokens}t)"
                } else {
                    includedItems = listOf("No multi-selected entries in Codex.")
                    omittedNote = "Multi-select entries in Codex to pin them as sources."
                    estimatedTokens = 0
                    payloadSummary = "No multi-selected entries"
                }
            }
        }

        return ArchitectContextPreview(
            scope = scope,
            providerLabel = if (useMockAiMode) "Mock AI (Local)" else profile.providerType.label,
            modelId = modelId,
            hostLabel = if (useMockAiMode) "On-device (no outbound call)" else hostLabel,
            includedItems = includedItems,
            omittedNote = omittedNote,
            estimatedTokens = estimatedTokens,
            isMockMode = useMockAiMode,
            payloadSummary = payloadSummary
        )
    }

    /**
     * Original Flex scene/character reasoning prompt inspired by dramaturgical analysis:
     * quotes evidence, separates canon from inference, and offers competing interpretations.
     */
    fun buildAskWhyPrompt(
        question: String,
        activeCard: CharacterCardV2?,
        activeEntry: STEntry?
    ): String {
        val focusLabel = buildString {
            if (activeCard != null) append("character '${activeCard.name}'")
            if (activeCard != null && activeEntry != null) append(" and ")
            if (activeEntry != null) append("entry '#${activeEntry.uid} ${activeEntry.comment}'")
        }.ifBlank { "this world" }
        val coreQuestion = question.trim().ifBlank {
            "Why would ${activeCard?.name ?: "this character"} act this way in the current scene?"
        }
        return buildString {
            appendLine("[Ask Why · Advisory Analysis on $focusLabel]")
            appendLine("Question: $coreQuestion")
            appendLine()
            appendLine("Please respond as an analytical story consultant without proposing edits:")
            appendLine("1. Quote verbatim supporting passages from the card or lorebook entries.")
            appendLine("2. Separate established canon clearly from inference.")
            appendLine("3. Offer two competing plausible interpretations where ambiguity exists.")
            appendLine("4. Identify what scene detail or follow-up question could settle it.")
        }.trim()
    }
}
