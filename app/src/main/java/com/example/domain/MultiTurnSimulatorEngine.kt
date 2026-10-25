package com.example.domain

import com.example.model.ActivatedEntryStep
import com.example.model.MultiTurnSimulationResult
import com.example.model.STEntry
import com.example.model.SimulatorTurn
import com.example.model.SuppressedEntryDiagnostic
import com.example.model.UniverseProject

object MultiTurnSimulatorEngine {

    /**
     * Executes the comprehensive 4-stage Lorebook execution pipeline across multi-turn conversation history:
     * 1. Primary keys + 4 selective logic gates
     * 2. Recursion passes up to [maxRecursionDepth]
     * 3. Inclusion Group resolution (Override state machine + Group Weight)
     * 4. Token budget cap and 6-tier priority sorting
     */
    fun runMultiTurnSimulation(
        project: UniverseProject,
        turns: List<SimulatorTurn>,
        maxRecursionDepth: Int = 3,
        scanTurnsCount: Int = 5
    ): MultiTurnSimulationResult {
        val entries = project.lorebook.entries.filter { !it.disable && !it.isSectionDivider() }
        val constants = entries.filter { it.constant }.sortedWith(compareBy({ it.position }, { -it.order }))
        val conditionalPool = entries.filter { !it.constant }

        val isGreetingTurn = turns.size <= 1
        val conversationText = turns.takeLast(scanTurnsCount).joinToString("\n") { it.content }

        val activatedSteps = mutableListOf<ActivatedEntryStep>()
        val activatedUids = constants.map { it.uid }.toMutableSet()
        val suppressed = mutableListOf<SuppressedEntryDiagnostic>()
        val matchedKeywordsMap = mutableMapOf<String, MutableList<String>>()

        var runningTokens = constants.sumOf { it.estimateTokens() }

        // STAGE 1: Depth 0 — Direct Keyword Scanning on Recent Chat Turns
        val depthZeroTriggered = mutableListOf<STEntry>()
        for (entry in conditionalPool) {
            if (isGreetingTurn && entry.excludeGreeting) {
                suppressed.add(
                    SuppressedEntryDiagnostic(
                        entry = entry,
                        reason = "Suppressed on initial greeting turn (excludeGreeting: true)"
                    )
                )
                continue
            }
            if (entry.delayUntilRecursion) continue

            val match = findMatchingKeyword(entry, conversationText, project.lorebook.settings.matchWholeWords)
            if (match != null) {
                activatedUids.add(entry.uid)
                runningTokens += entry.estimateTokens()
                val step = ActivatedEntryStep(
                    entry = entry,
                    depthLevel = 0,
                    matchedKeyword = match,
                    triggeredBySource = "Chat Turn History (Direct Match)",
                    cumulativeTokens = runningTokens
                )
                activatedSteps.add(step)
                depthZeroTriggered.add(entry)
                matchedKeywordsMap.getOrPut(match) { mutableListOf() }.add(entry.comment)
            }
        }

        // STAGE 2: Depth 1..maxRecursionDepth — Recursive Scanning Cascades
        if (project.lorebook.recursiveScanning && maxRecursionDepth > 0) {
            var currentWave = depthZeroTriggered.filter { !it.preventRecursion }
            for (depth in 1..maxRecursionDepth) {
                if (currentWave.isEmpty()) break
                val nextWave = mutableListOf<STEntry>()

                for (parent in currentWave) {
                    val cleanParentContent = stripWiExclude(parent.content)

                    for (candidate in conditionalPool) {
                        if (candidate.uid in activatedUids || candidate.excludeRecursion) continue
                        if (isGreetingTurn && candidate.excludeGreeting) {
                            suppressed.add(
                                SuppressedEntryDiagnostic(
                                    entry = candidate,
                                    reason = "Suppressed on greeting turn during recursion pass"
                                )
                            )
                            continue
                        }

                        val match = findMatchingKeyword(candidate, cleanParentContent, project.lorebook.settings.matchWholeWords)
                        if (match != null) {
                            activatedUids.add(candidate.uid)
                            runningTokens += candidate.estimateTokens()
                            val step = ActivatedEntryStep(
                                entry = candidate,
                                depthLevel = depth,
                                matchedKeyword = match,
                                triggeredBySource = parent.comment.ifBlank { "Entry #${parent.uid}" },
                                cumulativeTokens = runningTokens
                            )
                            activatedSteps.add(step)
                            matchedKeywordsMap.getOrPut(match) { mutableListOf() }.add(candidate.comment)
                            if (!candidate.preventRecursion) {
                                nextWave.add(candidate)
                            }
                        }
                    }
                }
                currentWave = nextWave
            }
        }

        // STAGE 3: Inclusion Group Resolution (State Overrides & Group Weights)
        val resolvedSteps = mutableListOf<ActivatedEntryStep>()
        val groupedCandidates = activatedSteps.groupBy { it.entry.group.trim().lowercase() }

        for ((groupKey, groupSteps) in groupedCandidates) {
            if (groupKey.isEmpty() || groupSteps.size == 1) {
                resolvedSteps.addAll(groupSteps)
            } else {
                val hasOverride = groupSteps.any { it.entry.groupOverride }
                if (hasOverride) {
                    // Highest priority order wins; others in group are suppressed
                    val winner = groupSteps.maxByOrNull { it.entry.order }
                    if (winner != null) {
                        resolvedSteps.add(winner)
                        groupSteps.filter { it.entry.uid != winner.entry.uid }.forEach { loser ->
                            suppressed.add(
                                SuppressedEntryDiagnostic(
                                    entry = loser.entry,
                                    reason = "Overridden by higher-order state '${winner.entry.comment}' (order ${winner.entry.order} > ${loser.entry.order})",
                                    group = groupKey,
                                    winningUid = winner.entry.uid
                                )
                            )
                        }
                    }
                } else {
                    // Check if group uses groupWeight for probabilistic / priority ordering
                    val sortedByWeight = groupSteps.sortedByDescending { it.entry.groupWeight }
                    resolvedSteps.addAll(sortedByWeight)
                }
            }
        }

        // STAGE 4: Token Budget Cap & 6-Tier Priority Sorting
        val sortedCandidates = resolvedSteps.sortedWith(
            compareBy<ActivatedEntryStep> { tierRank(it.entry) }
                .thenBy { it.entry.position }
                .thenByDescending { it.entry.order }
        )

        val budgetCap = project.lorebook.tokenBudget
        val finalActiveSteps = mutableListOf<ActivatedEntryStep>()
        var allocatedTokens = constants.sumOf { it.estimateTokens() }

        for (step in sortedCandidates) {
            val cost = step.entry.estimateTokens()
            if (step.entry.ignoreBudget || allocatedTokens + cost <= budgetCap) {
                allocatedTokens += cost
                finalActiveSteps.add(step.copy(cumulativeTokens = allocatedTokens))
            } else {
                suppressed.add(
                    SuppressedEntryDiagnostic(
                        entry = step.entry,
                        reason = "Evicted by Token Budget cap (${allocatedTokens + cost}t > ${budgetCap}t limit)"
                    )
                )
            }
        }

        val personaName = project.characterCards.firstOrNull()?.name ?: "Narrator"
        val replyPreview = buildSimulationNarration(project, personaName, finalActiveSteps, constants)

        return MultiTurnSimulationResult(
            turns = turns,
            constantEntries = constants,
            triggeredSteps = finalActiveSteps,
            suppressedEntries = suppressed,
            matchedKeywordsInText = matchedKeywordsMap,
            totalConstantTokens = constants.sumOf { it.estimateTokens() },
            totalTriggeredTokens = finalActiveSteps.sumOf { it.entry.estimateTokens() },
            tokenBudget = budgetCap,
            simulatedRoleplayReply = replyPreview
        )
    }

