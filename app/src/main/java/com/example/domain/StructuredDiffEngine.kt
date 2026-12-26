package com.example.domain

import com.example.model.CanonIssue
import com.example.model.CrossRefMention
import com.example.model.EntryTemplateType
import com.example.model.RecursionLinterAlert
import com.example.model.STEntry
import com.example.model.SelectiveLogicType
import com.example.model.UniverseProject

enum class DiffLineKind {
    UNCHANGED,
    REMOVED,
    ADDED
}

data class DiffWordSpan(
    val text: String,
    val isHighlighted: Boolean
)

data class ContentDiffLine(
    val kind: DiffLineKind,
    val beforeLineNumber: Int?,
    val afterLineNumber: Int?,
    val text: String,
    val spans: List<DiffWordSpan> = listOf(DiffWordSpan(text, false))
)

data class DiffHunk(
    val lines: List<ContentDiffLine>,
    val skippedLinesBefore: Int = 0
)

data class FieldDiff(
    val fieldName: String,
    val beforeValue: String,
    val afterValue: String,
    val removedItems: List<String> = emptyList(),
    val addedItems: List<String> = emptyList()
)

data class StructuredAuditDiff(
    val subjectLabel: String,
    val fieldChanges: List<FieldDiff> = emptyList(),
    val contentHunks: List<DiffHunk> = emptyList(),
    val fullBeforeContent: String? = null,
    val fullAfterContent: String? = null,
    val removedEntrySummary: String? = null,
    val spawnedEntrySummaries: List<String> = emptyList(),
    val note: String? = null
) {
    val hasSettingsChanges: Boolean get() = fieldChanges.isNotEmpty()
    val hasContentChanges: Boolean get() = contentHunks.any { hunk ->
        hunk.lines.any { it.kind != DiffLineKind.UNCHANGED }
    }
    val hasAnyChanges: Boolean
        get() = hasSettingsChanges || hasContentChanges || removedEntrySummary != null || spawnedEntrySummaries.isNotEmpty()
}

/**
 * Deterministic structured diff engine producing:
 * 1. Exact changed-only field/setting deltas (no unchanged metadata noise), and
 * 2. True LCS (Longest Common Subsequence) line + word-level content diff hunks with collapsed context.
 */
object StructuredDiffEngine {

    private const val MAX_LCS_LINES = 220
    private const val MAX_LCS_TOKENS = 180

