package com.example.model

enum class WritingStudioPass(val label: String, val instruction: String) {
    PROOFREAD("Proofread", "Fix spelling, grammar, and punctuation only. Keep voice, pacing, and phrasing intact."),
    CLARITY("Clarity", "Improve sentence clarity and readability while preserving voice, tone, and all canon facts."),
    SHORTEN("Shorten", "Tighten prose to reduce token cost without losing any key facts, clues, or triggers."),
    EXPAND("Expand", "Add grounded sensory texture and precision without inventing unrequested canon."),
    CUSTOM("Custom", "Follow the author's custom instruction carefully while preserving canon and voice.")
}

data class WritingSelectionEdit(
    val worldId: String,
    val baseRevision: Long,
    val entryUid: Int,
    val pass: WritingStudioPass,
    val customInstruction: String = "",
    val rangeStart: Int,
    val rangeEnd: Int,
    val originalText: String,
    val proposedText: String,
    val changeSummary: String,
    val missingMacros: List<String> = emptyList()
) {
    val preservedMacros: Boolean get() = missingMacros.isEmpty()
}

object WritingStudioEngine {
    private val PROTECTED_TOKEN_REGEX = Regex(
        """\{\{[^{}\r\n]+\}\}|</?wi-exclude>""",
        RegexOption.IGNORE_CASE
    )

    fun extractProtectedMacros(text: String): List<String> =
        PROTECTED_TOKEN_REGEX.findAll(text).map { it.value }.distinct().toList()

    fun buildEditProposal(
        worldId: String,
        baseRevision: Long,
        entryUid: Int,
        pass: WritingStudioPass,
        customInstruction: String,
        fullContent: String,
        rangeStart: Int,
        rangeEnd: Int,
        proposedText: String,
        changeSummary: String
    ): WritingSelectionEdit? {
        if (rangeStart < 0 || rangeEnd > fullContent.length || rangeStart >= rangeEnd) return null
        val original = fullContent.substring(rangeStart, rangeEnd)
        val cleanedProposal = proposedText
        if (cleanedProposal.isBlank() || cleanedProposal == original) return null
        val originalMacros = extractProtectedMacros(original)
        val missing = originalMacros.filter { token -> !cleanedProposal.contains(token, ignoreCase = false) }
        return WritingSelectionEdit(
            worldId = worldId,
            baseRevision = baseRevision,
            entryUid = entryUid,
            pass = pass,
            customInstruction = customInstruction.trim(),
            rangeStart = rangeStart,
            rangeEnd = rangeEnd,
            originalText = original,
            proposedText = cleanedProposal,
            changeSummary = changeSummary.trim().ifBlank { "${pass.label} pass" },
            missingMacros = missing
        )
    }

    /**
     * Replaces the exact target range ONLY when the range bounds and original text
     * still match [currentContent] verbatim. Returns null on any conflict or no-op.
     */
    fun applySelectionIfUnchanged(currentContent: String, edit: WritingSelectionEdit): String? {
        if (edit.rangeStart < 0 || edit.rangeEnd > currentContent.length || edit.rangeStart > edit.rangeEnd) {
            return null
        }
        if (currentContent.substring(edit.rangeStart, edit.rangeEnd) != edit.originalText) {
            return null
        }
        if (edit.proposedText == edit.originalText) {
            return null
        }
        return currentContent.replaceRange(edit.rangeStart, edit.rangeEnd, edit.proposedText)
    }
}