    /**
     * 6-Tier Priority Ranking (PRD / Lumiverse specification):
     * Tier 1: System Rules & Metaphysics (Position 4, Order 290)
     * Tier 2: Scene & Combat Timers (Sticky active)
     * Tier 3: Direct Character & Presence Hooks (Position 1, Order 200)
     * Tier 4: Factions & Lore Hooks (Position 1, Order 130)
     * Tier 5: Locations & General Atlas (Position 0, Order 110)
     * Tier 6: Ambient Rumors & Lexicon (Position 2, Order 100)
     */
    private fun tierRank(entry: STEntry): Int {
        if (entry.constant || entry.position == 4) return 1
        if (entry.sticky > 0) return 2
        if (entry.position == 1 && entry.order >= 180) return 3
        if (entry.position == 1) return 4
        if (entry.position == 0) return 5
        return 6
    }

    private fun findMatchingKeyword(entry: STEntry, text: String, defaultMatchWholeWords: Boolean): String? {
        if (text.isBlank() || entry.key.isEmpty()) return null
        val matchWhole = entry.matchWholeWords ?: defaultMatchWholeWords
        val primaryMatch = entry.key.firstOrNull { key ->
            matchesKey(text, key, entry.caseSensitive, matchWhole)
        } ?: return null

        if (entry.selective && entry.keysecondary.isNotEmpty()) {
            val secondaryMatches = entry.keysecondary.map { sec ->
                matchesKey(text, sec, entry.caseSensitive, matchWhole)
            }
            val passes = when (entry.selectiveLogic) {
                0 -> secondaryMatches.all { it } // AND ALL
                1 -> secondaryMatches.none { it } // NOT ANY / NOT NONE
                2 -> secondaryMatches.any { it } // AND ANY / OR ANY
                3 -> !secondaryMatches.all { it } // NOT ALL
                else -> secondaryMatches.any { it }
            }
            if (!passes) return null
        }
        return primaryMatch
    }