    fun diffForCanonIssue(project: UniverseProject, issue: CanonIssue): StructuredAuditDiff {
        if (issue.autoFixAction == "ADVISORY_ONLY" || issue.autoFixAction == "OPEN_IN_CODEX" || issue.autoFixAction.isBlank()) {
            val entry = issue.entryUid?.let { uid -> project.lorebook.entries.find { it.uid == uid } }
            return StructuredAuditDiff(
                subjectLabel = entry?.comment?.ifBlank { "Entry #${entry.uid}" } ?: issue.targetTitle,
                fullBeforeContent = entry?.content,
                fullAfterContent = entry?.content,
                note = "Advisory check — no automatic changes will be made. Open this entry in Codex to edit or split manually."
            )
        }

        val afterProject = CrossRefAndAuditEngine.repairCanonIssue(project, issue)

        // Book-level settings diff
        if (issue.entryUid == null && issue.cardId == null) {
            val bookFields = diffBookSettings(project, afterProject)
            return StructuredAuditDiff(
                subjectLabel = "${project.lorebook.name.ifBlank { project.name }} (Lorebook Settings)",
                fieldChanges = bookFields,
                note = if (bookFields.isEmpty()) "Global lorebook settings already match the recommended values." else null
            )
        }

        // Character card sync diff
        if (issue.cardId != null && issue.entryUid == null) {
            val beforeCard = project.characterCards.find { it.id == issue.cardId }
            val afterCard = afterProject.characterCards.find { it.id == issue.cardId }
            val fields = mutableListOf<FieldDiff>()
            if (beforeCard != null && afterCard != null && beforeCard.linkedLoreEntryUid != afterCard.linkedLoreEntryUid) {
                fields.add(
                    FieldDiff(
                        fieldName = "Linked Lorebook Entry",
                        beforeValue = beforeCard.linkedLoreEntryUid?.let { "#$it" } ?: "None (Unlinked)",
                        afterValue = afterCard.linkedLoreEntryUid?.let { "#$it" } ?: "None"
                    )
                )
            }
            val spawned = afterProject.lorebook.entries
                .filter { e -> project.lorebook.entries.none { it.uid == e.uid } }
                .map { "+ New Entry #${it.uid}: ${it.comment} (Keys: ${it.key.joinToString(", ")})" }
            return StructuredAuditDiff(
                subjectLabel = beforeCard?.name ?: issue.targetTitle,
                fieldChanges = fields,
                spawnedEntrySummaries = spawned
            )
        }

        // Entry-level diff (including merge/delete of secondaryEntryUid)
        val primaryUid = issue.entryUid
        val secondaryUid = issue.secondaryEntryUid
        val beforePrimary = primaryUid?.let { uid -> project.lorebook.entries.find { it.uid == uid } }
        val afterPrimary = primaryUid?.let { uid -> afterProject.lorebook.entries.find { it.uid == uid } }
        val beforeSecondary = secondaryUid?.let { uid -> project.lorebook.entries.find { it.uid == uid } }
        val afterSecondary = secondaryUid?.let { uid -> afterProject.lorebook.entries.find { it.uid == uid } }

        val removedSummary = when {
            beforeSecondary != null && afterSecondary == null ->
                "Entry #${beforeSecondary.uid} \"${beforeSecondary.comment.ifBlank { "Untitled" }}\" (~${beforeSecondary.estimateTokens()}t) will be removed."
            beforePrimary != null && afterPrimary == null ->
                "Entry #${beforePrimary.uid} \"${beforePrimary.comment.ifBlank { "Untitled" }}\" (~${beforePrimary.estimateTokens()}t) will be removed."
            else -> null
        }

        val spawned = afterProject.lorebook.entries
            .filter { e -> project.lorebook.entries.none { it.uid == e.uid } }
            .map { "+ #${it.uid} ${it.comment} (${it.key.joinToString(", ")})" }

        val cardFields = mutableListOf<FieldDiff>()
        if (issue.cardId != null) {
            val beforeCard = project.characterCards.find { it.id == issue.cardId }
            val afterCard = afterProject.characterCards.find { it.id == issue.cardId }
            if (beforeCard != null && afterCard != null && beforeCard.linkedLoreEntryUid != afterCard.linkedLoreEntryUid) {
                cardFields.add(
                    FieldDiff(
                        fieldName = "Card Link (${beforeCard.name})",
                        beforeValue = beforeCard.linkedLoreEntryUid?.let { "#$it" } ?: "Unlinked",
                        afterValue = afterCard.linkedLoreEntryUid?.let { "#$it" } ?: "Unlinked"
                    )
                )
            }
        }

        if (beforePrimary != null && afterPrimary != null) {
            val fieldDiffs = cardFields + diffEntryFields(beforePrimary, afterPrimary)
            val contentHunks = if (beforePrimary.content != afterPrimary.content) {
                computeContentHunks(beforePrimary.content, afterPrimary.content)
            } else {
                emptyList()
            }
            return StructuredAuditDiff(
                subjectLabel = "${beforePrimary.comment.ifBlank { "Entry #${beforePrimary.uid}" }} (#${beforePrimary.uid})",
                fieldChanges = fieldDiffs,
                contentHunks = contentHunks,
                fullBeforeContent = beforePrimary.content,
                fullAfterContent = afterPrimary.content,
                removedEntrySummary = removedSummary,
                spawnedEntrySummaries = spawned
            )
        }

        return StructuredAuditDiff(
            subjectLabel = issue.targetTitle,
            fieldChanges = cardFields,
            removedEntrySummary = removedSummary,
            spawnedEntrySummaries = spawned
        )
    }

