package com.example.domain

import com.example.model.AuditRuntimeProfile
import com.example.model.LoreKeywordValidator
import com.example.model.RecursionEdge
import com.example.model.RecursionIssueType
import com.example.model.RecursionLinterAlert
import com.example.model.RecursionNode
import com.example.model.UniverseProject

object RecursionLinterEngine {

    private val WI_EXCLUDE_REGEX = Regex(
        """<wi-exclude>.*?</wi-exclude>""",
        setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
    )

    /**
     * Builds a full directed graph of recursive keyword triggers between all active Lorebook entries.
     * Precomputes lowercased text and normalized trigger keys in O(N) and uses zero-allocation
     * word-boundary scanning so 200+ entry lorebooks complete in milliseconds.
     */
    fun buildRecursionGraph(project: UniverseProject): List<RecursionNode> {
        val entries = project.lorebook.entries.filter { !it.disable && !it.isSectionDivider() }
        if (entries.isEmpty()) return emptyList()

        // 1. Precompute normalized scannable text and valid trigger keys once per entry (O(N))
        val cleanLowerByUid = HashMap<Int, String>(entries.size * 2)
        val validKeysByUid = HashMap<Int, List<Pair<String, String>>>(entries.size * 2)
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
     * Inspects the graph and generates profile-accurate, actionable recursion alerts:
     * - Circular Recursion Loops (A ↔ B) -> Safe SillyTavern/Lumiverse `preventRecursion = true`
     * - Deep Cascade Chains (3+ hops, bounded DFS to stay O(1)-bounded on 200+ entry graphs)
     * - High Fan-Out Hubs:
     *   - In SillyTavern mode: recommends safe `preventRecursion = true` (NEVER leaks `<wi-exclude>` tags)
     *   - In Lumiverse mode: offers `<wi-exclude>` (marked review-required) for tangential child keywords
     */
    fun auditRecursionAlerts(
        project: UniverseProject,
        profile: AuditRuntimeProfile = AuditRuntimeProfile.SILLYTAVERN
    ): List<RecursionLinterAlert> {
        // If recursive scanning is globally disabled for the lorebook, recursive cascades won't occur.
        if (!project.lorebook.recursiveScanning && !project.lorebook.settings.recursiveScanning) {
            return emptyList()
        }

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
                                description = "Mutual loop: '${source.title}' and '${edge.targetTitle}' trigger each other via '${edge.matchedKeyword}'. Enabling preventRecursion breaks the cycle cleanly without editing prose.",
                                quickFixAction = "PREVENT_RECURSION"
                            )
                        )
                    }
                }
            }
        }

        // 2. Detect Deep Cascading Chains (3 hops = 4 nodes) with strict depth & step bounds
        val maxTotalDeepAlerts = 30
        var totalDeepAlerts = 0
        var totalSteps = 0
        val maxStepsBudget = 6000

        fun findFirstDeepChainsForRoot(rootUid: Int): List<List<Int>> {
            val found = mutableListOf<List<Int>>()
            val path = ArrayList<Int>(4)
            path.add(rootUid)

            fun dfs(currentUid: Int) {
                if (found.size >= 1 || totalSteps >= maxStepsBudget) return
                totalSteps++
                val node = nodeMap[currentUid] ?: return
                if (node.preventRecursion || node.outgoingLinks.isEmpty()) return

                for (edge in node.outgoingLinks) {
                    if (found.size >= 1 || totalSteps >= maxStepsBudget) return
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
                        description = "3+ hop cascade: ${chainTitles.joinToString(" → ")}. Stopping further recursion on '$secondTitle' caps context spikes during roleplay.",
                        quickFixAction = "PREVENT_RECURSION"
                    )
                )
                totalDeepAlerts++
            }
        }

        // 3. High fan-out hubs (4+ child triggers from one entry)
        var hubAlertsCount = 0
        for (node in nodes) {
            if (hubAlertsCount >= 25) break
            if (!node.preventRecursion && node.outgoingLinks.size >= 4) {
                if (profile == AuditRuntimeProfile.LUMIVERSE) {
                    val link = node.outgoingLinks.first()
                    alerts.add(
                        RecursionLinterAlert(
                            issueType = RecursionIssueType.UNPROTECTED_CHILD,
                            sourceUid = node.uid,
                            sourceTitle = node.title,
                            targetUid = link.targetUid,
                            targetTitle = link.targetTitle,
                            triggeringKeyword = link.matchedKeyword,
                            description = "'${node.title}' pulls ${node.outgoingLinks.size} other entries recursively (including '${link.targetTitle}' via '${link.matchedKeyword}'). In Lumiverse, wrapping tangential mentions in <wi-exclude> blocks accidental pulls.",
                            quickFixAction = "WI_EXCLUDE"
                        )
                    )
                    hubAlertsCount++
                } else {
                    val sampleTargets = node.outgoingLinks.take(3).joinToString(", ") { it.targetTitle }
                    alerts.add(
                        RecursionLinterAlert(
                            issueType = RecursionIssueType.UNPROTECTED_CHILD,
                            sourceUid = node.uid,
                            sourceTitle = node.title,
                            targetUid = node.uid,
                            targetTitle = node.title,
                            triggeringKeyword = "${node.outgoingLinks.size} child triggers",
                            description = "High fan-out hub: '${node.title}' recursively triggers ${node.outgoingLinks.size} other entries ($sampleTargets). Enabling preventRecursion stops a single mention from flooding your token budget.",
                            quickFixAction = "PREVENT_RECURSION"
                        )
                    )
                    hubAlertsCount++
                }
            }
        }

        return alerts.distinctBy { "${it.sourceUid}_${it.targetUid}_${it.issueType}" }
    }

    /**
     * Builds a human-readable Before vs After text pair for legacy callers.
     * Prefer [StructuredDiffEngine.diffForRecursionAlert] for UI rendering.
     */
    fun buildRecursionAlertDiffPreview(
        project: UniverseProject,
        alert: RecursionLinterAlert
    ): Pair<String, String> {
        val afterProject = when (alert.quickFixAction) {
            "PREVENT_RECURSION" -> applyPreventRecursion(project, alert.targetUid)
            "EXCLUDE_RECURSION" -> applyExcludeRecursion(project, alert.targetUid)
            "WI_EXCLUDE" -> applyWiExcludeWrap(project, alert.sourceUid, alert.triggeringKeyword)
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
     * Safe Setting Fix: Enable preventRecursion = true on the entry (stops it from triggering downstream entries).
     */
    fun applyPreventRecursion(project: UniverseProject, uid: Int): UniverseProject {
        val entries = project.lorebook.entries.map { entry ->
            if (entry.uid == uid) entry.copy(preventRecursion = true) else entry
        }
        return project.copy(lorebook = project.lorebook.copy(entries = entries))
    }

    /**
     * Safe Setting Fix: Enable excludeRecursion = true on the entry (only direct chat messages can trigger it).
     */
    fun applyExcludeRecursion(project: UniverseProject, uid: Int): UniverseProject {
        val entries = project.lorebook.entries.map { entry ->
            if (entry.uid == uid) entry.copy(excludeRecursion = true) else entry
        }
        return project.copy(lorebook = project.lorebook.copy(entries = entries))
    }

    /**
     * Lumiverse-only Text Fix: Wrap child keywords inside <wi-exclude>keyword</wi-exclude>.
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
     * Switch entry to Selective Logic with an explicit caller-provided secondary key (never hardcoded).
     */
    fun applySwitchToSelectiveLogic(
        project: UniverseProject,
        targetUid: Int,
        secondaryKey: String
    ): UniverseProject {
        if (secondaryKey.isBlank()) return project
        val entries = project.lorebook.entries.map { entry ->
            if (entry.uid == targetUid) {
                val updatedSecondary = (entry.keysecondary + secondaryKey.trim()).distinct()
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

    fun explainRecursionAlertRationale(
        alert: RecursionLinterAlert,
        profile: AuditRuntimeProfile = AuditRuntimeProfile.SILLYTAVERN
    ): String {
        return when (alert.quickFixAction) {
            "WI_EXCLUDE" ->
                "'${alert.sourceTitle}' mentions '${alert.triggeringKeyword}' in its prose, which recursively pulls in '${alert.targetTitle}'. " +
                    "In Lumiverse, wrapping it in <wi-exclude>${alert.triggeringKeyword}</wi-exclude> hides that word from the keyword scanner while stripping the tags before the LLM sees it. " +
                    "(Note: Switch to SillyTavern profile if exporting to standard SillyTavern, which does not strip <wi-exclude> tags.)"

            "EXCLUDE_RECURSION" ->
                "Turns on 'Non-Recursable (excludeRecursion = true)' on '${alert.targetTitle}'. It will still activate whenever mentioned directly in chat, but other lorebook entries can no longer pull it in accidentally."

            else ->
                "Turns on 'Prevent Further Recursion (preventRecursion = true)' on '${alert.targetTitle}' — a 100% safe SillyTavern & Lumiverse setting. " +
                    "The entry still activates normally when triggered, but its text won't set off downstream chain reactions or mutual loops." +
                    if (profile == AuditRuntimeProfile.SILLYTAVERN) " (Zero prose edits; universally supported in SillyTavern V2/V3.)" else ""
        }
    }
}
