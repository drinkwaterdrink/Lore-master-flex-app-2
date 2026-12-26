package com.example.domain

import com.example.model.IssueSeverity
import com.example.model.LoreKeywordValidator
import com.example.model.RecursionEdge
import com.example.model.RecursionIssueType
import com.example.model.RecursionLinterAlert
import com.example.model.RecursionNode
import com.example.model.STEntry
import com.example.model.UniverseProject

object RecursionLinterEngine {

    /**
     * Builds a full directed graph of recursive keyword triggers between all Lorebook entries.
     */
    fun buildRecursionGraph(project: UniverseProject): List<RecursionNode> {
        val entries = project.lorebook.entries.filter { !it.disable && !it.isSectionDivider() }
        val nodeMap = mutableMapOf<Int, RecursionNode>()

        // 1. Initialize nodes
        entries.forEach { entry ->
            nodeMap[entry.uid] = RecursionNode(
                uid = entry.uid,
                title = entry.comment.ifBlank { "Entry #${entry.uid}" },
                templateType = entry.classifyType(),
                primaryKeys = entry.key,
                secondaryKeys = entry.keysecondary,
                preventRecursion = entry.preventRecursion,
                excludeRecursion = entry.excludeRecursion,
                outgoingLinks = emptyList()
            )
        }

        // 2. Scan outgoing triggers from source content to candidate target keys
        val updatedNodes = entries.map { source ->
            val outgoing = mutableListOf<RecursionEdge>()
            if (!source.preventRecursion) {
                val cleanContent = stripWiExclude(source.content)

                entries.forEach { target ->
                    if (source.uid != target.uid && !target.excludeRecursion) {
                        val matchedKey = target.key.firstOrNull { k ->
                            k.length >= 3 &&
                                k.lowercase() !in LoreKeywordValidator.BROAD_KEYS &&
                                containsWholePhrase(cleanContent, k)
                        }
                        if (matchedKey != null) {
                            // Check if target also mentions source (mutual / circular link)
                            val targetClean = stripWiExclude(target.content)
                            val isMutual = !target.preventRecursion && source.key.any { sk ->
                                sk.length >= 3 &&
                                    sk.lowercase() !in LoreKeywordValidator.BROAD_KEYS &&
                                    containsWholePhrase(targetClean, sk)
                            }
                            outgoing.add(
                                RecursionEdge(
                                    targetUid = target.uid,
                                    targetTitle = target.comment.ifBlank { "Entry #${target.uid}" },
                                    matchedKeyword = matchedKey,
                                    isCircular = isMutual,
                                    chainDepth = 1
                                )
                            )
                        }
                    }
                }
            }
            nodeMap[source.uid]?.copy(outgoingLinks = outgoing) ?: RecursionNode(
                uid = source.uid,
                title = source.comment,
                templateType = source.classifyType(),
                primaryKeys = source.key,
                secondaryKeys = source.keysecondary,
                preventRecursion = source.preventRecursion,
                excludeRecursion = source.excludeRecursion,
                outgoingLinks = outgoing
            )
        }

        return updatedNodes
    }