    fun diffForRecursionAlert(project: UniverseProject, alert: RecursionLinterAlert): StructuredAuditDiff {
        val afterProject = when (alert.quickFixAction) {
            "PREVENT_RECURSION" -> RecursionLinterEngine.applyPreventRecursion(project, alert.targetUid)
            "EXCLUDE_RECURSION" -> RecursionLinterEngine.applyExcludeRecursion(project, alert.targetUid)
            "WI_EXCLUDE" -> RecursionLinterEngine.applyWiExcludeWrap(project, alert.sourceUid, alert.triggeringKeyword)
            else -> RecursionLinterEngine.applyPreventRecursion(project, alert.targetUid)
        }
        val affectedUid = if (alert.quickFixAction == "WI_EXCLUDE") alert.sourceUid else alert.targetUid
        val beforeEntry = project.lorebook.entries.find { it.uid == affectedUid }
        val afterEntry = afterProject.lorebook.entries.find { it.uid == affectedUid }
        if (beforeEntry != null && afterEntry != null) {
            val fields = diffEntryFields(beforeEntry, afterEntry)
            val hunks = if (beforeEntry.content != afterEntry.content) {
                computeContentHunks(beforeEntry.content, afterEntry.content)
            } else emptyList()
            return StructuredAuditDiff(
                subjectLabel = "${beforeEntry.comment.ifBlank { "Entry #${beforeEntry.uid}" }} (#${beforeEntry.uid})",
                fieldChanges = fields,
                contentHunks = hunks,
                fullBeforeContent = beforeEntry.content,
                fullAfterContent = afterEntry.content
            )
        }
        return StructuredAuditDiff(
            subjectLabel = alert.targetTitle,
            fieldChanges = listOf(FieldDiff("Prevent Recursion", "Off", "On"))
        )
    }

    fun diffForCrossRefMention(project: UniverseProject, mention: CrossRefMention): StructuredAuditDiff {
        val afterProject = CrossRefAndAuditEngine.applyCrossRefMention(project, mention)
        if (mention.targetType == "UNCREATED_ENTITY") {
            val spawned = afterProject.lorebook.entries
                .filter { e -> project.lorebook.entries.none { it.uid == e.uid } }
            val newEntry = spawned.firstOrNull()
            return StructuredAuditDiff(
                subjectLabel = "New Entry: ${mention.matchedPhrase}",
                fieldChanges = if (newEntry != null) {
                    listOf(
                        FieldDiff("Title", "(new entry)", newEntry.comment),
                        FieldDiff("Primary Keys", "(none)", newEntry.key.joinToString(", "), addedItems = newEntry.key),
                        FieldDiff("Prevent Recursion", "—", if (newEntry.preventRecursion) "On" else "Off")
                    )
                } else emptyList(),
                contentHunks = if (newEntry != null) computeContentHunks("", newEntry.content) else emptyList(),
                fullBeforeContent = "",
                fullAfterContent = newEntry?.content.orEmpty(),
                spawnedEntrySummaries = spawned.map { "+ #${it.uid} ${it.comment}" }
            )
        }

        if (mention.sourceType == "LORE_ENTRY") {
            val uid = mention.sourceUidOrId.toIntOrNull()
            val before = project.lorebook.entries.find { it.uid == uid }
            val after = afterProject.lorebook.entries.find { it.uid == uid }
            if (before != null && after != null) {
                return StructuredAuditDiff(
                    subjectLabel = "${before.comment.ifBlank { "Entry #${before.uid}" }} (#${before.uid})",
                    fieldChanges = diffEntryFields(before, after)
                )
            }
        } else if (mention.sourceType == "CHARACTER_CARD") {
            val targetUid = mention.targetUidOrId.toIntOrNull()
            val beforeEntry = project.lorebook.entries.find { it.uid == targetUid }
            val afterEntry = afterProject.lorebook.entries.find { it.uid == targetUid }
            val beforeCard = project.characterCards.find { it.id == mention.sourceUidOrId }
            val afterCard = afterProject.characterCards.find { it.id == mention.sourceUidOrId }
            val fields = mutableListOf<FieldDiff>()
            if (beforeCard != null && afterCard != null && beforeCard.tags != afterCard.tags) {
                val addedTags = afterCard.tags.filterNot { it in beforeCard.tags }
                fields.add(
                    FieldDiff(
                        fieldName = "Card Tags (${beforeCard.name})",
                        beforeValue = beforeCard.tags.joinToString(", ").ifBlank { "(none)" },
                        afterValue = afterCard.tags.joinToString(", ").ifBlank { "(none)" },
                        addedItems = addedTags
                    )
                )
            }
            if (beforeEntry != null && afterEntry != null) {
                fields.addAll(diffEntryFields(beforeEntry, afterEntry))
            }
            return StructuredAuditDiff(
                subjectLabel = "${mention.sourceTitle} ↔ ${mention.targetTitle}",
                fieldChanges = fields
            )
        }

        return StructuredAuditDiff(subjectLabel = mention.targetTitle)
    }

