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

    private val WI_EXCLUDE_REGEX = Regex(
        """<wi-exclude>.*?</wi-exclude>""",
        setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
    )

    /**
     * Builds a full directed graph of recursive keyword triggers between all Lorebook entries.
     * Precomputes lowercased text and normalized trigger keys in O(N) and uses zero-allocation
     * word-boundary scanning so 200+ entry lorebooks complete in milliseconds.
     */
    fun buildRecursionGraph(project: UniverseProject): List<RecursionNode> {
        val entries = project.lorebook.entries.filter { !it.disable && !it.isSectionDivider() }
        if (entries.isEmpty()) return emptyList()

        // 1. Precompute normalized scannable text and valid trigger keys once per entry (O(N))
        val cleanLowerByUid = HashMap<Int, String>(entries.size * 2)
        val validKeysByUid = HashMap<Int, List<Pair<String, String>>>(entries.size * 2) // original to lower
        val titleByUid = HashMap<Int, String>(entries.size * 2)

        entries.forEach { entry ->
            cleanLowerByUid[entry.uid] = stripWiExclude(entry.content).lowercase()
            validKeysByUid[entry.uid] = entry.key
                .map { it.trim() }
                .filter { it.length >= 3 && it.lowercase() !in LoreKeywordValidator.BROAD_KEYS }
                .distinctBy { it.lowercase() }
                .map { it to it.lowercase() }
            titleByUid[entry.uid] = entry.comment.ifBlank { "Entry #${entry.uid}" }
        }

        // 2. Single-pass directed edge scan (no redundant reverse scan or Regex.compile!)
        val rawEdgesBySource = HashMap<Int, List<Pair<Int, String>>>(entries.size * 2)
        val targetUidSetsBySource = HashMap<Int, HashSet<Int>>(entries.size * 2)

        entries.forEach { source ->
            if (source.preventRecursion) {
                rawEdgesBySource[source.uid] = emptyList()
                targetUidSetsBySource[source.uid] = HashSet()
            } else {
                val cleanLower = cleanLowerByUid[source.uid].orEmpty()
                if (cleanLower.isEmpty()) {
                    rawEdgesBySource[source.uid] = emptyList()
                    targetUidSetsBySource[source.uid] = HashSet()
                } else {
                    val edges = mutableListOf<Pair<Int, String>>()
                    val targetsSet = HashSet<Int>()
                    entries.forEach { target ->
                        if (source.uid != target.uid && !target.excludeRecursion) {
                            val targetKeys = validKeysByUid[target.uid].orEmpty()
                            val matchedKey = targetKeys.firstOrNull { (_, lowerKey) ->
                                containsWholePhraseLower(cleanLower, lowerKey)
                            }?.first
                            if (matchedKey != null) {
                                edges.add(target.uid to matchedKey)
                                targetsSet.add(target.uid)
                            }
                        }
                    }
                    rawEdgesBySource[source.uid] = edges
                    targetUidSetsBySource[source.uid] = targetsSet
                }
            }
        }

        // 3. Assemble RecursionNodes with O(1) mutual/circular lookup
        return entries.map { source ->
            val outgoing = rawEdgesBySource[source.uid].orEmpty().map { (targetUid, matchedKey) ->
                val isMutual = targetUidSetsBySource[targetUid]?.contains(source.uid) == true
                RecursionEdge(
                    targetUid = targetUid,
                    targetTitle = titleByUid[targetUid] ?: "Entry #$targetUid",
                    matchedKeyword = matchedKey,
                    isCircular = isMutual,
                    chainDepth = 1
                )
            }
            RecursionNode(
                uid = source.uid,
                title = titleByUid[source.uid] ?: source.comment,
                templateType = source.classifyType(),
                primaryKeys = source.key,
                secondaryKeys = source.keysecondary,
                preventRecursion = source.preventRecursion,
                excludeRecursion = source.excludeRecursion,
                outgoingLinks = outgoing
            )
        }
    }

    /**
     * Inspects the graph and generates actionable linter alerts:
     * - Circular Recursion Bombs (A ↔ B)
     * - Deep Cascade Chains (3+ hops, bounded BFS/DFS to prevent O(N!) blowup on dense graphs)
     * - Unprotected child recursion opportunities
     */
    fun auditRecursionAlerts(project: UniverseProject): List<RecursionLinterAlert> {
        val nodes = buildRecursionGraph(project)
        val nodeMap = nodes.associateBy { it.uid }
        val alerts = mutableListOf<RecursionLinterAlert>()
        val seenPairs = HashSet<Long>()

        // 1. Detect Circular Loops (A ↔ B)
        nodes.forEach { source ->
            source.outgoingLinks.forEach { edge ->
                if (edge.isCircular) {
                    val a = minOf(source.uid, edge.targetUid).toLong()
                    val b = maxOf(source.uid, edge.targetUid).toLong()
                    val pairKey = (a shl 32) or (b and 0xFFFFFFFFL)
                    if (seenPairs.add(pairKey)) {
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
        }

        // 2. Detect Deep Cascading Chains (3 hops = 4 nodes) with strict depth & step bounds
        // Stops immediately upon finding a 4-node simple path per root so dense 200+ entry graphs
        // never experience exponential O(N!) path enumeration.
        val maxTotalDeepAlerts = 40
        var totalDeepAlerts = 0
        var totalSteps = 0
        val maxStepsBudget = 6000

        fun findFirstDeepChainsForRoot(rootUid: Int): List<List<Int>> {
            val found = mutableListOf<List<Int>>()
            val path = ArrayList<Int>(4)
            path.add(rootUid)

            fun dfs(currentUid: Int) {
                if (found.size >= 2 || totalSteps >= maxStepsBudget) return
                totalSteps++
                val node = nodeMap[currentUid] ?: return
                if (node.preventRecursion || node.outgoingLinks.isEmpty()) return

                for (edge in node.outgoingLinks) {
                    if (found.size >= 2 || totalSteps >= maxStepsBudget) return
                    val nextUid = edge.targetUid
                    if (nextUid in path) continue
                    path.add(nextUid)
                    if (path.size == 4) {
                        found.add(path.toList())
                    } else {
                        dfs(nextUid)
                    }
                    path.removeAt(path.lastIndex)
                }
            }

            dfs(rootUid)
            return found
        }

        for (root in nodes) {
            if (totalDeepAlerts >= maxTotalDeepAlerts || totalSteps >= maxStepsBudget) break
            if (root.preventRecursion || root.outgoingLinks.isEmpty()) continue
            val deepPaths = findFirstDeepChainsForRoot(root.uid)
            for (path in deepPaths) {
                if (totalDeepAlerts >= maxTotalDeepAlerts) break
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
                        description = "Deep Recursion Chain (${path.size - 1}+ hops): ${chainTitles.joinToString(" → ")}. May cause sudden context explosion during roleplay turns.",
                        quickFixAction = "PREVENT_RECURSION"
                    )
                )
                totalDeepAlerts++
            }
        }

        // 3. Unprotected child keywords in long entries (capped to keep alert list snappy)
        var unprotectedCount = 0
        for (node in nodes) {
            if (unprotectedCount >= 60) break
            if (!node.preventRecursion && node.outgoingLinks.size >= 3) {
                node.outgoingLinks.take(2).forEach { link ->
                    if (unprotectedCount < 60) {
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
                        unprotectedCount++
                    }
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
        if (!content.contains("<wi-exclude>", ignoreCase = true)) return content
        return content.replace(WI_EXCLUDE_REGEX, " ")
    }

    private fun wrapWordInWiExclude(text: String, word: String): String {
        if (word.isBlank() || text.contains("<wi-exclude>$word</wi-exclude>", ignoreCase = true)) return text
        val pattern = Regex("""\b(${Regex.escape(word)})\b""", RegexOption.IGNORE_CASE)
        return pattern.replace(text) { matchResult ->
            "<wi-exclude>${matchResult.value}</wi-exclude>"
        }
    }

    private fun containsWholePhraseLower(lowerText: String, lowerPhrase: String): Boolean {
        if (lowerPhrase.isEmpty() || lowerText.length < lowerPhrase.length) return false
        var idx = lowerText.indexOf(lowerPhrase)
        while (idx >= 0) {
            val beforeOk = idx == 0 || !isWordChar(lowerText[idx - 1])
            val afterIdx = idx + lowerPhrase.length
            val afterOk = afterIdx >= lowerText.length || !isWordChar(lowerText[afterIdx])
            if (beforeOk && afterOk) return true
            idx = lowerText.indexOf(lowerPhrase, idx + 1)
        }
        return false
    }

    private fun isWordChar(c: Char): Boolean = c.isLetterOrDigit() || c == '_'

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