    /**
     * Inspects the graph and generates actionable linter alerts:
     * - Circular Recursion Bombs (A ↔ B)
     * - Deep Cascade Chains (3+ steps)
     * - Unprotected child recursion opportunities
     */
    fun auditRecursionAlerts(project: UniverseProject): List<RecursionLinterAlert> {
        val nodes = buildRecursionGraph(project)
        val nodeMap = nodes.associateBy { it.uid }
        val alerts = mutableListOf<RecursionLinterAlert>()
        val seenPairs = mutableSetOf<Pair<Int, Int>>()

        // 1. Detect Circular Loops (A ↔ B)
        nodes.forEach { source ->
            source.outgoingLinks.filter { it.isCircular }.forEach { edge ->
                val pair = if (source.uid < edge.targetUid) source.uid to edge.targetUid else edge.targetUid to source.uid
                if (seenPairs.add(pair)) {
                    alerts.add(
                        RecursionLinterAlert(
                            issueType = RecursionIssueType.CIRCULAR_BOMB,
                            sourceUid = source.uid,
                            sourceTitle = source.title,
                            targetUid = edge.targetUid,
                            targetTitle = edge.targetTitle,
                            triggeringKeyword = edge.matchedKeyword,
                            description = "Circular Recursion Bomb: '${source.title}' and '${edge.targetTitle}' mutually trigger each other's keywords without preventRecursion or <wi-exclude>.",
                            quickFixAction = "PREVENT_RECURSION"
                        )
                    )
                }
            }
        }

        // 2. Detect Deep Cascading Chains (Length >= 3, e.g. A -> B -> C -> D)
        fun findChains(currentUid: Int, path: List<Int>): List<List<Int>> {
            val node = nodeMap[currentUid] ?: return listOf(path)
            if (node.preventRecursion || node.outgoingLinks.isEmpty()) return listOf(path)
            val chains = mutableListOf<List<Int>>()
            for (edge in node.outgoingLinks) {
                if (edge.targetUid in path) continue // Stop cycle
                chains.addAll(findChains(edge.targetUid, path + edge.targetUid))
            }
            return if (chains.isEmpty()) listOf(path) else chains
        }

        nodes.forEach { root ->
            val allPaths = findChains(root.uid, listOf(root.uid))
            val deepPaths = allPaths.filter { it.size >= 4 } // 4 nodes = 3 hops
            deepPaths.forEach { path ->
                val chainTitles = path.mapNotNull { nodeMap[it]?.title }
                val secondUid = path.getOrNull(1) ?: path.last()
                val secondTitle = nodeMap[secondUid]?.title ?: "Entry #$secondUid"
                val firstHopKey = root.outgoingLinks.find { it.targetUid == secondUid }?.matchedKeyword ?: "chain trigger"
                val sourceTitle = nodeMap[path.first()]?.title ?: "Entry #${path.first()}"
                alerts.add(
                    RecursionLinterAlert(
                        issueType = RecursionIssueType.DEEP_CASCADE,
                        sourceUid = path.first(),
                        sourceTitle = sourceTitle,
                        targetUid = secondUid,
                        targetTitle = secondTitle,
                        triggeringKeyword = firstHopKey,
                        description = "Deep Recursion Chain (${path.size - 1} hops): ${chainTitles.joinToString(" → ")}. May cause sudden context explosion during roleplay turns.",
                        quickFixAction = "PREVENT_RECURSION"
                    )
                )
            }
        }

        // 3. Unprotected child keywords in long entries
        nodes.forEach { node ->
            if (!node.preventRecursion && node.outgoingLinks.size >= 3) {
                node.outgoingLinks.take(2).forEach { link ->
                    alerts.add(
                        RecursionLinterAlert(
                            issueType = RecursionIssueType.UNPROTECTED_CHILD,
                            sourceUid = node.uid,
                            sourceTitle = node.title,
                            targetUid = link.targetUid,
                            targetTitle = link.targetTitle,
                            triggeringKeyword = link.matchedKeyword,
                            description = "'${node.title}' triggers '${link.targetTitle}' on '${link.matchedKeyword}'. Wrapping it in <wi-exclude> blocks child recursion while preserving narrative text.",
                            quickFixAction = "WI_EXCLUDE"
                        )
                    )
                }
            }
        }

        return alerts.distinctBy { "${it.sourceUid}_${it.targetUid}_${it.issueType}" }
    }

    /**
     * Builds a human-readable Before vs After diff preview for any RecursionLinterAlert.
     */
    fun buildRecursionAlertDiffPreview(
        project: UniverseProject,
        alert: RecursionLinterAlert
    ): Pair<String, String> {
        val afterProject = when (alert.quickFixAction) {
            "PREVENT_RECURSION" -> applyPreventRecursion(project, alert.targetUid)
            "WI_EXCLUDE" -> applyWiExcludeWrap(project, alert.sourceUid, alert.triggeringKeyword)
            "SELECTIVE_LOGIC" -> applySwitchToSelectiveLogic(project, alert.targetUid, "conspiracy")
            else -> applyPreventRecursion(project, alert.targetUid)
        }
        val affectedUid = if (alert.quickFixAction == "WI_EXCLUDE") alert.sourceUid else alert.targetUid
        val beforeEntry = project.lorebook.entries.find { it.uid == affectedUid }
        val afterEntry = afterProject.lorebook.entries.find { it.uid == affectedUid }
        if (beforeEntry != null && afterEntry != null) {
            return CrossRefAndAuditEngine.formatEntrySnapshotForDiff(beforeEntry) to
                CrossRefAndAuditEngine.formatEntrySnapshotForDiff(afterEntry)
        }
        return "Before: preventRecursion = false" to "After: preventRecursion = true"
    }