    fun diffBookSettings(before: UniverseProject, after: UniverseProject): List<FieldDiff> {
        val diffs = mutableListOf<FieldDiff>()
        val bs = before.lorebook.settings
        val as_ = after.lorebook.settings
        if (bs.scanDepth != as_.scanDepth || before.lorebook.scanDepth != after.lorebook.scanDepth) {
            diffs.add(FieldDiff("Global Scan Depth", "${bs.scanDepth} messages", "${as_.scanDepth} messages"))
        }
        if (bs.tokenBudget != as_.tokenBudget || before.lorebook.tokenBudget != after.lorebook.tokenBudget) {
            diffs.add(FieldDiff("Token Budget", "${before.lorebook.tokenBudget}t", "${after.lorebook.tokenBudget}t"))
        }
        if (bs.matchWholeWords != as_.matchWholeWords) {
            diffs.add(FieldDiff("Match Whole Words", boolLabel(bs.matchWholeWords), boolLabel(as_.matchWholeWords)))
        }
        if (bs.caseInsensitiveKeys != as_.caseInsensitiveKeys) {
            diffs.add(FieldDiff("Case-Insensitive Keys", boolLabel(bs.caseInsensitiveKeys), boolLabel(as_.caseInsensitiveKeys)))
        }
        if (bs.recursiveScanning != as_.recursiveScanning || before.lorebook.recursiveScanning != after.lorebook.recursiveScanning) {
            diffs.add(FieldDiff("Recursive Scanning", boolLabel(bs.recursiveScanning), boolLabel(as_.recursiveScanning)))
        }
        return diffs
    }

