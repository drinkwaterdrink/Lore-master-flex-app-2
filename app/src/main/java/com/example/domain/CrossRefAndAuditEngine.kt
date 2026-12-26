package com.example.domain

import com.example.ai.GeminiLoreService
import com.example.model.CanonIssue
import com.example.model.CharacterCardV2
import com.example.model.CrossRefMention
import com.example.model.EntryTemplateType
import com.example.model.IssueCategory
import com.example.model.IssueSeverity
import com.example.model.LoreKeywordValidator
import com.example.model.STEntry
import com.example.model.UniverseProject

object CrossRefAndAuditEngine {

    private val WI_EXCLUDE_REGEX = Regex(
        """<wi-exclude>.*?</wi-exclude>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )

    fun stripWiExcludedBlocks(text: String): String {
        if (!text.contains("<wi-exclude>", ignoreCase = true)) return text
        return text.replace(WI_EXCLUDE_REGEX, " ")
    }

    private val PROPER_NOUN_REGEX = Regex("""\b(?:The\s+)?([A-Z][a-z]{3,}\s+[A-Z][a-z]{3,})\b""")
    private val PAREN_STRIP_REGEX = Regex("""\s*\([^)]*\)""")

    /**
     * Scans every Lorebook Entry and Character Card in the Universe to detect entity cross-references,
     * unlinked keyword opportunities, and uncreated proper-noun entities.
     * Uses precomputed lowercased text and zero-allocation word-boundary matching so 200+ entry
     * lorebooks run in milliseconds without Regex allocation spikes.
     */
    fun scanCrossReferences(project: UniverseProject): List<CrossRefMention> {
        val mentions = mutableListOf<CrossRefMention>()
        val entries = project.lorebook.entries.filterNot { it.isSectionDivider() }
        val cards = project.characterCards

        data class TargetNode(
            val idOrUid: String,
            val title: String,
            val type: String,
            val linkedUid: Int?,
            val searchTerms: List<Pair<String, String>> // original to lower
        )

        val targets = ArrayList<TargetNode>(entries.size + cards.size)
        val scannableByUid = HashMap<Int, String>(entries.size * 2)
        val scannableLowerByUid = HashMap<Int, String>(entries.size * 2)
        val knownExactLower = HashSet<String>(entries.size * 6)

        entries.forEach { entry ->
            val scannable = stripWiExcludedBlocks(entry.content)
            scannableByUid[entry.uid] = scannable
            scannableLowerByUid[entry.uid] = scannable.lowercase()

            val cleanTitle = entry.comment
                .substringBefore("—")
                .substringBefore(":")
                .replace("RULE:", "")
                .replace("EVENT:", "")
                .replace("TRIGGER:", "")
                .trim()
            knownExactLower.add(entry.comment.lowercase())
            if (cleanTitle.isNotEmpty()) knownExactLower.add(cleanTitle.lowercase())

            val terms = (listOf(cleanTitle) + entry.key)
                .map { it.trim() }
                .filter { it.length >= 4 && it.lowercase() !in LoreKeywordValidator.BROAD_KEYS }
                .distinctBy { it.lowercase() }
                .map { t ->
                    val low = t.lowercase()
                    knownExactLower.add(low)
                    t to low
                }
            if (terms.isNotEmpty()) {
                targets.add(TargetNode(entry.uid.toString(), entry.comment, "LORE_ENTRY", entry.uid, terms))
            }
        }

        cards.forEach { card ->
            val terms = listOf(card.name, card.factionAffiliation)
                .map { it.trim() }
                .filter { it.length >= 4 }
                .distinctBy { it.lowercase() }
                .map { it to it.lowercase() }
            if (terms.isNotEmpty()) {
                targets.add(TargetNode(card.id, "${card.name} (Card)", "CHARACTER_CARD", card.linkedLoreEntryUid, terms))
            }
        }

        val maxEntryMentions = 350

        // 1. Scan Lorebook Entries -> Targets (ignoring <wi-exclude> blocks)
        outer@ for (sourceEntry in entries) {
            val text = scannableByUid[sourceEntry.uid].orEmpty()
            val textLower = scannableLowerByUid[sourceEntry.uid].orEmpty()
            if (textLower.isEmpty()) continue
            val existingKeysLower = (sourceEntry.key + sourceEntry.keysecondary).mapTo(HashSet()) { it.lowercase() }

            for (target in targets) {
                if (target.type == "LORE_ENTRY" && target.linkedUid == sourceEntry.uid) continue
                if (target.type == "CHARACTER_CARD" && target.linkedUid == sourceEntry.uid) continue

                val matchedPair = target.searchTerms.firstOrNull { (_, lowerTerm) ->
                    containsWholePhraseLower(textLower, lowerTerm)
                }
                if (matchedPair != null) {
                    val (matchedTerm, matchedLower) = matchedPair
                    val isLinked = matchedLower in existingKeysLower ||
                        target.searchTerms.any { (_, low) -> low in existingKeysLower }
                    mentions.add(
                        CrossRefMention(
                            sourceTitle = sourceEntry.comment.ifBlank { "Entry #${sourceEntry.uid}" },
                            sourceType = "LORE_ENTRY",
                            sourceUidOrId = sourceEntry.uid.toString(),
                            targetTitle = target.title,
                            targetType = target.type,
                            targetUidOrId = target.idOrUid,
                            matchedPhrase = matchedTerm,
                            contextSnippet = extractSnippet(text, matchedTerm),
                            isKeywordAlreadyLinked = isLinked
                        )
                    )
                    if (mentions.size >= maxEntryMentions) break@outer
                }
            }
        }

        // 2. Scan Character Cards -> Lorebook Entries
        cards.forEach { card ->
            val combinedCardText = listOf(
                card.description,
                card.personality,
                card.scenario,
                card.firstMes,
                card.mesExample
            ).joinToString("\n")
            val combinedLower = combinedCardText.lowercase()

            entries.forEach { targetEntry ->
                if (card.linkedLoreEntryUid == targetEntry.uid) return@forEach
                val matchedTerm = targetEntry.key
                    .asSequence()
                    .map { it.trim() }
                    .filter { it.length >= 4 }
                    .firstOrNull { term -> containsWholePhraseLower(combinedLower, term.lowercase()) }
                if (matchedTerm != null) {
                    val isLinked = card.tags.any { it.equals(matchedTerm, ignoreCase = true) } ||
                        targetEntry.keysecondary.any { it.equals(card.name, ignoreCase = true) }
                    mentions.add(
                        CrossRefMention(
                            sourceTitle = "${card.name} (Character Card)",
                            sourceType = "CHARACTER_CARD",
                            sourceUidOrId = card.id,
                            targetTitle = targetEntry.comment,
                            targetType = "LORE_ENTRY",
                            targetUidOrId = targetEntry.uid.toString(),
                            matchedPhrase = matchedTerm,
                            contextSnippet = extractSnippet(combinedCardText, matchedTerm),
                            isKeywordAlreadyLinked = isLinked
                        )
                    )
                }
            }
        }

        // 3. Detect Named Entities that do not yet have their own dedicated Lorebook Entry
        val ignoredPhrases = setOf("Great Pendulum", "High Spire", "Sunken Ward", "Obsidian Synod", "Half Time", "Eclipse Bell", "Chrono Tithe")
        val seenMatchedPhrasesLower = mentions.mapTo(HashSet()) { it.matchedPhrase.lowercase() }
        var uncreatedCount = 0
        val maxUncreatedStubs = 60

        for (entry in entries) {
            if (uncreatedCount >= maxUncreatedStubs) break
            val scannableContent = scannableByUid[entry.uid].orEmpty()
            for (match in PROPER_NOUN_REGEX.findAll(scannableContent)) {
                if (uncreatedCount >= maxUncreatedStubs) break
                val candidate = match.groupValues[1].trim()
                val candidateLower = candidate.lowercase()
                if (candidate !in ignoredPhrases &&
                    candidateLower !in knownExactLower &&
                    candidateLower !in seenMatchedPhrasesLower
                ) {
                    seenMatchedPhrasesLower.add(candidateLower)
                    mentions.add(
                        CrossRefMention(
                            sourceTitle = entry.comment,
                            sourceType = "LORE_ENTRY",
                            sourceUidOrId = entry.uid.toString(),
                            targetTitle = "$candidate (Uncreated Lore Stub)",
                            targetType = "UNCREATED_ENTITY",
                            targetUidOrId = candidate,
                            matchedPhrase = candidate,
                            contextSnippet = extractSnippet(scannableContent, candidate),
                            isKeywordAlreadyLinked = false
                        )
                    )
                    uncreatedCount++
                }
            }
        }

        return mentions.sortedBy { it.isKeywordAlreadyLinked }
    }

    /**
     * Links a single CrossRefMention by adding the matched phrase to secondary keys or tags,
     * or spawning a new Lorebook stub entry if the target is an UNCREATED_ENTITY.
     */
    fun applyCrossRefMention(project: UniverseProject, mention: CrossRefMention): UniverseProject {
        val entries = project.lorebook.entries.toMutableList()
        val cards = project.characterCards.toMutableList()

        if (mention.targetType == "UNCREATED_ENTITY") {
            val nextUid = (entries.maxOfOrNull { it.uid } ?: 100) + 1
            val phrase = mention.matchedPhrase
            val smartNaming = project.forgeConfig.enableSmartNaming
            val namingStyle = project.forgeConfig.namingStyle
            val rawStub = STEntry(
                uid = nextUid,
                comment = "[Lore] $phrase — Stub",
                key = listOf(phrase, phrase.substringAfterLast(" ")).filter { it.length >= 3 }.distinct().ifEmpty { listOf(phrase) },
                keysecondary = listOf(mention.sourceTitle.substringBefore("—").trim()),
                content = "----\n[Entity: $phrase (Lore / Concept)]\n[ entity($phrase); origin(Referenced in ${mention.sourceTitle}); significance(Key figure, faction, or landmark within ${project.name}); details(${mention.contextSnippet}); ]",
                group = if (project.forgeConfig.enableInclusionGroups) "[Lore]" else "",
                position = 0,
                order = 115,
                preventRecursion = true,
                displayIndex = entries.size
            )
            val newStub = rawStub.copy(
                comment = rawStub.formatTitleWithTaxonomy(smartNaming, namingStyle)
            )
            entries.add(newStub)
            return project.copy(lorebook = project.lorebook.copy(entries = entries))
        }

        if (mention.sourceType == "LORE_ENTRY") {
            val uid = mention.sourceUidOrId.toIntOrNull()
            val idx = entries.indexOfFirst { it.uid == uid }
            if (idx >= 0) {
                val e = entries[idx]
                val updatedSecondary = (e.keysecondary + mention.matchedPhrase).distinct()
                entries[idx] = e.copy(keysecondary = updatedSecondary)
            }
        } else if (mention.sourceType == "CHARACTER_CARD") {
            val cIdx = cards.indexOfFirst { it.id == mention.sourceUidOrId }
            val targetUid = mention.targetUidOrId.toIntOrNull()
            val eIdx = entries.indexOfFirst { it.uid == targetUid }
            if (cIdx >= 0) {
                val c = cards[cIdx]
                cards[cIdx] = c.copy(tags = (c.tags + mention.matchedPhrase.lowercase()).distinct())
                if (eIdx >= 0) {
                    val e = entries[eIdx]
                    entries[eIdx] = e.copy(keysecondary = (e.keysecondary + c.name).distinct())
                }
            }
        }
        return project.copy(
            lorebook = project.lorebook.copy(entries = entries),
            characterCards = cards
        )
    }

    /**
     * Runs the Real-Time Canon Auditor (Lorebook Linter 2.0 + Cross-Card Consistency + Recursion Loop Detection + Smart Deep Audit).
     */
    fun runCanonAudit(project: UniverseProject): List<CanonIssue> {
        val issues = mutableListOf<CanonIssue>()
        val entries = project.lorebook.entries.filterNot { it.isSectionDivider() }
        val cards = project.characterCards

        // 1. Check Token Budget Overflow against effectiveTokenCeiling() (respects contextPercent & budgetCap)
        val constantTokens = entries.filter { it.constant && !it.disable }.sumOf { it.estimateTokens() }
        val effectiveBudget = project.lorebook.effectiveTokenCeiling()
        if (constantTokens > effectiveBudget * 0.65) {
            issues.add(
                CanonIssue(
                    severity = IssueSeverity.MAJOR,
                    category = IssueCategory.BUDGET_OVERFLOW,
                    targetTitle = "Lorebook Token Budget",
                    description = "Constant entries consume $constantTokens tokens (${(constantTokens * 100) / maxOf(1, effectiveBudget)}% of $effectiveBudget effective ceiling), leaving limited room for dynamic triggers.",
                    proposedFixSummary = "Increase Lorebook Token Budget to ${maxOf(3500, constantTokens * 2)} or convert non-essential constants to keyword-triggered entries.",
                    autoFixAction = "INCREASE_BUDGET"
                )
            )
        }

        // 2. Per-entry Heuristic & Structural Checks
        entries.forEach { entry ->
            if (entry.isSectionDivider()) return@forEach
            val title = entry.comment.ifBlank { "Entry #${entry.uid}" }
            val detectedType = entry.classifyType()

            if (entry.content.isBlank()) {
                issues.add(
                    CanonIssue(
                        severity = IssueSeverity.CRITICAL,
                        category = IssueCategory.TOO_SHORT,
                        targetTitle = title,
                        entryUid = entry.uid,
                        description = "Entry content is completely empty and will inject zero context.",
                        proposedFixSummary = "Synthesize structured bracketed lore for '$title'.",
                        autoFixAction = "EXPAND_CONTENT"
                    )
                )
            } else if (entry.content.length < 110) {
                issues.add(
                    CanonIssue(
                        severity = IssueSeverity.MINOR,
                        category = IssueCategory.TOO_SHORT,
                        targetTitle = title,
                        entryUid = entry.uid,
                        description = "Entry has sparse content (${entry.content.length} chars, ~${entry.estimateTokens()} tokens).",
                        proposedFixSummary = "Enrich '$title' with sensory hooks, faction ties, and bracketed attributes.",
                        autoFixAction = "EXPAND_CONTENT"
                    )
                )
            }

            if (!entry.constant && entry.key.isEmpty()) {
                issues.add(
                    CanonIssue(
                        severity = IssueSeverity.CRITICAL,
                        category = IssueCategory.NO_KEYWORDS,
                        targetTitle = title,
                        entryUid = entry.uid,
                        description = "Non-constant entry has no primary activation keywords and can never trigger.",
                        proposedFixSummary = "Extract high-signal activation keys from '$title' and its content.",
                        autoFixAction = "FIX_KEYWORDS"
                    )
                )
            }

            val broadKeys = LoreKeywordValidator.findBroadKeywords(entry.key)
            if (broadKeys.isNotEmpty()) {
                issues.add(
                    CanonIssue(
                        severity = IssueSeverity.MAJOR,
                        category = IssueCategory.BROAD_KEY,
                        targetTitle = title,
                        entryUid = entry.uid,
                        description = "Uses overly generic trigger keys (${broadKeys.joinToString(", ")}) that cause false-positive context pollution.",
                        proposedFixSummary = "Remove generic keys and replace with specific entity/domain keys.",
                        autoFixAction = "REMOVE_BROAD_KEYS"
                    )
                )
            }

            val trimmed = entry.content.trim()
            if (trimmed.isNotEmpty() && (trimmed.endsWith(",") || trimmed.endsWith("and") || trimmed.endsWith("the") || (trimmed.contains("[") && !trimmed.contains("]")))) {
                issues.add(
                    CanonIssue(
                        severity = IssueSeverity.CRITICAL,
                        category = IssueCategory.TRUNCATED,
                        targetTitle = title,
                        entryUid = entry.uid,
                        description = "Entry prose appears truncated or is missing a closing bracket ']'.",
                        proposedFixSummary = "Complete dangling sentence and close bracketed block.",
                        autoFixAction = "REPAIR_TRUNCATION"
                    )
                )
            }

            if (entry.isSectionDivider()) {
                return@forEach
            }

            if (!entry.hasFourDashDelimiter() && entry.content.isNotBlank()) {
                issues.add(
                    CanonIssue(
                        severity = IssueSeverity.MINOR,
                        category = IssueCategory.TOKEN_HYGIENE,
                        targetTitle = title,
                        entryUid = entry.uid,
                        description = "Missing '----' entry separator on line 1. Because Lumiverse and SillyTavern concatenate active entries with '\\n', a leading '----' provides a clean visual and semantic boundary between adjacent injected entries.",
                        proposedFixSummary = "Prepend '----' entry separator at the top of '$title'.",
                        autoFixAction = "INSERT_FOUR_DASH_DELIMITER"
                    )
                )
            }

            if (entry.isAnonymousEntry()) {
                val entityName = entry.extractCoreEntityName()
                val catLabel = entry.detectCategoryTag().label
                issues.add(
                    CanonIssue(
                        severity = IssueSeverity.MAJOR,
                        category = IssueCategory.ANONYMOUS_ENTRY,
                        targetTitle = title,
                        entryUid = entry.uid,
                        description = "Anonymous entry body: SillyTavern & Lumiverse do NOT send the entry title ('$title') to the LLM. The content starts without naming '$entityName', so the AI won't know who or what this lore describes!",
                        proposedFixSummary = "Auto-inject '[Entity: $entityName ($catLabel)]' immediately after '----'.",
                        autoFixAction = "AUTO_CONTEXTUALIZE_ENTITY"
                    )
                )
            }

            if (detectedType == EntryTemplateType.CHARACTER && entry.estimateTokens() > 320) {
                issues.add(
                    CanonIssue(
                        severity = IssueSeverity.MAJOR,
                        category = IssueCategory.OVERSIZED_NPC,
                        targetTitle = title,
                        entryUid = entry.uid,
                        description = "Oversized NPC entry (~${entry.estimateTokens()} tokens). Single bloated NPC entries waste context tokens on passing mentions and hallucinate physical presence.",
                        proposedFixSummary = "Split into 3-Part Character architecture (Identity ~50t, Presence ~200t with sticky 3, Secrets).",
                        autoFixAction = "SPLIT_NPC_3_PART"
                    )
                )
            }

            if (entry.estimateTokens() > 220 && !entry.excludeGreeting && !entry.constant) {
                issues.add(
                    CanonIssue(
                        severity = IssueSeverity.MINOR,
                        category = IssueCategory.GREETING_OVERFLOW,
                        targetTitle = title,
                        entryUid = entry.uid,
                        description = "Heavy entry (~${entry.estimateTokens()} tokens) without 'excludeGreeting' can bloat context on the initial greeting turn.",
                        proposedFixSummary = "Enable excludeGreeting = true to keep the opening greeting turn lean.",
                        autoFixAction = "ENABLE_EXCLUDE_GREETING"
                    )
                )
            }

            if (detectedType == EntryTemplateType.WORLD_RULE && entry.position != 4) {
                issues.add(
                    CanonIssue(
                        severity = IssueSeverity.MINOR,
                        category = IssueCategory.BAD_POSITION,
                        targetTitle = title,
                        entryUid = entry.uid,
                        description = "World Rule entry is set to Position ${entry.position} instead of Position 4 (Author Note depth).",
                        proposedFixSummary = "Move '$title' to Position 4, Order 290, Constant = true.",
                        autoFixAction = "FIX_POSITION"
                    )
                )
            }
        }

        // 3. Circular Recursion Detection (Entry A triggers Entry B AND Entry B triggers Entry A while neither prevents recursion)
        // Precompute scannable lowercased text and eligible keys once in O(N), then scan with zero-allocation matcher.
        val recursiveCandidates = entries.filter { !it.preventRecursion && !it.excludeRecursion }
        val recTextLower = recursiveCandidates.map { stripWiExcludedBlocks(it.content).lowercase() }
        val recKeysLower = recursiveCandidates.map { entry ->
            entry.key.map { it.trim().lowercase() }.filter { it.length >= 4 }.distinct()
        }
        var circularCount = 0
        for (i in recursiveCandidates.indices) {
            if (circularCount >= 60) break
            val a = recursiveCandidates[i]
            val aText = recTextLower[i]
            val aKeys = recKeysLower[i]
            if (aText.isEmpty() || aKeys.isEmpty()) continue
            for (j in i + 1 until recursiveCandidates.size) {
                if (circularCount >= 60) break
                val b = recursiveCandidates[j]
                val bText = recTextLower[j]
                val bKeys = recKeysLower[j]
                if (bText.isEmpty() || bKeys.isEmpty()) continue
                val aMentionsB = bKeys.any { k -> containsWholePhraseLower(aText, k) }
                if (aMentionsB) {
                    val bMentionsA = aKeys.any { k -> containsWholePhraseLower(bText, k) }
                    if (bMentionsA) {
                        issues.add(
                            CanonIssue(
                                severity = IssueSeverity.MAJOR,
                                category = IssueCategory.CIRCULAR_RECURSION,
                                targetTitle = "${a.comment} ↔ ${b.comment}",
                                entryUid = b.uid,
                                description = "Mutual recursion loop: '${a.comment}' and '${b.comment}' trigger each other's keywords with preventRecursion disabled.",
                                proposedFixSummary = "Enable preventRecursion = true on '${b.comment}' to break the cycle.",
                                autoFixAction = "BREAK_RECURSION_LOOP"
                            )
                        )
                        circularCount++
                    }
                }
            }
        }

        // 4. Character Card <-> Lorebook Desync & Canon Contradiction Audit
        cards.forEach { card ->
            val linkedEntry = entries.find { it.uid == card.linkedLoreEntryUid }
                ?: entries.find { it.comment.contains(card.name, ignoreCase = true) }

            if (linkedEntry == null) {
                issues.add(
                    CanonIssue(
                        severity = IssueSeverity.MAJOR,
                        category = IssueCategory.CARD_LORE_MISMATCH,
                        targetTitle = "${card.name} (Character Card)",
                        cardId = card.id,
                        description = "Character Card '${card.name}' has no corresponding Lorebook Entry, so other characters won't recognize them in shared scenes.",
                        proposedFixSummary = "Generate and link a synchronized CHARACTER Lorebook Entry for '${card.name}'.",
                        autoFixAction = "SYNC_CARD_TO_LORE"
                    )
                )
            } else if (card.linkedLoreEntryUid != linkedEntry.uid) {
                issues.add(
                    CanonIssue(
                        severity = IssueSeverity.MINOR,
                        category = IssueCategory.CARD_LORE_MISMATCH,
                        targetTitle = "${card.name} ↔ ${linkedEntry.comment}",
                        cardId = card.id,
                        entryUid = linkedEntry.uid,
                        description = "Character Card '${card.name}' matches Lorebook Entry #${linkedEntry.uid} by name, but their bidirectional link ID is not bound.",
                        proposedFixSummary = "Bind Character Card '${card.name}' to Lorebook Entry #${linkedEntry.uid}.",
                        autoFixAction = "SYNC_CARD_TO_LORE"
                    )
                )
            }
        }

        // 5. Semantic Rule Contradiction Check (e.g., Resurrection / Forbidden Terms against World Rules)
        val worldRules = entries.filter { it.classifyType() == EntryTemplateType.WORLD_RULE }
        val forbidsResurrection = worldRules.any { it.content.contains("no resurrection", ignoreCase = true) } ||
            project.wizardState.hardRules.contains("no resurrection", ignoreCase = true)

        if (forbidsResurrection) {
            entries.filter { it.classifyType() != EntryTemplateType.WORLD_RULE }.forEach { entry ->
                if (entry.content.contains("resurrected", ignoreCase = true) || entry.content.contains("brought back from the dead", ignoreCase = true)) {
                    issues.add(
                        CanonIssue(
                            severity = IssueSeverity.CRITICAL,
                            category = IssueCategory.CONTRADICTION,
                            targetTitle = entry.comment,
                            entryUid = entry.uid,
                            description = "Contradicts World Rule ('No resurrection magic exists'): entry mentions resurrection.",
                            proposedFixSummary = "Reframe as memory-echo preservation or near-death chronal stasis to respect canon law.",
                            autoFixAction = "RESOLVE_CONTRADICTION"
                        )
                    )
                }
            }
        }

        // 6. Merge Smart Deep Audit checks (Miscategorized [NPC] tags, Redundant/Duplicate entries, Parenthetical keys)
        val smartDeepIssues = GeminiLoreService.synthesizeSmartDeepAuditIssues(project)
        smartDeepIssues.forEach { deepIssue ->
            val alreadyExists = issues.any {
                it.category == deepIssue.category &&
                    it.entryUid == deepIssue.entryUid &&
                    it.secondaryEntryUid == deepIssue.secondaryEntryUid &&
                    it.autoFixAction == deepIssue.autoFixAction
            }
            if (!alreadyExists) {
                issues.add(deepIssue)
            }
        }

        return issues.sortedBy { it.severity.ordinal }
    }

    /**
     * Applies a one-tap repair for any CanonIssue.
     */
    fun repairCanonIssue(project: UniverseProject, issue: CanonIssue): UniverseProject {
        val entries = project.lorebook.entries.toMutableList()
        val cards = project.characterCards.toMutableList()

        when (issue.autoFixAction) {
            "INCREASE_BUDGET" -> {
                val constantTokens = entries.filter { it.constant && !it.disable }.sumOf { it.estimateTokens() }
                val newBudget = maxOf(3500, constantTokens * 2)
                return project.copy(
                    lorebook = project.lorebook.copy(
                        tokenBudget = newBudget,
                        settings = project.lorebook.settings.copy(tokenBudget = newBudget)
                    )
                )
            }
            "EXPAND_CONTENT" -> {
                val idx = entries.indexOfFirst { it.uid == issue.entryUid }
                if (idx >= 0) {
                    val e = entries[idx]
                    val type = e.classifyType()
                    val expanded = if (e.content.isBlank()) {
                        "----\n[Entity: ${e.extractCoreEntityName()} (${e.detectCategoryTag().label})]\n[ title(${e.comment}); category(${type.label}); atmosphere(Grounded in ${project.name}'s ${project.tone} tone); significance(Interconnected pillar of ${project.genre}); hooks(Triggers cross-referenced tension when ${e.key.firstOrNull() ?: e.comment} enters the scene); ]"
                    } else {
                        "${e.content.trim().removeSuffix("]")} ; narrative_hook(Directly impacts ${project.name}'s central conflict and cross-links with active factions); ]"
                    }
                    entries[idx] = e.copy(content = expanded)
                }
            }
            "FIX_KEYWORDS" -> {
                val idx = entries.indexOfFirst { it.uid == issue.entryUid }
                if (idx >= 0) {
                    val e = entries[idx]
                    val extracted = e.stripTaxonomyPrefix()
                        .split("—", "-", ":", "(", ")", ">", "/")
                        .map { it.trim() }
                        .filter { it.length >= 3 && it.lowercase() !in LoreKeywordValidator.BROAD_KEYS }
                        .ifEmpty { listOf("lore_${e.uid}") }
                    entries[idx] = e.copy(key = extracted.distinct())
                }
            }
            "REMOVE_BROAD_KEYS" -> {
                val idx = entries.indexOfFirst { it.uid == issue.entryUid }
                if (idx >= 0) {
                    val e = entries[idx]
                    val filtered = e.key.filter { it.trim().lowercase() !in LoreKeywordValidator.BROAD_KEYS && it.trim().length > 2 }
                        .ifEmpty { listOf(e.extractCoreEntityName().ifBlank { "entry_${e.uid}" }) }
                    entries[idx] = e.copy(key = filtered)
                }
            }
            "REPAIR_AI_KEYWORDS" -> {
                val idx = entries.indexOfFirst { it.uid == issue.entryUid }
                if (idx >= 0) {
                    val e = entries[idx]
                    val cleanedPrimary = issue.proposedPrimaryKeys.ifEmpty {
                        e.key.map { k -> k.replace(Regex("""\s*\([^)]*\)"""), "").trim() }
                            .filter { it.length >= 3 && it.lowercase() !in LoreKeywordValidator.BROAD_KEYS }
                            .distinct()
                    }.ifEmpty { listOf(e.extractCoreEntityName().ifBlank { "entry_${e.uid}" }) }
                    val cleanedSecondary = issue.proposedSecondaryKeys.ifEmpty { e.keysecondary }
                    entries[idx] = e.copy(
                        key = cleanedPrimary,
                        keysecondary = cleanedSecondary
                    )
                }
            }
            "FIX_MODULE_TAG_GROUP" -> {
                val idx = entries.indexOfFirst { it.uid == issue.entryUid }
                if (idx >= 0) {
                    val e = entries[idx]
                    entries[idx] = e.copy(
                        comment = issue.proposedTitle.orEmpty().ifBlank { e.comment },
                        group = issue.proposedGroup.orEmpty().ifBlank { e.group },
                        content = issue.proposedContent.orEmpty().ifBlank { e.content }
                    )
                }
            }
            "MERGE_REDUNDANT_ENTRIES" -> {
                val idxA = entries.indexOfFirst { it.uid == issue.entryUid }
                val idxB = entries.indexOfFirst { it.uid == issue.secondaryEntryUid }
                if (idxA >= 0) {
                    val a = entries[idxA]
                    val b = if (idxB >= 0) entries[idxB] else null
                    val mergedKeys = issue.proposedPrimaryKeys.ifEmpty {
                        (a.key + b?.key.orEmpty())
                            .map { it.replace(Regex("""\s*\([^)]*\)"""), "").trim() }
                            .filter { it.isNotEmpty() }
                            .distinctBy { it.lowercase() }
                    }
                    val mergedSecondary = issue.proposedSecondaryKeys.ifEmpty {
                        (a.keysecondary + b?.keysecondary.orEmpty())
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }
                            .distinctBy { it.lowercase() }
                    }
                    val mergedContent = issue.proposedContent.orEmpty().ifBlank {
                        if (b != null && !a.content.contains(b.content.take(40))) {
                            val bBody = b.content.lines()
                                .filterNot { it.trim() == "----" || it.trim().startsWith("[Entity:", ignoreCase = true) }
                                .joinToString("\n")
                                .trim()
                            if (bBody.isNotBlank()) "${a.content.trim()}\n\n[Merged Canon Details from ${b.comment}]:\n$bBody" else a.content
                        } else {
                            a.content
                        }
                    }
                    entries[idxA] = a.copy(
                        comment = issue.proposedTitle.orEmpty().ifBlank { a.comment },
                        group = issue.proposedGroup.orEmpty().ifBlank { a.group },
                        key = mergedKeys,
                        keysecondary = mergedSecondary,
                        content = mergedContent
                    )
                    if (idxB >= 0 && idxB != idxA) {
                        entries.removeAt(idxB)
                    }
                }
            }
            "DELETE_REDUNDANT_ENTRY" -> {
                val targetRemoveUid = issue.secondaryEntryUid ?: issue.entryUid
                if (targetRemoveUid != null) {
                    entries.removeAll { it.uid == targetRemoveUid }
                }
            }
            "REPAIR_TRUNCATION" -> {
                val idx = entries.indexOfFirst { it.uid == issue.entryUid }
                if (idx >= 0) {
                    val e = entries[idx]
                    var fixed = e.content.trim().trimEnd(',', ';')
                    if (fixed.endsWith("and") || fixed.endsWith("the")) {
                        fixed = "$fixed canonical forces of ${project.name}."
                    }
                    if (fixed.contains("[") && !fixed.endsWith("]")) {
                        fixed = "$fixed; ]"
                    }
                    entries[idx] = e.copy(content = fixed)
                }
            }
            "FIX_POSITION" -> {
                val idx = entries.indexOfFirst { it.uid == issue.entryUid }
                if (idx >= 0) {
                    val e = entries[idx]
                    entries[idx] = e.applyTemplateDefaults(e.classifyType())
                }
            }
            "BREAK_RECURSION_LOOP" -> {
                val idx = entries.indexOfFirst { it.uid == issue.entryUid }
                if (idx >= 0) {
                    entries[idx] = entries[idx].copy(preventRecursion = true)
                }
            }
            "SYNC_CARD_TO_LORE" -> {
                val cIdx = cards.indexOfFirst { it.id == issue.cardId }
                if (cIdx >= 0) {
                    val card = cards[cIdx]
                    val existingIdx = entries.indexOfFirst { it.uid == card.linkedLoreEntryUid || it.comment.contains(card.name, ignoreCase = true) }
                    if (existingIdx >= 0) {
                        val existing = entries[existingIdx]
                        entries[existingIdx] = card.toLoreEntry(existing.uid, existing)
                        cards[cIdx] = card.copy(linkedLoreEntryUid = existing.uid)
                    } else {
                        val newUid = (entries.maxOfOrNull { it.uid } ?: 100) + 1
                        val newEntry = card.toLoreEntry(newUid).copy(displayIndex = entries.size)
                        entries.add(newEntry)
                        cards[cIdx] = card.copy(linkedLoreEntryUid = newUid)
                    }
                }
            }
            "RESOLVE_CONTRADICTION" -> {
                val idx = entries.indexOfFirst { it.uid == issue.entryUid }
                if (idx >= 0) {
                    val e = entries[idx]
                    val patched = issue.proposedContent.orEmpty().ifBlank {
                        e.content
                            .replace(Regex("resurrected", RegexOption.IGNORE_CASE), "preserved as a chronal memory-echo")
                            .replace(Regex("brought back from the dead", RegexOption.IGNORE_CASE), "sustained in half-time stasis")
                    }
                    entries[idx] = e.copy(
                        comment = issue.proposedTitle.orEmpty().ifBlank { e.comment },
                        content = patched
                    )
                }
            }
            "INSERT_FOUR_DASH_DELIMITER" -> {
                val idx = entries.indexOfFirst { it.uid == issue.entryUid }
                if (idx >= 0) {
                    val e = entries[idx]
                    val fixed = if (e.content.trimStart().startsWith("----")) e.content else "----\n${e.content.trimStart()}"
                    entries[idx] = e.copy(content = fixed)
                }
            }
            "AUTO_CONTEXTUALIZE_ENTITY" -> {
                val idx = entries.indexOfFirst { it.uid == issue.entryUid }
                if (idx >= 0) {
                    val e = entries[idx]
                    entries[idx] = e.copy(content = e.autoContextualizeContent())
                }
            }
            "ENABLE_EXCLUDE_GREETING" -> {
                val idx = entries.indexOfFirst { it.uid == issue.entryUid }
                if (idx >= 0) {
                    entries[idx] = entries[idx].copy(excludeGreeting = true)
                }
            }
            "SPLIT_NPC_3_PART" -> {
                val idx = entries.indexOfFirst { it.uid == issue.entryUid }
                if (idx >= 0) {
                    val original = entries[idx]
                    val npcName = original.extractCoreEntityName().ifBlank { "NPC" }
                    val smartNaming = project.forgeConfig.enableSmartNaming
                    val style = project.forgeConfig.namingStyle

                    // Part 1: Identity stub (~50 tokens)
                    val part1Raw = original.copy(
                        comment = "[NPC] $npcName — 1. Identity",
                        key = listOf(npcName),
                        keysecondary = emptyList(),
                        content = "----\n[Entity: $npcName (Character — Identity)]\nName: $npcName\nType: Character Identity Stub\nOverview: Canonical persona in ${project.name}. Recognized by name across scenes without forcing physical room presence.",
                        position = 1,
                        order = 38,
                        sticky = 0,
                        group = if (project.forgeConfig.enableInclusionGroups) original.group else "",
                        preventRecursion = true
                    )
                    entries[idx] = part1Raw.copy(
                        comment = part1Raw.formatTitleWithTaxonomy(smartNaming, style)
                    )

                    var maxUid = entries.maxOfOrNull { it.uid } ?: 100

                    // Part 2: Presence (~200 tokens) with sticky: 3 on action keys
                    val part2Raw = STEntry(
                        uid = ++maxUid,
                        comment = "[NPC] $npcName — 2. Presence & Voice",
                        key = listOf("$npcName says", "$npcName looks", "$npcName walks", "$npcName enters", "$npcName stands"),
                        keysecondary = emptyList(),
                        content = "----\n[Entity: $npcName (Character — Presence & Voice)]\nName: $npcName (Active Physical Presence)\nDefinition: Sensory cues, voice cadence, and demeanor when physically in the room.\nSensory Anchors: Distinct posture, signature vocal habits, and responsive expressions.\nAtmosphere: Active scene participant.",
                        position = 1,
                        order = 75,
                        sticky = 3,
                        preventRecursion = true,
                        group = "",
                        displayIndex = entries.size
                    )
                    entries.add(part2Raw.copy(comment = part2Raw.formatTitleWithTaxonomy(smartNaming, style)))

                    // Part 3: Secrets / Deep Lore with selective logic
                    val part3Raw = STEntry(
                        uid = ++maxUid,
                        comment = "[NPC] $npcName — 3. Secrets",
                        key = listOf(npcName),
                        keysecondary = listOf("secret", "truth", "past", "betrayal", "hidden", "lore"),
                        selective = true,
                        selectiveLogic = 2, // AND ANY
                        content = "----\n[Entity: $npcName (Character — Secrets)]\nName: $npcName (Hidden Agendas & Lore)\nDefinition: Concealed motives, vulnerabilities, and classified backstory revelations.\nActivation Rule: Only surfaces when $npcName is actively interrogated or paired with conspiratorial topics.",
                        position = 1,
                        order = 85,
                        sticky = 0,
                        preventRecursion = true,
                        group = "",
                        displayIndex = entries.size
                    )
                    entries.add(part3Raw.copy(comment = part3Raw.formatTitleWithTaxonomy(smartNaming, style)))
                }
            }
        }

        return project.copy(
            lorebook = project.lorebook.copy(entries = entries),
            characterCards = cards
        )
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

    private fun extractSnippet(text: String, term: String): String {
        val idx = text.indexOf(term, ignoreCase = true)
        if (idx < 0) return text.take(100)
        val start = maxOf(0, idx - 36)
        val end = minOf(text.length, idx + term.length + 54)
        val prefix = if (start > 0) "…" else ""
        val suffix = if (end < text.length) "…" else ""
        return "$prefix${text.substring(start, end).replace("\n", " ").trim()}$suffix"
    }

    /**
     * Computes a human-readable Before vs After diff preview for any CanonIssue so the user
     * can inspect the entry and see the exact fields/content that will change before applying.
     */
    fun buildIssueDiffPreview(project: UniverseProject, issue: CanonIssue): Pair<String, String> {
        val repairedProject = repairCanonIssue(project, issue)
        if (issue.entryUid != null) {
            val beforeEntry = project.lorebook.entries.find { it.uid == issue.entryUid }
            val secondaryBefore = issue.secondaryEntryUid?.let { secUid ->
                project.lorebook.entries.find { it.uid == secUid }
            }
            val afterEntry = repairedProject.lorebook.entries.find { it.uid == issue.entryUid }
            val secondaryAfter = issue.secondaryEntryUid?.let { secUid ->
                repairedProject.lorebook.entries.find { it.uid == secUid }
            }
            if (beforeEntry != null) {
                val spawnedExtras = repairedProject.lorebook.entries.size - project.lorebook.entries.size
                val beforeText = buildString {
                    append(formatEntrySnapshotForDiff(beforeEntry))
                    if (secondaryBefore != null) {
                        appendLine("\n\n--- DUPLICATE / PAIRED ENTRY (#${secondaryBefore.uid}) ---")
                        append(formatEntrySnapshotForDiff(secondaryBefore))
                    }
                }
                val afterText = buildString {
                    if (afterEntry != null) {
                        append(formatEntrySnapshotForDiff(afterEntry))
                    } else {
                        appendLine("[Entry #${beforeEntry.uid} ('${beforeEntry.comment}') Removed]")
                    }
                    if (secondaryBefore != null && secondaryAfter == null) {
                        appendLine("\n\n✓ REDUNDANT ENTRY REMOVED: #${secondaryBefore.uid} ('${secondaryBefore.comment}') merged into #${beforeEntry.uid} and deleted.")
                    }
                    if (spawnedExtras > 0) {
                        val added = repairedProject.lorebook.entries.takeLast(spawnedExtras)
                        appendLine("\n\n+ SPAWNED COMPANION ENTRIES (${added.size}):")
                        added.forEach { extra ->
                            appendLine("• ${extra.comment} [Keys: ${extra.key.joinToString(", ")} | Order: ${extra.order} | Sticky: ${extra.sticky}]")
                        }
                    }
                }
                return beforeText to afterText
            }
        }
        if (issue.cardId != null) {
            val beforeCard = project.characterCards.find { it.id == issue.cardId }
            val afterCard = repairedProject.characterCards.find { it.id == issue.cardId }
            if (beforeCard != null && afterCard != null) {
                val beforeStr = "Card: ${beforeCard.name}\nLinked Lorebook Entry UID: ${beforeCard.linkedLoreEntryUid ?: "None (Unlinked)"}"
                val linkedEntry = repairedProject.lorebook.entries.find { it.uid == afterCard.linkedLoreEntryUid }
                val afterStr = "Card: ${afterCard.name}\nLinked Lorebook Entry UID: #${afterCard.linkedLoreEntryUid} (${linkedEntry?.comment.orEmpty()})\n\n${linkedEntry?.let { formatEntrySnapshotForDiff(it) }.orEmpty()}"
                return beforeStr to afterStr
            }
        }
        val beforeBudget = "Lorebook Token Budget: ${project.lorebook.tokenBudget} tokens"
        val afterBudget = "Lorebook Token Budget: ${repairedProject.lorebook.tokenBudget} tokens"
        return beforeBudget to afterBudget
    }

    /**
     * Computes a human-readable Before vs After diff preview for a Cross-Reference link or stub creation.
     */
    fun buildCrossRefDiffPreview(project: UniverseProject, mention: CrossRefMention): Pair<String, String> {
        val afterProject = applyCrossRefMention(project, mention)
        if (mention.targetType == "UNCREATED_ENTITY") {
            val addedEntry = afterProject.lorebook.entries.lastOrNull()
            val beforeStr = "Source Mention in '${mention.sourceTitle}':\n\"${mention.contextSnippet}\"\n\nTarget Entity '${mention.matchedPhrase}':\n(Does not exist in Lorebook yet)"
            val afterStr = if (addedEntry != null) {
                "Creates New Lorebook Stub Entry:\n${formatEntrySnapshotForDiff(addedEntry)}"
            } else {
                "Creates new Lorebook entry for '${mention.matchedPhrase}'"
            }
            return beforeStr to afterStr
        }
        val beforeTarget = project.lorebook.entries.find { it.uid.toString() == mention.targetUidOrId }
        val afterTarget = afterProject.lorebook.entries.find { it.uid.toString() == mention.targetUidOrId }
        if (beforeTarget != null && afterTarget != null) {
            return formatEntrySnapshotForDiff(beforeTarget) to formatEntrySnapshotForDiff(afterTarget)
        }
        return "Target: ${mention.targetTitle}\nSecondary Keys: (unlinked)" to
            "Target: ${mention.targetTitle}\nSecondary Keys: + '${mention.sourceTitle.substringBefore("—").trim()}'"
    }

    fun formatEntrySnapshotForDiff(entry: STEntry): String {
        return buildString {
            appendLine("Title: ${entry.comment} (#${entry.uid})")
            appendLine("Module Group: ${entry.group.ifBlank { "(none)" }}")
            appendLine("Primary Keys: ${entry.key.joinToString(", ").ifBlank { "(none)" }}")
            if (entry.keysecondary.isNotEmpty() || entry.selective) {
                appendLine("Secondary Keys: ${entry.keysecondary.joinToString(", ").ifBlank { "(none)" }} (Selective=${entry.selective}, Logic=${entry.selectiveLogic})")
            }
            appendLine("Flags: Constant=${entry.constant} | Order=${entry.order} | Pos=${entry.position} (@D${entry.depth}) | Sticky=${entry.sticky} | NoRecursion=${entry.preventRecursion} | ExcludeGreeting=${entry.excludeGreeting}")
            appendLine("Content (~${entry.estimateTokens()}t):")
            append(entry.content.ifBlank { "(empty)" })
        }
    }

    /**
     * Plain-English educational explanation of WHY a CanonIssue is flagged and WHAT the fix does.
     */
    fun explainCanonIssueRationale(issue: CanonIssue): String {
        return when (issue.category) {
            IssueCategory.CONTRADICTION ->
                "Why this is suggested: Two entries or a World Rule and an entry state conflicting facts (e.g., opposing magic rules, timeline dates, or faction/NPC statuses). When both inject into the prompt, the LLM becomes confused and hallucinates inconsistent canon.\n\nWhat Resolve Contradiction does: Reconciles the entry prose so it aligns cleanly with your established Hard Rules and world canon."

            IssueCategory.REDUNDANT_ENTRY ->
                "Why this is suggested: Two entries cover the same entity, rule, or topic (or share overlapping primary trigger keys). When a player mentions that keyword, both entries fire at once—wasting double the context tokens and repeating lore.\n\nWhat Merge / Delete does: 'Merge Entries' combines their unique lore and trigger keys into the primary entry and deletes the duplicate; 'Delete Duplicate' removes the redundant entry outright."

            IssueCategory.MISCATEGORIZED_TAG ->
                "Why this is suggested: The entry's bracketed module prefix (such as '[NPC]') or its Inclusion Group does not match what the entity actually is (for example, a Location, Door, Spell, Faction, or World Rule labeled as '[NPC]'), or its '[Entity: ...]' header is out of sync.\n\nWhat Fix Module Tag & Group does: Updates the title prefix, Inclusion Group, and '[Entity: ...]' header to the exact module tag ('[Locations]', '[Magic]', '[Factions]', '[Rules]', '[Items]', '[Lore]', or '[NPC]')."

            IssueCategory.TOKEN_HYGIENE ->
                "Why this is suggested: When multiple Lorebook entries trigger on the same turn, SillyTavern and Lumiverse stack their text bodies directly on top of each other in the prompt. Without a hard separator line, the AI can suffer from 'Prompt Bleeding'—accidentally blending facts from Entry A into Entry B.\n\nWhat the '----' Delimiter Fix does: Prepends a four-dash separator ('----') on Line 1 of the entry so the LLM clearly sees where the previous lore block ends and this entry begins."

            IssueCategory.ANONYMOUS_ENTRY ->
                "Why this is suggested: SillyTavern and Lumiverse NEVER send the entry's Title ('comment' field) to the AI—the Title is only for your eyes in the editor! If the entry's text body starts with pronouns ('He is a guard...') or generic attributes without naming the subject, the AI receives floating text and has no idea WHO or WHAT it describes.\n\nWhat Auto-Contextualize does: Injects a self-identifying header ('[Entity: Name (Category)]') right at the top of the entry content so the LLM always knows whose lore it is reading."

            IssueCategory.OVERSIZED_NPC ->
                "Why this is suggested: Putting a character's entire biography, physical appearance, voice habits, and deep secrets into a single 350+ token entry causes two problems: (1) any passing mention of their name wastes hundreds of tokens, and (2) injecting their physical habits when they aren't even in the room tricks the AI into hallucinating that they suddenly walked into the scene.\n\nWhat 3-Part NPC Split does: Splits the character into (1) a lightweight ~50t Identity Stub (triggers on name), (2) a ~200t Presence & Voice entry (triggers only on physical action verbs with Sticky=3 turns), and (3) a Secrets entry gated behind Selective Logic."

            IssueCategory.GREETING_OVERFLOW ->
                "Why this is suggested: Long lore entries (>220 tokens) can accidentally trigger on words inside the Character Card's opening greeting on Turn 1, flooding the prompt before the user has even typed a single message.\n\nWhat Enable excludeGreeting does: Sets 'excludeGreeting = true' so the scanner ignores the character's opening greeting text on Turn 0 and only triggers this entry when the user or subsequent dialogue mentions its keywords."

            IssueCategory.BROAD_KEY ->
                "Why this is suggested: Common English words (like 'man', 'room', 'city', 'magic', 'day') or keys with parenthetical disambiguations (like 'Arthur (King)') either fire constantly when irrelevant or fail to match natural chat dialogue.\n\nWhat Repair Keys does: Strips out overly generic words and parenthetical notes while preserving specific proper nouns and domain keywords."

            IssueCategory.NO_KEYWORDS ->
                "Why this is suggested: A conditional (non-Constant) entry with zero primary keywords can never be triggered by the scanner during chat, making it dead weight in your Lorebook.\n\nWhat Extract Keywords does: Automatically extracts specific entity names and nouns from the entry's title to serve as primary trigger keys."

            IssueCategory.CIRCULAR_RECURSION ->
                "Why this is suggested: Entry A's text contains Entry B's keyword, and Entry B's text contains Entry A's keyword. During recursive scanning, triggering either one forces the other to fire in a mutual loop.\n\nWhat Break Recursion Loop does: Enables 'preventRecursion = true' on the secondary entry so it can still be triggered when mentioned, but won't re-trigger parent entries."

            IssueCategory.BUDGET_OVERFLOW ->
                "Why this is suggested: Constant ('🔵 Always-On') entries are injected on every single turn. When Constant entries alone eat more than 65% of your Per-Turn Token Budget, there is very little room left for keyword-triggered entries to activate during chat.\n\nWhat Increase Budget does: Raises the Per-Turn Active Trigger Budget so both Constant entries and dynamically triggered entries fit comfortably."

            IssueCategory.CARD_LORE_MISMATCH ->
                "Why this is suggested: When a Character Card exists in a multi-character universe without a matching Lorebook entry, other characters won't know who they are when their name comes up.\n\nWhat Sync Card to Lore does: Creates or links a synchronized [NPC] Lorebook entry bound to the Character Card."

            IssueCategory.BAD_POSITION ->
                "Why this is suggested: Core World Rules and System Directives work best at Position 4 (In-Chat @Depth 2–4, near the latest messages) where the LLM pays the highest attention.\n\nWhat Fix Position does: Moves the World Rule entry to Position 4 with high priority order."

            else ->
                "Why this is suggested: Ensures the entry conforms to Lumiverse & SillyTavern V2/V3 formatting standards so it triggers reliably without wasting context tokens."
        }
    }

    /**
     * Plain-English educational explanation of Cross-Reference Link vs Spawn Stub actions.
     */
    fun explainCrossRefRationale(mention: CrossRefMention): String {
        return if (mention.targetType == "UNCREATED_ENTITY") {
            "What '+ Create Stub' (Spawn Stub) does:\n" +
                "The scanner noticed that '${mention.sourceTitle}' mentions a capitalized proper noun ('${mention.matchedPhrase}') in its story text, but your Lorebook doesn't have an entry for '${mention.matchedPhrase}' yet!\n\n" +
                "Clicking '+ Create Stub' spawns a ready-to-edit starter Lorebook entry for '${mention.matchedPhrase}' (complete with '----' delimiter, '[Entity: ...]' header, primary trigger key '${mention.matchedPhrase}', and the context snippet where it was mentioned) so you can flesh it out later without losing track of worldbuilding names."
        } else {
            "What '+ Add Trigger Key' (Cross-Link) does:\n" +
                "'${mention.sourceTitle}' mentions '${mention.targetTitle}' ('${mention.matchedPhrase}') inside its prose. Adding '${mention.sourceTitle.substringBefore("—").trim()}' to secondary trigger keys connects the two entries so related lore surfaces together when relevant."
        }
    }
}

