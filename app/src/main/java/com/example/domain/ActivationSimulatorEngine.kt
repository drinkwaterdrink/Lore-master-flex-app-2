package com.example.domain

import com.example.model.ActivatedEntryStep
import com.example.model.STEntry
import com.example.model.SimulationResult
import com.example.model.SuppressedEntryDiagnostic
import com.example.model.UniverseProject

object ActivationSimulatorEngine {

    internal fun boundedDraw(rawHash: Long, bound: Int): Int {
        val safeBound = bound.coerceAtLeast(1)
        return ((rawHash and 0x7FFF_FFFF_FFFF_FFFFL) % safeBound.toLong()).toInt()
    }

    /**
     * Simulates SillyTavern V2 & Lumiverse keyword scanning, selective logic gates,
     * group override state machines, and recursive activation up to [maxRecursionDepth].
     */
    fun simulateActivation(
        project: UniverseProject,
        sampleInput: String,
        maxRecursionDepth: Int = 3,
        isGreetingTurn: Boolean = false,
        seed: Long = 0L
    ): SimulationResult {
        val entries = project.lorebook.entries.filter { !it.disable && !it.isSectionDivider() }
        val constants = entries.filter { it.constant }.sortedWith(compareBy({ it.position }, { -it.order }))
        val conditionalPool = entries.filter { !it.constant }

        val activatedUids = constants.map { it.uid }.toMutableSet()
        val steps = mutableListOf<ActivatedEntryStep>()
        val suppressed = mutableListOf<SuppressedEntryDiagnostic>()
        var runningTriggeredTokens = 0

        // Depth 0: Direct scan against sampleInput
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
            if (entry.delayUntilRecursion) continue // Only triggers on recursive passes

            val (match, blockReason) = evaluateKeywordAndSelectiveGate(entry, sampleInput, project.lorebook.settings.matchWholeWords)
            if (match == null) {
                if (blockReason != null) {
                    suppressed.add(SuppressedEntryDiagnostic(entry = entry, reason = blockReason))
                }
                continue
            }
            val probRoll = evaluateProbabilityRoll(entry, sampleInput, seed)
            if (!probRoll.first) {
                suppressed.add(
                    SuppressedEntryDiagnostic(
                        entry = entry,
                        reason = "Primary key '$match' matched, but probability roll failed${probRoll.second}"
                    )
                )
                continue
            }
            activatedUids.add(entry.uid)
            runningTriggeredTokens += entry.estimateTokens()
            steps.add(
                ActivatedEntryStep(
                    entry = entry,
                    depthLevel = 0,
                    matchedKeyword = match,
                    triggeredBySource = "Chat Input (Direct Match)${probRoll.second}",
                    cumulativeTokens = runningTriggeredTokens
                )
            )
            depthZeroTriggered.add(entry)
        }

        // Depth 1..maxRecursionDepth: Recursive scan if enabled
        if (project.lorebook.recursiveScanning && maxRecursionDepth > 0) {
            var currentWave = depthZeroTriggered.filter { !it.preventRecursion }
            for (depth in 1..maxRecursionDepth) {
                if (currentWave.isEmpty()) break
                val nextWave = mutableListOf<STEntry>()
                for (parent in currentWave) {
                    val cleanParentContent = stripWiExclude(parent.content)
                    for (candidate in conditionalPool) {
                        if (candidate.uid in activatedUids || candidate.excludeRecursion) continue
                        if (isGreetingTurn && candidate.excludeGreeting) continue

                        val (match, blockReason) = evaluateKeywordAndSelectiveGate(
                            candidate,
                            cleanParentContent,
                            project.lorebook.settings.matchWholeWords
                        )
                        if (match == null) {
                            if (blockReason != null && suppressed.none { it.entry.uid == candidate.uid }) {
                                suppressed.add(SuppressedEntryDiagnostic(entry = candidate, reason = "$blockReason (in '${parent.comment}')"))
                            }
                            continue
                        }
                        val probRoll = evaluateProbabilityRoll(candidate, sampleInput, seed)
                        if (!probRoll.first) {
                            suppressed.add(
                                SuppressedEntryDiagnostic(
                                    entry = candidate,
                                    reason = "Recursive key '$match' matched, but probability roll failed${probRoll.second}"
                                )
                            )
                            continue
                        }
                        activatedUids.add(candidate.uid)
                        runningTriggeredTokens += candidate.estimateTokens()
                        steps.add(
                            ActivatedEntryStep(
                                entry = candidate,
                                depthLevel = depth,
                                matchedKeyword = match,
                                triggeredBySource = "${parent.comment.ifBlank { "Entry #${parent.uid}" }}${probRoll.second}",
                                cumulativeTokens = runningTriggeredTokens
                            )
                        )
                        if (!candidate.preventRecursion) {
                            nextWave.add(candidate)
                        }
                    }
                }
                currentWave = nextWave
            }
        }