    /**
     * One-click Fix 1: Enable preventRecursion = true on the entry.
     */
    fun applyPreventRecursion(project: UniverseProject, uid: Int): UniverseProject {
        val entries = project.lorebook.entries.map { entry ->
            if (entry.uid == uid) entry.copy(preventRecursion = true) else entry
        }
        return project.copy(lorebook = project.lorebook.copy(entries = entries))
    }

    /**
     * One-click Fix 2: Wrap child keywords inside <wi-exclude>keyword</wi-exclude> in the source entry's content.
     */
    fun applyWiExcludeWrap(project: UniverseProject, sourceUid: Int, keyword: String): UniverseProject {
        val entries = project.lorebook.entries.map { entry ->
            if (entry.uid == sourceUid) {
                val updatedContent = wrapWordInWiExclude(entry.content, keyword)
                entry.copy(content = updatedContent)
            } else entry
        }
        return project.copy(lorebook = project.lorebook.copy(entries = entries))
    }

    /**
     * One-click Fix 3: Switch entry to Selective Logic (AND ANY / selectiveLogic: 2) with a qualifying secondary key.
     */
    fun applySwitchToSelectiveLogic(
        project: UniverseProject,
        targetUid: Int,
        secondaryKey: String
    ): UniverseProject {
        val entries = project.lorebook.entries.map { entry ->
            if (entry.uid == targetUid) {
                val updatedSecondary = (entry.keysecondary + secondaryKey).distinct()
                entry.copy(
                    selective = true,
                    selectiveLogic = 2, // AND ANY
                    keysecondary = updatedSecondary
                )
            } else entry
        }
        return project.copy(lorebook = project.lorebook.copy(entries = entries))
    }

    private fun stripWiExclude(content: String): String {
        return content.replace(
            Regex("""<wi-exclude>.*?</wi-exclude>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)),
            " "
        )
    }

    private fun wrapWordInWiExclude(text: String, word: String): String {
        if (word.isBlank() || text.contains("<wi-exclude>$word</wi-exclude>", ignoreCase = true)) return text
        val pattern = Regex("""\b(${Regex.escape(word)})\b""", RegexOption.IGNORE_CASE)
        return pattern.replace(text) { matchResult ->
            "<wi-exclude>${matchResult.value}</wi-exclude>"
        }
    }

    private fun containsWholePhrase(text: String, phrase: String): Boolean {
        if (phrase.isBlank()) return false
        val pattern = Regex("""\b${Regex.escape(phrase.trim())}\b""", RegexOption.IGNORE_CASE)
        return pattern.containsMatchIn(text)
    }

    /**
     * Plain-English educational explanation of WHY a RecursionLinterAlert is flagged and how <wi-exclude> or preventRecursion works.
     */
    fun explainRecursionAlertRationale(alert: RecursionLinterAlert): String {
        return when (alert.quickFixAction) {
            "WI_EXCLUDE" ->
                "Why this is suggested: '${alert.sourceTitle}' mentions the word '${alert.triggeringKeyword}' in passing inside its lore text. Because '${alert.triggeringKeyword}' is a trigger keyword for '${alert.targetTitle}', every time '${alert.sourceTitle}' activates, the recursive scanner sees '${alert.triggeringKeyword}' and automatically pulls in '${alert.targetTitle}' too—wasting your token budget on tangential lore!\n\n" +
                    "What the '<wi-exclude>' Fix does: Wraps the word as '<wi-exclude>${alert.triggeringKeyword}</wi-exclude>'. In SillyTavern & Lumiverse, text inside <wi-exclude>...</wi-exclude> is IGNORED by the keyword recursion scanner (so it won't trigger '${alert.targetTitle}'), while the tags themselves are stripped out before sending the prompt so the AI still reads the normal word '${alert.triggeringKeyword}' in the sentence!"

            "PREVENT_RECURSION" ->
                "Why this is suggested: '${alert.sourceTitle}' and '${alert.targetTitle}' form a recursion chain or mutual loop via '${alert.triggeringKeyword}'. Left unchecked, one triggered entry sets off a domino cascade that floods your per-turn token budget.\n\n" +
                    "What Enable preventRecursion does: Turns on the '🛑 No Recursion' shield ('preventRecursion = true') on '${alert.targetTitle}'. The entry can still be triggered normally, but its own text won't be scanned to trigger further child entries."

            else ->
                "Why this is suggested: '${alert.targetTitle}' is being triggered too easily during recursive cascades.\n\n" +
                    "What Selective Logic does: Requires both the primary keyword AND a qualifying secondary context keyword before '${alert.targetTitle}' is allowed to fire."
        }
    }
}