    fun diffEntryFields(before: STEntry, after: STEntry): List<FieldDiff> {
        val diffs = mutableListOf<FieldDiff>()

        if (before.comment != after.comment) {
            diffs.add(FieldDiff("Title", before.comment.ifBlank { "(blank)" }, after.comment.ifBlank { "(blank)" }))
        }
        if (before.key != after.key) {
            val beforeLower = before.key.map { it.lowercase() }.toSet()
            val afterLower = after.key.map { it.lowercase() }.toSet()
            val removed = before.key.filter { it.lowercase() !in afterLower }
            val added = after.key.filter { it.lowercase() !in beforeLower }
            diffs.add(
                FieldDiff(
                    fieldName = "Primary Keys",
                    beforeValue = before.key.joinToString(", ").ifBlank { "(none)" },
                    afterValue = after.key.joinToString(", ").ifBlank { "(none)" },
                    removedItems = removed,
                    addedItems = added
                )
            )
        }
        if (before.keysecondary != after.keysecondary) {
            val beforeLower = before.keysecondary.map { it.lowercase() }.toSet()
            val afterLower = after.keysecondary.map { it.lowercase() }.toSet()
            val removed = before.keysecondary.filter { it.lowercase() !in afterLower }
            val added = after.keysecondary.filter { it.lowercase() !in beforeLower }
            diffs.add(
                FieldDiff(
                    fieldName = "Secondary Keys",
                    beforeValue = before.keysecondary.joinToString(", ").ifBlank { "(none)" },
                    afterValue = after.keysecondary.joinToString(", ").ifBlank { "(none)" },
                    removedItems = removed,
                    addedItems = added
                )
            )
        }
        if (before.group != after.group) {
            diffs.add(FieldDiff("Inclusion Group", before.group.ifBlank { "(none)" }, after.group.ifBlank { "(cleared)" }))
        }
        if (before.folder != after.folder) {
            diffs.add(FieldDiff("Lumiverse Folder", before.folder.ifBlank { "(none)" }, after.folder.ifBlank { "(none)" }))
        }
        if (before.groupWeight != after.groupWeight) {
            diffs.add(FieldDiff("Group Weight", "${before.groupWeight}", "${after.groupWeight}"))
        }
        if (before.groupOverride != after.groupOverride) {
            diffs.add(FieldDiff("Group Override", boolLabel(before.groupOverride), boolLabel(after.groupOverride)))
        }
        if (before.constant != after.constant) {
            diffs.add(FieldDiff("Constant (Always On)", boolLabel(before.constant), boolLabel(after.constant)))
        }
        if (before.selective != after.selective) {
            diffs.add(FieldDiff("Selective Logic", boolLabel(before.selective), boolLabel(after.selective)))
        }
        if (before.selectiveLogic != after.selectiveLogic) {
            diffs.add(
                FieldDiff(
                    "Selective Operator",
                    SelectiveLogicType.fromCode(before.selectiveLogic).label.substringBefore(" ("),
                    SelectiveLogicType.fromCode(after.selectiveLogic).label.substringBefore(" (")
                )
            )
        }
        if (before.useRegex != after.useRegex) {
            diffs.add(FieldDiff("Use Regex Keys", boolLabel(before.useRegex), boolLabel(after.useRegex)))
        }
        if (before.matchWholeWords != after.matchWholeWords) {
            diffs.add(
                FieldDiff(
                    "Match Whole Words",
                    before.matchWholeWords?.let(::boolLabel) ?: "Inherit Global",
                    after.matchWholeWords?.let(::boolLabel) ?: "Inherit Global"
                )
            )
        }
        if (before.caseSensitive != after.caseSensitive) {
            diffs.add(FieldDiff("Case Sensitive", boolLabel(before.caseSensitive), boolLabel(after.caseSensitive)))
        }
        if (before.probability != after.probability || before.useProbability != after.useProbability) {
            diffs.add(
                FieldDiff(
                    "Probability",
                    if (before.useProbability) "${before.probability}%" else "Off",
                    if (after.useProbability) "${after.probability}%" else "Off"
                )
            )
        }
        if (before.preventRecursion != after.preventRecursion) {
            diffs.add(FieldDiff("Prevent Recursion", boolLabel(before.preventRecursion), boolLabel(after.preventRecursion)))
        }
        if (before.excludeRecursion != after.excludeRecursion) {
            diffs.add(FieldDiff("Non-Recursable (Exclude)", boolLabel(before.excludeRecursion), boolLabel(after.excludeRecursion)))
        }
        if (before.delayUntilRecursion != after.delayUntilRecursion) {
            diffs.add(FieldDiff("Delay Until Recursion", boolLabel(before.delayUntilRecursion), boolLabel(after.delayUntilRecursion)))
        }
        if (before.position != after.position) {
            val labels = EntryTemplateType.fromPositionLabels()
            diffs.add(
                FieldDiff(
                    "Insertion Position",
                    labels[before.position]?.substringBefore(" (") ?: "Pos ${before.position}",
                    labels[after.position]?.substringBefore(" (") ?: "Pos ${after.position}"
                )
            )
        }
        if (before.depth != after.depth) {
            diffs.add(FieldDiff("@Depth", "@D${before.depth}", "@D${after.depth}"))
        }
        if (before.order != after.order) {
            diffs.add(FieldDiff("Insertion Order", "${before.order}", "${after.order}"))
        }
        if (before.sticky != after.sticky) {
            diffs.add(FieldDiff("Sticky Turns", "${before.sticky}", "${after.sticky}"))
        }
        if (before.cooldown != after.cooldown) {
            diffs.add(FieldDiff("Cooldown Turns", "${before.cooldown}", "${after.cooldown}"))
        }
        if (before.delay != after.delay) {
            diffs.add(FieldDiff("Delay Turns", "${before.delay}", "${after.delay}"))
        }
        if (before.scanDepth != after.scanDepth) {
            diffs.add(
                FieldDiff(
                    "Entry Scan Depth",
                    before.scanDepth?.toString() ?: "Inherit Global",
                    after.scanDepth?.toString() ?: "Inherit Global"
                )
            )
        }
        if (before.excludeGreeting != after.excludeGreeting) {
            diffs.add(FieldDiff("Exclude Greeting", boolLabel(before.excludeGreeting), boolLabel(after.excludeGreeting)))
        }
        return diffs
    }