        // Lumiverse / ST Inclusion Group Filtering (`applyWorldInfoGroupLogic`, F-14):
        // When multiple entries in the same inclusion group trigger:
        // - If any has groupOverride == true, restrict priority winner selection to the override pool!
        // - Otherwise, a weighted roll across `groupWeight` selects the single group winner!
        val resolvedSteps = mutableListOf<ActivatedEntryStep>()
        val groupedCandidates = steps.groupBy { it.entry.group.trim().lowercase() }
        for ((groupKey, groupSteps) in groupedCandidates) {
            if (groupKey.isEmpty() || groupSteps.size == 1) {
                resolvedSteps.addAll(groupSteps)
            } else {
                val overridePool = groupSteps.filter { it.entry.groupOverride }
                if (overridePool.isNotEmpty()) {
                    val winner = overridePool.maxByOrNull { it.entry.order }
                    if (winner != null) {
                        resolvedSteps.add(
                            winner.copy(
                                triggeredBySource = "${winner.triggeredBySource} • Group Override Winner"
                            )
                        )
                        groupSteps.filter { it.entry.uid != winner.entry.uid }.forEach { loser ->
                            suppressed.add(
                                SuppressedEntryDiagnostic(
                                    entry = loser.entry,
                                    reason = "Outranked in inclusion group '$groupKey' by override winner '${winner.entry.comment}' (order ${winner.entry.order})",
                                    group = groupKey,
                                    winningUid = winner.entry.uid
                                )
                            )
                        }
                    }
                } else {
                    val totalWeight = groupSteps.sumOf { it.entry.groupWeight.coerceAtLeast(1) }.coerceAtLeast(1)
                    val targetRoll = boundedDraw(
                        (sampleInput.hashCode().toLong() * 31L) xor groupKey.hashCode().toLong() xor seed,
                        totalWeight
                    )
                    var cumulative = 0
                    var chosen = groupSteps.first()
                    for (candidate in groupSteps) {
                        cumulative += candidate.entry.groupWeight.coerceAtLeast(1)
                        if (targetRoll < cumulative) {
                            chosen = candidate
                            break
                        }
                    }
                    resolvedSteps.add(
                        chosen.copy(
                            triggeredBySource = "${chosen.triggeredBySource} • Inclusion Group Winner (Weight ${chosen.entry.groupWeight}/$totalWeight)"
                        )
                    )
                    groupSteps.filter { it.entry.uid != chosen.entry.uid }.forEach { loser ->
                        suppressed.add(
                            SuppressedEntryDiagnostic(
                                entry = loser.entry,
                                reason = "Lost weighted inclusion group roll in '$groupKey' to '${chosen.entry.comment}' (Weight ${loser.entry.groupWeight}/$totalWeight)",
                                group = groupKey,
                                winningUid = chosen.entry.uid
                            )
                        )
                    }
                }
            }
        }

        // Sort by injection priority: Position ASC, then Order DESC
        val finalTriggeredSteps = resolvedSteps.sortedWith(compareBy({ it.entry.position }, { -it.entry.order }))
        val constantTokens = constants.sumOf { it.estimateTokens() }
        val activeLeadCard = project.characterCards.firstOrNull()
        val previewReply = buildSimulatedRoleplayPreview(project, activeLeadCard?.name ?: "Narrator", finalTriggeredSteps, constants)

