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
        val currentTurnText = turns.lastOrNull()?.content.orEmpty()
        val defaultMatchWhole = project.lorebook.settings.matchWholeWords
        val isSillyTavernPlatform = project.forgeConfig.targetPlatform == com.example.model.TargetPlatform.SILLYTAVERN_V2_V3

        // Track per-entry temporal timers (sticky, cooldown, delay) across earlier turns 0 until turns.lastIndex (F-13)
        val stickyTurnsLeft = mutableMapOf<Int, Int>()
        val stickyTriggeredAtTurn = mutableMapOf<Int, Int>()
        val cooldownTurnsLeft = mutableMapOf<Int, Int>()
        val consecutiveMatchStreak = mutableMapOf<Int, Int>()

        if (turns.size > 1) {
            for (t in 0 until (turns.size - 1)) {
                val turnText = turns[t].content
                val turnNumber = t + 1
                val isTurnZeroGreeting = (t == 0)
                for (entry in conditionalPool) {
                    val hasTimers = entry.sticky > 0 || entry.cooldown > 0 || entry.delay > 0
                    if (!hasTimers) continue

                    val rawMatch = findMatchingKeyword(entry, turnText, defaultMatchWhole)
                    val nextStreak = if (rawMatch != null) (consecutiveMatchStreak[entry.uid] ?: 0) + 1 else 0
                    consecutiveMatchStreak[entry.uid] = nextStreak

                    val sLeft = stickyTurnsLeft[entry.uid] ?: 0
                    val cLeft = cooldownTurnsLeft[entry.uid] ?: 0

                    if (sLeft > 0) {
                        val nextS = sLeft - 1
                        stickyTurnsLeft[entry.uid] = nextS
                        if (nextS == 0 && entry.cooldown > 0) {
                            cooldownTurnsLeft[entry.uid] = entry.cooldown
                        }
                    } else if (cLeft > 0) {
                        cooldownTurnsLeft[entry.uid] = cLeft - 1
                    } else {
                        if (isTurnZeroGreeting && entry.excludeGreeting) continue
                        if (entry.delayUntilRecursion) continue
                        if (rawMatch != null) {
                            val passesDelay = if (entry.delay <= 0) {
                                true
                            } else if (isSillyTavernPlatform) {
                                turnNumber >= entry.delay
                            } else {
                                nextStreak >= entry.delay
                            }
                            if (passesDelay) {
                                if (entry.sticky > 0) {
                                    stickyTurnsLeft[entry.uid] = entry.sticky
                                    stickyTriggeredAtTurn[entry.uid] = turnNumber
                                } else if (entry.cooldown > 0) {
                                    cooldownTurnsLeft[entry.uid] = entry.cooldown
                                }
                            }
                        }
                    }
                }
            }
        }

        val activatedSteps = mutableListOf<ActivatedEntryStep>()
        val activatedUids = constants.map { it.uid }.toMutableSet()
        val suppressed = mutableListOf<SuppressedEntryDiagnostic>()
        val matchedKeywordsMap = mutableMapOf<String, MutableList<String>>()

        var runningTokens = constants.sumOf { it.estimateTokens() }

        // STAGE 1: Depth 0 — Direct Keyword Scanning & Temporal Timer State Machine on Current Turn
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

            val hasTimers = entry.sticky > 0 || entry.cooldown > 0 || entry.delay > 0
            if (hasTimers) {
                val currentTurnMatch = findMatchingKeyword(entry, currentTurnText, defaultMatchWhole)
                val streak = if (currentTurnMatch != null) (consecutiveMatchStreak[entry.uid] ?: 0) + 1 else 0
                consecutiveMatchStreak[entry.uid] = streak

                val sLeft = stickyTurnsLeft[entry.uid] ?: 0
                val cLeft = cooldownTurnsLeft[entry.uid] ?: 0

                if (sLeft > 0) {
                    val originTurn = stickyTriggeredAtTurn[entry.uid] ?: 1
                    val stickyKey = currentTurnMatch ?: entry.key.firstOrNull()?.trim()?.ifEmpty { "(Sticky)" } ?: "(Sticky)"
                    activatedUids.add(entry.uid)
                    runningTokens += entry.estimateTokens()
                    val step = ActivatedEntryStep(
                        entry = entry,
                        depthLevel = 0,
                        matchedKeyword = stickyKey,
                        triggeredBySource = "Sticky Persistence ($sLeft turn(s) remaining from Turn #$originTurn)",
                        cumulativeTokens = runningTokens
                    )
                    activatedSteps.add(step)
                    depthZeroTriggered.add(entry)
                    matchedKeywordsMap.getOrPut(stickyKey) { mutableListOf() }.add(entry.comment)
                    continue
                }

                if (cLeft > 0) {
                    if (currentTurnMatch != null) {
                        suppressed.add(
                            SuppressedEntryDiagnostic(
                                entry = entry,
                                reason = "Suppressed by cooldown timer ($cLeft turn(s) remaining after previous activation)"
                            )
                        )
                    }
                    continue
                }

                if (currentTurnMatch != null) {
                    if (entry.delay > 0) {
                        if (isSillyTavernPlatform && turns.size < entry.delay) {
                            suppressed.add(
                                SuppressedEntryDiagnostic(
                                    entry = entry,
                                    reason = "Blocked by SillyTavern turn delay (requires turn >= ${entry.delay}, current turn = ${turns.size})"
                                )
                            )
                            continue
                        } else if (!isSillyTavernPlatform && entry.delay > 1 && streak < entry.delay) {
                            suppressed.add(
                                SuppressedEntryDiagnostic(
                                    entry = entry,
                                    reason = "Blocked by Lumiverse Sustained Theme delay (matched $streak/${entry.delay} consecutive turns)"
                                )
                            )
                            continue
                        }
                    }

                    activatedUids.add(entry.uid)
                    runningTokens += entry.estimateTokens()
                    val step = ActivatedEntryStep(
                        entry = entry,
                        depthLevel = 0,
                        matchedKeyword = currentTurnMatch,
                        triggeredBySource = "Chat Turn History (Direct Match)",
                        cumulativeTokens = runningTokens
                    )
                    activatedSteps.add(step)
                    depthZeroTriggered.add(entry)
                    matchedKeywordsMap.getOrPut(currentTurnMatch) { mutableListOf() }.add(entry.comment)
                }
            } else {
                val match = findMatchingKeyword(entry, conversationText, defaultMatchWhole)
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

        // STAGE 3: Inclusion Group Resolution (State Overrides & Mutual-Exclusion Group Weights, F-14)
        val resolvedSteps = mutableListOf<ActivatedEntryStep>()
        val groupedCandidates = activatedSteps.groupBy { it.entry.group.trim().lowercase() }

        for ((groupKey, groupSteps) in groupedCandidates) {
            if (groupKey.isEmpty() || groupSteps.size == 1) {
                resolvedSteps.addAll(groupSteps)
            } else {
                val overridePool = groupSteps.filter { it.entry.groupOverride }
                if (overridePool.isNotEmpty()) {
                    // Highest priority order within the override pool wins; others in group are suppressed
                    val winner = overridePool.maxByOrNull { it.entry.order }
                    if (winner != null) {
                        resolvedSteps.add(winner)
                        groupSteps.filter { it.entry.uid != winner.entry.uid }.forEach { loser ->
                            suppressed.add(
                                SuppressedEntryDiagnostic(
                                    entry = loser.entry,
                                    reason = "Overridden in group '$groupKey' by override state '${winner.entry.comment}' (order ${winner.entry.order})",
                                    group = groupKey,
                                    winningUid = winner.entry.uid
                                )
                            )
                        }
                    }
                } else {
                    // Weighted mutual-exclusion selection across groupWeight
                    val totalWeight = groupSteps.sumOf { it.entry.groupWeight.coerceAtLeast(1) }.coerceAtLeast(1)
                    val seed = kotlin.math.abs(conversationText.hashCode() xor groupKey.hashCode())
                    val targetRoll = seed % totalWeight
                    var cumulative = 0
                    var winner = groupSteps.first()
                    for (candidate in groupSteps) {
                        cumulative += candidate.entry.groupWeight.coerceAtLeast(1)
                        if (targetRoll < cumulative) {
                            winner = candidate
                            break
                        }
                    }
                    resolvedSteps.add(winner)
                    groupSteps.filter { it.entry.uid != winner.entry.uid }.forEach { loser ->
                        suppressed.add(
                            SuppressedEntryDiagnostic(
                                entry = loser.entry,
                                reason = "Lost mutual-exclusion group roll in '$groupKey' to '${winner.entry.comment}' (weight ${loser.entry.groupWeight}/$totalWeight)",
                                group = groupKey,
                                winningUid = winner.entry.uid
                            )
                        )
                    }
                }
            }
        }

        // STAGE 4: Token Budget Cap & 6-Tier Priority Sorting
        val sortedCandidates = resolvedSteps.sortedWith(
            compareBy<ActivatedEntryStep> { tierRank(it.entry) }
                .thenBy { it.entry.position }
                .thenByDescending { it.entry.order }
        )

        val budgetCap = project.lorebook.effectiveTokenCeiling()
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
        val primaryMatch = entry.key.map { it.trim() }.firstOrNull { key ->
            key.isNotEmpty() && matchesKey(text, key, entry.caseSensitive, matchWhole, entry.useRegex)
        } ?: return null

        if (entry.selective && entry.keysecondary.isNotEmpty()) {
            val cleanSecondary = entry.keysecondary.map { it.trim() }.filter { it.isNotEmpty() }
            if (cleanSecondary.isNotEmpty()) {
                val secondaryMatches = cleanSecondary.map { sec ->
                    matchesKey(text, sec, entry.caseSensitive, matchWhole, entry.useRegex)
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
        }
        return primaryMatch
    }

    private fun matchesKey(
        text: String,
        key: String,
        caseSensitive: Boolean,
        wholeWord: Boolean,
        useRegex: Boolean = false
    ): Boolean {
        val cleanKey = key.trim()
        if (cleanKey.isEmpty()) return false
        val isSlashRegex = cleanKey.length > 2 && cleanKey.startsWith("/") && cleanKey.lastIndexOf('/') > 0
        if (useRegex || isSlashRegex) {
            return runCatching {
                val pattern = if (isSlashRegex) cleanKey.substring(1, cleanKey.lastIndexOf('/')) else cleanKey
                val opts = if (caseSensitive) emptySet() else setOf(RegexOption.IGNORE_CASE)
                Regex(pattern, opts).containsMatchIn(text)
            }.getOrDefault(false)
        }
        return if (wholeWord) {
            val opts = if (caseSensitive) emptySet() else setOf(RegexOption.IGNORE_CASE)
            Regex("""\b${Regex.escape(cleanKey)}\b""", opts).containsMatchIn(text)
        } else {
            text.contains(cleanKey, ignoreCase = !caseSensitive)
        }
    }

    private fun stripWiExclude(content: String): String {
        return content.replace(
            Regex("""<wi-exclude>.*?</wi-exclude>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)),
            " "
        )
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