    /**
     * Computes clean LCS line-level diff hunks with inline word-level highlight spans and ±2 lines of context.
     */
    fun computeContentHunks(
        beforeText: String,
        afterText: String,
        contextRadius: Int = 2
    ): List<DiffHunk> {
        if (beforeText == afterText) return emptyList()
        val beforeLines = if (beforeText.isEmpty()) emptyList() else beforeText.lines()
        val afterLines = if (afterText.isEmpty()) emptyList() else afterText.lines()

        val rawLines = computeLineDiff(beforeLines, afterLines)
        if (rawLines.none { it.kind != DiffLineKind.UNCHANGED }) return emptyList()

        // Pair consecutive REMOVED + ADDED blocks to add word-level inline highlights
        val enhanced = enrichWithWordSpans(rawLines)

        // Collapse unchanged lines outside +/- contextRadius of any changed line
        val keepFlags = BooleanArray(enhanced.size)
        for (i in enhanced.indices) {
            if (enhanced[i].kind != DiffLineKind.UNCHANGED) {
                val start = maxOf(0, i - contextRadius)
                val end = minOf(enhanced.lastIndex, i + contextRadius)
                for (k in start..end) keepFlags[k] = true
            }
        }

        val hunks = mutableListOf<DiffHunk>()
        var idx = 0
        while (idx < enhanced.size) {
            var skipped = 0
            while (idx < enhanced.size && !keepFlags[idx]) {
                skipped++
                idx++
            }
            if (idx >= enhanced.size) break
            val hunkLines = mutableListOf<ContentDiffLine>()
            while (idx < enhanced.size && keepFlags[idx]) {
                hunkLines.add(enhanced[idx])
                idx++
            }
            hunks.add(DiffHunk(lines = hunkLines, skippedLinesBefore = skipped))
        }
        return hunks
    }