        return SimulationResult(
            sampleInput = sampleInput,
            constantEntries = constants,
            activatedSteps = finalTriggeredSteps,
            totalConstantTokens = constantTokens,
            totalTriggeredTokens = finalTriggeredSteps.sumOf { it.entry.estimateTokens() },
            tokenBudget = project.lorebook.effectiveTokenCeiling(),
            simulatedRoleplayReply = previewReply,
            suppressedEntries = suppressed
        )
    }

    private fun evaluateProbabilityRoll(entry: STEntry, sampleInput: String, seed: Long): Pair<Boolean, String> {
        if (!entry.useProbability || entry.probability >= 100) return true to ""
        if (entry.probability <= 0) return false to " (Prob 0%)"
        val roll = boundedDraw(
            (sampleInput.hashCode().toLong() * 31L) xor (entry.uid.toLong() * 131L) xor seed,
            100
        ) + 1
        val passed = roll <= entry.probability
        return passed to " (Prob Roll $roll% vs ${entry.probability}%)"
    }

    private fun evaluateKeywordAndSelectiveGate(
        entry: STEntry,
        text: String,
        defaultMatchWholeWords: Boolean
    ): Pair<String?, String?> {
        if (text.isBlank() || entry.key.isEmpty()) return null to null
        val matchWhole = entry.matchWholeWords ?: defaultMatchWholeWords
        val primaryMatch = entry.key.map { it.trim() }.firstOrNull { key ->
            key.isNotEmpty() && matchesKey(text, key, entry.caseSensitive, matchWhole, entry.useRegex)
        } ?: return null to null

        if (entry.selective && entry.keysecondary.isNotEmpty()) {
            val cleanSecondary = entry.keysecondary.map { it.trim() }.filter { it.isNotEmpty() }
            if (cleanSecondary.isNotEmpty()) {
                val secondaryMatches = cleanSecondary.map { sec ->
                    matchesKey(text, sec, entry.caseSensitive, matchWhole, entry.useRegex)
                }
                val passesSelective = when (entry.selectiveLogic) {
                    0 -> secondaryMatches.all { it } // Lumiverse 0 = AND ALL
                    1 -> secondaryMatches.none { it } // Lumiverse 1 = NOT ANY
                    2 -> secondaryMatches.any { it } // Lumiverse 2 = AND ANY
                    3 -> !secondaryMatches.all { it } // Lumiverse 3 = NOT ALL
                    else -> secondaryMatches.any { it }
                }
                if (!passesSelective) {
                    val gateLabel = when (entry.selectiveLogic) {
                        0 -> "AND_ALL"
                        1 -> "NOT_ANY"
                        2 -> "AND_ANY"
                        3 -> "NOT_ALL"
                        else -> "SELECTIVE"
                    }
                    return null to "Primary key '$primaryMatch' matched, but blocked by Secondary Gate ($gateLabel on ${cleanSecondary.joinToString(", ")})"
                }
            }
        }
        return primaryMatch to null
    }

    private val WI_EXCLUDE_REGEX = Regex(
        """<wi-exclude>.*?</wi-exclude>""",
        setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
    )

    private fun matchesKey(
        text: String,
        key: String,
        caseSensitive: Boolean,
        wholeWord: Boolean,
        useRegex: Boolean = false
    ): Boolean {
        val cleanKey = key.trim()
        if (cleanKey.isEmpty() || text.length < cleanKey.length) return false
        val isSlashRegex = cleanKey.length > 2 && cleanKey.startsWith("/") &&
            cleanKey.lastIndexOf('/') > 0
        if (useRegex || isSlashRegex) {
            return runCatching {
                val pattern = if (isSlashRegex) {
                    cleanKey.substring(1, cleanKey.lastIndexOf('/'))
                } else {
                    cleanKey
                }
                val opts = if (caseSensitive) emptySet() else setOf(RegexOption.IGNORE_CASE)
                Regex(pattern, opts).containsMatchIn(text)
            }.getOrDefault(false)
        }
        return if (wholeWord) {
            containsWholePhrase(text, cleanKey, ignoreCase = !caseSensitive)
        } else {
            text.contains(cleanKey, ignoreCase = !caseSensitive)
        }
    }

    private fun containsWholePhrase(text: String, phrase: String, ignoreCase: Boolean): Boolean {
        var idx = text.indexOf(phrase, ignoreCase = ignoreCase)
        while (idx >= 0) {
            val beforeOk = idx == 0 || !isWordChar(text[idx - 1])
            val afterIdx = idx + phrase.length
            val afterOk = afterIdx >= text.length || !isWordChar(text[afterIdx])
            if (beforeOk && afterOk) return true
            idx = text.indexOf(phrase, idx + 1, ignoreCase = ignoreCase)
        }
        return false
    }

    private fun isWordChar(c: Char): Boolean = c.isLetterOrDigit() || c == '_'

    private fun stripWiExclude(content: String): String {
        if (!content.contains("<wi-exclude>", ignoreCase = true)) return content
        return content.replace(WI_EXCLUDE_REGEX, " ")
    }

    private fun buildSimulatedRoleplayPreview(
        project: UniverseProject,
        personaName: String,
        triggered: List<ActivatedEntryStep>,
        constants: List<STEntry>
    ): String {
        if (triggered.isEmpty() && constants.isEmpty()) {
            return "No Lorebook entries were triggered by this message. Try mentioning keywords like ${project.lorebook.entries.flatMap { it.key }.take(4).joinToString(", ") { "\"$it\"" }}."
        }
        val activeTitles = (triggered.map { it.entry.comment } + constants.map { it.comment }).take(4)
        val dynamicDirective = triggered.firstOrNull { it.entry.content.contains("will instantly") }?.entry?.content
        return buildString {
            appendLine("[Context Injected into $personaName: ${activeTitles.joinToString(" • ")}]")
            if (dynamicDirective != null) {
                appendLine("⚡ Active Directive Fired: $dynamicDirective")
            }
            append("*Drawing directly upon the active world state of ${project.name}, $personaName responds with full canonical awareness of ")
            append(triggered.joinToString(", ") { "'${it.matchedKeyword}'" }.ifBlank { "the foundational world laws" })
            append(".*")
        }
    }
}