    private fun matchesKey(text: String, key: String, caseSensitive: Boolean, wholeWord: Boolean): Boolean {
        val cleanKey = key.trim()
        if (cleanKey.isEmpty()) return false
        return if (wholeWord) {
            val opts = if (caseSensitive) emptySet() else setOf(RegexOption.IGNORE_CASE)
            Regex("""\b${Regex.escape(cleanKey)}\b""", opts).containsMatchIn(text)
        } else {
            text.contains(cleanKey, ignoreCase = !caseSensitive)
        }
    }

    private fun stripWiExclude(content: String): String {
        return content.replace(Regex("""<wi-exclude>.*?</wi-exclude>""", RegexOption.DOT_MATCHES_ALL), " ")
    }

    private fun buildSimulationNarration(
        project: UniverseProject,
        personaName: String,
        triggered: List<ActivatedEntryStep>,
        constants: List<STEntry>
    ): String {
        if (triggered.isEmpty() && constants.isEmpty()) {
            return "No entries triggered. The LLM will generate from base Persona instructions."
        }
        val topTitles = (triggered.map { it.entry.comment } + constants.map { it.comment }).distinct().take(5)
        val activeDirectives = triggered.filter { it.entry.content.contains("will instantly") }.map { it.entry.content }

        return buildString {
            appendLine("=== Injected Prompt Context (${triggered.size} triggers + ${constants.size} constants) ===")
            appendLine("Active World Lore: ${topTitles.joinToString(" • ")}")
            if (activeDirectives.isNotEmpty()) {
                appendLine("⚡ Active Directive: ${activeDirectives.first()}")
            }
            appendLine()
            append("*Responding as $personaName with deep awareness of ")
            append(triggered.joinToString(", ") { "'${it.matchedKeyword}'" }.ifBlank { "canonical foundation" })
            append(".*")
        }
    }
}