    private fun computeLineDiff(a: List<String>, b: List<String>): List<ContentDiffLine> {
        val n = a.size
        val m = b.size
        if (n == 0) {
            return b.mapIndexed { idx, line ->
                ContentDiffLine(DiffLineKind.ADDED, null, idx + 1, line, listOf(DiffWordSpan(line, true)))
            }
        }
        if (m == 0) {
            return a.mapIndexed { idx, line ->
                ContentDiffLine(DiffLineKind.REMOVED, idx + 1, null, line, listOf(DiffWordSpan(line, true)))
            }
        }

        // Trim common prefix & suffix first so LCS DP stays tiny even on huge entries
        var prefix = 0
        while (prefix < n && prefix < m && a[prefix] == b[prefix]) {
            prefix++
        }
        var suffix = 0
        while (suffix < (n - prefix) && suffix < (m - prefix) && a[n - 1 - suffix] == b[m - 1 - suffix]) {
            suffix++
        }

        val midA = a.subList(prefix, n - suffix)
        val midB = b.subList(prefix, m - suffix)

        val result = ArrayList<ContentDiffLine>(n + m)
        for (i in 0 until prefix) {
            result.add(ContentDiffLine(DiffLineKind.UNCHANGED, i + 1, i + 1, a[i]))
        }

        if (midA.size <= MAX_LCS_LINES && midB.size <= MAX_LCS_LINES) {
            val ma = midA.size
            val mb = midB.size
            val dp = Array(ma + 1) { IntArray(mb + 1) }
            for (i in ma - 1 downTo 0) {
                for (j in mb - 1 downTo 0) {
                    dp[i][j] = if (midA[i] == midB[j]) {
                        dp[i + 1][j + 1] + 1
                    } else {
                        maxOf(dp[i + 1][j], dp[i][j + 1])
                    }
                }
            }
            var i = 0
            var j = 0
            while (i < ma && j < mb) {
                when {
                    midA[i] == midB[j] -> {
                        result.add(ContentDiffLine(DiffLineKind.UNCHANGED, prefix + i + 1, prefix + j + 1, midA[i]))
                        i++
                        j++
                    }
                    dp[i + 1][j] >= dp[i][j + 1] -> {
                        result.add(ContentDiffLine(DiffLineKind.REMOVED, prefix + i + 1, null, midA[i]))
                        i++
                    }
                    else -> {
                        result.add(ContentDiffLine(DiffLineKind.ADDED, null, prefix + j + 1, midB[j]))
                        j++
                    }
                }
            }
            while (i < ma) {
                result.add(ContentDiffLine(DiffLineKind.REMOVED, prefix + i + 1, null, midA[i]))
                i++
            }
            while (j < mb) {
                result.add(ContentDiffLine(DiffLineKind.ADDED, null, prefix + j + 1, midB[j]))
                j++
            }
        } else {
            // Fallback for giant >220-line modified spans to stay strictly O(N)
            midA.forEachIndexed { i, line ->
                result.add(ContentDiffLine(DiffLineKind.REMOVED, prefix + i + 1, null, line))
            }
            midB.forEachIndexed { j, line ->
                result.add(ContentDiffLine(DiffLineKind.ADDED, null, prefix + j + 1, line))
            }
        }

        for (k in 0 until suffix) {
            val ai = n - suffix + k
            val bi = m - suffix + k
            result.add(ContentDiffLine(DiffLineKind.UNCHANGED, ai + 1, bi + 1, a[ai]))
        }
        return result
    }

    private fun enrichWithWordSpans(lines: List<ContentDiffLine>): List<ContentDiffLine> {
        val output = ArrayList<ContentDiffLine>(lines.size)
        var i = 0
        while (i < lines.size) {
            if (lines[i].kind != DiffLineKind.REMOVED) {
                output.add(
                    if (lines[i].kind == DiffLineKind.ADDED) {
                        lines[i].copy(spans = listOf(DiffWordSpan(lines[i].text, true)))
                    } else lines[i]
                )
                i++
                continue
            }
            val removedStart = i
            while (i < lines.size && lines[i].kind == DiffLineKind.REMOVED) i++
            val addedStart = i
            while (i < lines.size && lines[i].kind == DiffLineKind.ADDED) i++

            val removedBlock = lines.subList(removedStart, addedStart)
            val addedBlock = lines.subList(addedStart, i)
            val pairedCount = minOf(removedBlock.size, addedBlock.size)

            val updatedRemoved = ArrayList<ContentDiffLine>(removedBlock.size)
            val updatedAdded = ArrayList<ContentDiffLine>(addedBlock.size)

            for (p in 0 until pairedCount) {
                val (remSpans, addSpans) = computeWordLevelSpans(removedBlock[p].text, addedBlock[p].text)
                updatedRemoved.add(removedBlock[p].copy(spans = remSpans))
                updatedAdded.add(addedBlock[p].copy(spans = addSpans))
            }
            for (p in pairedCount until removedBlock.size) {
                updatedRemoved.add(removedBlock[p].copy(spans = listOf(DiffWordSpan(removedBlock[p].text, true))))
            }
            for (p in pairedCount until addedBlock.size) {
                updatedAdded.add(addedBlock[p].copy(spans = listOf(DiffWordSpan(addedBlock[p].text, true))))
            }

            output.addAll(updatedRemoved)
            output.addAll(updatedAdded)
        }
        return output
    }

    private val TOKEN_SPLIT_REGEX = Regex("""(\s+|[A-Za-z0-9_'<>/-]+|[^\sA-Za-z0-9_'<>/-])""")

    internal fun computeWordLevelSpans(beforeLine: String, afterLine: String): Pair<List<DiffWordSpan>, List<DiffWordSpan>> {
        val aTokens = TOKEN_SPLIT_REGEX.findAll(beforeLine).map { it.value }.toList()
        val bTokens = TOKEN_SPLIT_REGEX.findAll(afterLine).map { it.value }.toList()
        if (aTokens.isEmpty() || bTokens.isEmpty() || aTokens.size > MAX_LCS_TOKENS || bTokens.size > MAX_LCS_TOKENS) {
            return listOf(DiffWordSpan(beforeLine, true)) to listOf(DiffWordSpan(afterLine, true))
        }

        val n = aTokens.size
        val m = bTokens.size
        val dp = Array(n + 1) { IntArray(m + 1) }
        for (i in n - 1 downTo 0) {
            for (j in m - 1 downTo 0) {
                dp[i][j] = if (aTokens[i] == bTokens[j]) {
                    dp[i + 1][j + 1] + 1
                } else {
                    maxOf(dp[i + 1][j], dp[i][j + 1])
                }
            }
        }

        val remRaw = mutableListOf<DiffWordSpan>()
        val addRaw = mutableListOf<DiffWordSpan>()
        var i = 0
        var j = 0
        while (i < n && j < m) {
            when {
                aTokens[i] == bTokens[j] -> {
                    remRaw.add(DiffWordSpan(aTokens[i], false))
                    addRaw.add(DiffWordSpan(bTokens[j], false))
                    i++
                    j++
                }
                dp[i + 1][j] >= dp[i][j + 1] -> {
                    remRaw.add(DiffWordSpan(aTokens[i], true))
                    i++
                }
                else -> {
                    addRaw.add(DiffWordSpan(bTokens[j], true))
                    j++
                }
            }
        }
        while (i < n) {
            remRaw.add(DiffWordSpan(aTokens[i], true))
            i++
        }
        while (j < m) {
            addRaw.add(DiffWordSpan(bTokens[j], true))
            j++
        }
        return coalesceSpans(remRaw) to coalesceSpans(addRaw)
    }

    private fun coalesceSpans(spans: List<DiffWordSpan>): List<DiffWordSpan> {
        if (spans.isEmpty()) return emptyList()
        val merged = mutableListOf<DiffWordSpan>()
        var currentText = StringBuilder(spans[0].text)
        var currentHighlight = spans[0].isHighlighted
        for (i in 1 until spans.size) {
            val s = spans[i]
            if (s.isHighlighted == currentHighlight) {
                currentText.append(s.text)
            } else {
                merged.add(DiffWordSpan(currentText.toString(), currentHighlight))
                currentText = StringBuilder(s.text)
                currentHighlight = s.isHighlighted
            }
        }
        merged.add(DiffWordSpan(currentText.toString(), currentHighlight))
        return merged
    }

    private fun boolLabel(v: Boolean): String = if (v) "On" else "Off"
}
