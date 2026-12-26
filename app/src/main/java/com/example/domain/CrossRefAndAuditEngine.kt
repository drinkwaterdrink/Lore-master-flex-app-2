package com.example.domain

import com.example.ai.GeminiLoreService
import com.example.model.AuditBookHealthSummary
import com.example.model.AuditFixSafety
import com.example.model.AuditImpactTier
import com.example.model.AuditOptions
import com.example.model.AuditRuntimeProfile
import com.example.model.AuditSubgroup
import com.example.model.BookSettingRecommendation
import com.example.model.CanonIssue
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

    private val CATEGORY_LIKE_GROUP_NAMES = setOf(
        "npc", "npcs", "character", "characters", "cast", "char",
        "location", "locations", "loc", "places", "atlas", "world",
        "faction", "factions", "fac", "orders", "guilds",
        "lore", "history", "concepts", "culture", "society",
        "item", "items", "artifacts", "gear", "weapons",
        "rule", "rules", "sys", "system", "systems", "law", "laws",
        "magic", "spells", "rituals", "secrets", "speech", "lexicon",
        "flora", "fauna", "flora/fauna", "hazards", "dynamics", "events", "foundation"
    )

    private val INTENTIONAL_GROUP_SUFFIXES = listOf(
        "_state", "_deck", "_pool", "_mode", "_phase", "_mood", "_outfit", "_weather", "_encounter"
    )

    private val ACRONYM_REGEX = Regex("""^[A-Z0-9]{2,5}$""")

    /**
     * Scans every Lorebook Entry and Character Card in the Universe to detect entity cross-references,
     * unlinked keyword opportunities, and uncreated proper-noun entities.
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
            val searchTerms: List<Pair<String, String>>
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
     * or spawning a clean new Lorebook stub entry (never polluting `group` with category labels).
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
                comment = "[Lore] $phrase",
                key = listOf(phrase, phrase.substringAfterLast(" "))
                    .filter { it.length >= 3 && it.lowercase() !in LoreKeywordValidator.BROAD_KEYS }
                    .distinct()
                    .ifEmpty { listOf(phrase) },
                keysecondary = emptyList(),
                content = "$phrase — Referenced in ${mention.sourceTitle}: ${mention.contextSnippet}",
                group = "", // Never assign a category tag to SillyTavern's mutually exclusive Inclusion Group
                folder = "05. World Lore & History",
                position = 0,
                order = 100,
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
     * Evaluates book-level SillyTavern / Lumiverse settings against research-backed optimal defaults.
     */
    fun evaluateBookHealth(
        project: UniverseProject,
        options: AuditOptions = AuditOptions()
    ): AuditBookHealthSummary {
        val entries = project.lorebook.entries.filter { !it.isSectionDivider() && !it.disable }
        val constantTokens = entries.filter { it.constant }.sumOf { it.estimateTokens() }
        val totalArchiveTokens = entries.sumOf { it.estimateTokens() }
        val effectiveBudget = project.lorebook.effectiveTokenCeiling().coerceAtLeast(1)
        val constantPercent = (constantTokens * 100) / effectiveBudget
        val settings = project.lorebook.settings
        val hasDynamicEntries = entries.any { !it.constant }

        val scanDepth = settings.scanDepth
        val scanOptimal = (!hasDynamicEntries && scanDepth == 0) || scanDepth in 2..6
        val scanRationale = when {
            scanDepth == 0 && hasDynamicEntries ->
                "Scan Depth 0 prevents chat messages from triggering keyword entries. Set to 4 messages."
            scanDepth > 10 ->
                "Scan Depth $scanDepth scans too far back, dragging stale topics into current scenes. Optimal is 2–6."
            scanDepth == 1 ->
                "Scan Depth 1 only checks the single newest message and drops context quickly. Recommended: 4."
            else ->
                "Scans the last $scanDepth messages — balanced recall without pulling stale plotlines."
        }

        val budgetOptimal = constantPercent <= 40
        val budgetRationale = if (budgetOptimal) {
            "Always-on constants use $constantTokens / ${effectiveBudget}t ($constantPercent%), leaving ample room for keyword triggers."
        } else {
            "Constants consume $constantPercent% ($constantTokens / ${effectiveBudget}t) of your per-turn World Info cap. Keep constants under 35–40%."
        }

        val wholeWordsOptimal = settings.matchWholeWords
        val wholeWordsRationale = if (wholeWordsOptimal) {
            "Enabled — prevents short keys like 'cat' from misfiring inside words like 'education'."
        } else {
            "Disabled — short keywords will fire on partial substrings inside unrelated words. Strongly recommend ON."
        }

        val caseOptimal = settings.caseInsensitiveKeys
        val caseRationale = if (caseOptimal) {
            "Enabled — catches both capitalized and lowercase mentions reliably."
        } else {
            "Disabled — keys become case-sensitive and miss triggers whenever capitalization varies. Recommend ON."
        }

        val recommendations = listOf(
            BookSettingRecommendation(
                id = "scan_depth",
                label = "Scan Depth",
                currentValue = "$scanDepth msgs",
                recommendedValue = "2–6 msgs (4)",
                rationale = scanRationale,
                isOptimal = scanOptimal
            ),
            BookSettingRecommendation(
                id = "constant_budget",
                label = "Constant Budget Share",
                currentValue = "$constantPercent% (${constantTokens}t)",
                recommendedValue = "≤ 35–40%",
                rationale = budgetRationale,
                isOptimal = budgetOptimal
            ),
            BookSettingRecommendation(
                id = "match_whole_words",
                label = "Match Whole Words",
                currentValue = if (settings.matchWholeWords) "On" else "Off",
                recommendedValue = "On",
                rationale = wholeWordsRationale,
                isOptimal = wholeWordsOptimal
            ),
            BookSettingRecommendation(
                id = "case_insensitive",
                label = "Case-Insensitive Keys",
                currentValue = if (settings.caseInsensitiveKeys) "On" else "Off",
                recommendedValue = "On",
                rationale = caseRationale,
                isOptimal = caseOptimal
            )
        )

        return AuditBookHealthSummary(
            profile = options.profile,
            constantTokens = constantTokens,
            totalArchiveTokens = totalArchiveTokens,
            effectiveBudget = effectiveBudget,
            constantPercentOfBudget = constantPercent,
            recommendations = recommendations
        )
    }

    /**
     * Applies safe, research-backed global Lorebook settings (Scan Depth 4, Whole Words ON,
     * Case-Insensitive ON, and sufficient Token Budget headroom for constant entries).
     */
    fun applyOptimalBookSettings(project: UniverseProject): UniverseProject {
        val entries = project.lorebook.entries.filter { !it.isSectionDivider() && !it.disable }
        val constantTokens = entries.filter { it.constant }.sumOf { it.estimateTokens() }
        val currentSettings = project.lorebook.settings
        val hasDynamicEntries = entries.any { !it.constant }
        val nextScanDepth = when {
            currentSettings.scanDepth == 0 && hasDynamicEntries -> 4
            currentSettings.scanDepth > 10 -> 4
            currentSettings.scanDepth < 2 && hasDynamicEntries -> 4
            else -> currentSettings.scanDepth
        }
        val minNeededBudget = if (constantTokens > 0) maxOf(project.lorebook.tokenBudget, (constantTokens * 5) / 2) else project.lorebook.tokenBudget
        val nextBudget = maxOf(project.lorebook.tokenBudget, minNeededBudget)
        return project.copy(
            lorebook = project.lorebook.copy(
                scanDepth = nextScanDepth,
                tokenBudget = nextBudget,
                settings = currentSettings.copy(
                    scanDepth = nextScanDepth,
                    tokenBudget = nextBudget,
                    matchWholeWords = true,
                    caseInsensitiveKeys = true
                )
            )
        )
    }

    /**
     * Runs the Research-Backed Canon & Engine Auditor:
     * - Profile-aware (`SillyTavern V2/V3` vs `Lumiverse Native`)
     * - Strictly tiered into `HIGH` (broken bugs), `MEDIUM` (performance/tuning), and `LOW` (opt-in style checks)
     * - Every issue carries explicit `fixSafety` (`SAFE_SETTING`, `TEXT_EDIT`, `DESTRUCTIVE`, `ADVISORY`)
     * - Zero destructive prose wipes or inclusion-group sabotage.
     */
    fun runCanonAudit(
        project: UniverseProject,
        options: AuditOptions = AuditOptions()
    ): List<CanonIssue> {
        val issues = mutableListOf<CanonIssue>()
        val entries = project.lorebook.entries.filterNot { it.isSectionDivider() }
        val enabledEntries = entries.filter { !it.disable }
        val cards = project.characterCards

        // 1. Global Lorebook Health Checks
        val constantTokens = enabledEntries.filter { it.constant }.sumOf { it.estimateTokens() }
        val effectiveBudget = project.lorebook.effectiveTokenCeiling().coerceAtLeast(1)
        val constantPct = (constantTokens * 100) / effectiveBudget
        if (constantTokens > 0 && constantPct > 40) {
            val recommendedBudget = maxOf(3000, (constantTokens * 5) / 2)
            issues.add(
                CanonIssue(
                    severity = if (constantPct >= 65) IssueSeverity.CRITICAL else IssueSeverity.MAJOR,
                    category = IssueCategory.BUDGET_OVERFLOW,
                    targetTitle = "Lorebook Token Budget",
                    description = "Always-on constant entries consume ${constantTokens}t ($constantPct% of ${effectiveBudget}t effective cap), squeezing out dynamic keyword-triggered lore.",
                    proposedFixSummary = "Raise Token Budget to ${recommendedBudget}t (or convert non-essential constants to keyword triggers in Codex).",
                    autoFixAction = "INCREASE_BUDGET",
                    proposedNumber = recommendedBudget,
                    impactTier = if (constantPct >= 65) AuditImpactTier.HIGH else AuditImpactTier.MEDIUM,
                    subgroup = AuditSubgroup.TOKEN_BUDGET,
                    fixSafety = AuditFixSafety.SAFE_SETTING
                )
            )
        }

        // 2. Inclusion Group Integrity Checks (CRITICAL SillyTavern Engine Mechanics!)
        val groupedEntries = enabledEntries
            .filter { it.group.isNotBlank() }
            .groupBy { it.group.trim() }

        groupedEntries.forEach { (rawGroup, members) ->
            val normalizedGroup = rawGroup.removePrefix("[").removeSuffix("]").trim().lowercase()
            val isIntentionalStateGroup = INTENTIONAL_GROUP_SUFFIXES.any { normalizedGroup.endsWith(it) }
            val looksLikeCategoryTag = !isIntentionalStateGroup &&
                (normalizedGroup in CATEGORY_LIKE_GROUP_NAMES ||
                    (rawGroup.startsWith("[") && rawGroup.endsWith("]") && members.size >= 3))

            if (looksLikeCategoryTag && members.size >= 3) {
                members.forEach { member ->
                    val title = member.comment.ifBlank { "Entry #${member.uid}" }
                    issues.add(
                        CanonIssue(
                            severity = IssueSeverity.CRITICAL,
                            category = IssueCategory.INCLUSION_GROUP_MISUSE,
                            targetTitle = title,
                            entryUid = member.uid,
                            description = "Uses category tag '$rawGroup' as a SillyTavern Inclusion Group (${members.size} entries share it). Inclusion Groups are mutually exclusive—SillyTavern will randomly silence ${members.size - 1} of them whenever multiple trigger on the same turn!",
                            proposedFixSummary = if (options.profile == AuditRuntimeProfile.LUMIVERSE) {
                                "Clear Inclusion Group '$rawGroup' and store '${member.resolvedLumiverseFolder()}' in Lumiverse Folder instead."
                            } else {
                                "Clear Inclusion Group '$rawGroup' so this entry can trigger alongside other ${rawGroup} entries."
                            },
                            autoFixAction = "CLEAR_CATEGORY_INCLUSION_GROUP",
                            proposedGroup = "",
                            proposedFolder = if (options.profile == AuditRuntimeProfile.LUMIVERSE) member.resolvedLumiverseFolder() else null,
                            impactTier = AuditImpactTier.HIGH,
                            subgroup = AuditSubgroup.INCLUSION_GROUPS,
                            fixSafety = AuditFixSafety.SAFE_SETTING
                        )
                    )
                }
            } else if (members.size >= 2) {
                // Check groupOverride order ties within legitimate inclusion groups
                val overrideMembers = members.filter { it.groupOverride }
                val tiedGroups = overrideMembers.groupBy { it.order }.filter { it.value.size >= 2 }
                tiedGroups.forEach { (tiedOrder, tiedEntries) ->
                    tiedEntries.drop(1).forEachIndexed { idx, entry ->
                        val nextOrder = tiedOrder + ((idx + 1) * 5)
                        issues.add(
                            CanonIssue(
                                severity = IssueSeverity.MAJOR,
                                category = IssueCategory.GROUP_OVERRIDE_TIE,
                                targetTitle = entry.comment.ifBlank { "Entry #${entry.uid}" },
                                entryUid = entry.uid,
                                description = "Shares Inclusion Group '$rawGroup' with groupOverride enabled at identical Order $tiedOrder — winner selection is ambiguous when both match.",
                                proposedFixSummary = "Set Order to $nextOrder to establish deterministic override priority.",
                                autoFixAction = "FIX_GROUP_OVERRIDE_TIE",
                                proposedNumber = nextOrder,
                                impactTier = AuditImpactTier.HIGH,
                                subgroup = AuditSubgroup.INCLUSION_GROUPS,
                                fixSafety = AuditFixSafety.SAFE_SETTING
                            )
                        )
                    }
                }

                // Check zero weight inside non-override inclusion group
                members.filter { !it.groupOverride && it.groupWeight <= 0 }.forEach { entry ->
                    issues.add(
                        CanonIssue(
                            severity = IssueSeverity.MAJOR,
                            category = IssueCategory.GROUP_ZERO_WEIGHT,
                            targetTitle = entry.comment.ifBlank { "Entry #${entry.uid}" },
                            entryUid = entry.uid,
                            description = "Belongs to Inclusion Group '$rawGroup' with groupWeight = ${entry.groupWeight}, so it can never win random selection.",
                            proposedFixSummary = "Restore groupWeight to 100.",
                            autoFixAction = "FIX_GROUP_ZERO_WEIGHT",
                            proposedNumber = 100,
                            impactTier = AuditImpactTier.HIGH,
                            subgroup = AuditSubgroup.INCLUSION_GROUPS,
                            fixSafety = AuditFixSafety.SAFE_SETTING
                        )
                    )
                }
            }
        }

        // Precompute median order of non-rule entries for Priority Order Inversion checks
        val regularOrders = enabledEntries
            .filter { !it.constant && it.classifyType() != EntryTemplateType.WORLD_RULE }
            .map { it.order }
            .sorted()
        val medianRegularOrder = if (regularOrders.isNotEmpty()) regularOrders[regularOrders.size / 2] else 100

        // 3. Per-Entry Engine & Quality Checks
        enabledEntries.forEach { entry ->
            val title = entry.comment.ifBlank { "Entry #${entry.uid}" }
            val detectedType = entry.classifyType()
            val tokenEstimate = entry.estimateTokens()

            // --- TIER 1 (HIGH IMPACT): Broken Triggers & Matching ---
            if (entry.content.isBlank()) {
                issues.add(
                    CanonIssue(
                        severity = IssueSeverity.CRITICAL,
                        category = IssueCategory.TOO_SHORT,
                        targetTitle = title,
                        entryUid = entry.uid,
                        description = "Enabled entry has completely empty content and injects nothing when triggered.",
                        proposedFixSummary = "Open in Codex to write lore content or disable this entry.",
                        autoFixAction = "ADVISORY_ONLY",
                        impactTier = AuditImpactTier.HIGH,
                        subgroup = AuditSubgroup.BROKEN_TRIGGERS,
                        fixSafety = AuditFixSafety.ADVISORY,
                        isStyleCheck = false
                    )
                )
            }

            if (!entry.constant && !entry.vectorized && entry.key.none { it.isNotBlank() }) {
                val extracted = extractCleanKeysFromTitle(entry)
                issues.add(
                    CanonIssue(
                        severity = IssueSeverity.CRITICAL,
                        category = IssueCategory.NO_KEYWORDS,
                        targetTitle = title,
                        entryUid = entry.uid,
                        description = "Non-constant entry has zero primary activation keywords and can never trigger during chat.",
                        proposedFixSummary = if (extracted.isNotEmpty()) {
                            "Set primary keys from title: ${extracted.joinToString(", ")}."
                        } else {
                            "Open in Codex to add trigger keywords or mark Constant."
                        },
                        autoFixAction = if (extracted.isNotEmpty()) "FIX_KEYWORDS" else "ADVISORY_ONLY",
                        proposedPrimaryKeys = extracted,
                        impactTier = AuditImpactTier.HIGH,
                        subgroup = AuditSubgroup.BROKEN_TRIGGERS,
                        fixSafety = if (extracted.isNotEmpty()) AuditFixSafety.SAFE_SETTING else AuditFixSafety.ADVISORY
                    )
                )
            }

            // Invalid regex: validates both useRegex=true entries AND SillyTavern inline /pattern/flags keys
            val invalidRegexInfo: Pair<String, Boolean>? = run {
                val allKeys = (entry.key + entry.keysecondary).map { it.trim() }.filter { it.isNotEmpty() }
                if (entry.useRegex) {
                    val bad = allKeys.firstOrNull { pattern ->
                        val inner = extractInlineRegexPattern(pattern) ?: pattern
                        runCatching { Regex(inner) }.isFailure
                    }
                    bad?.let { it to true }
                } else {
                    val bad = allKeys.firstOrNull { key ->
                        val inner = extractInlineRegexPattern(key)
                        inner != null && runCatching { Regex(inner) }.isFailure
                    }
                    bad?.let { it to false }
                }
            }
            if (invalidRegexInfo != null) {
                val (badRegex, isRegexFlagOn) = invalidRegexInfo
                issues.add(
                    CanonIssue(
                        severity = IssueSeverity.CRITICAL,
                        category = IssueCategory.INVALID_REGEX,
                        targetTitle = title,
                        entryUid = entry.uid,
                        description = "Keyword \"$badRegex\" is not a valid regular expression and will fail to match in SillyTavern/Lumiverse.",
                        proposedFixSummary = if (isRegexFlagOn) {
                            "Disable 'Use Regex' (treat keys as normal keywords) or fix the regex syntax in Codex."
                        } else {
                            "Open in Codex to fix the malformed /regex/ syntax in this keyword."
                        },
                        autoFixAction = if (isRegexFlagOn) "DISABLE_INVALID_REGEX" else "ADVISORY_ONLY",
                        impactTier = AuditImpactTier.HIGH,
                        subgroup = AuditSubgroup.BROKEN_TRIGGERS,
                        fixSafety = if (isRegexFlagOn) AuditFixSafety.SAFE_SETTING else AuditFixSafety.ADVISORY
                    )
                )
            }

            // Broken Selective Logic: selective = true with empty secondary keys on AND_ALL(0) or AND_ANY(2)
            if (entry.selective && !entry.constant && entry.keysecondary.none { it.isNotBlank() } &&
                (entry.selectiveLogic == 0 || entry.selectiveLogic == 2)
            ) {
                issues.add(
                    CanonIssue(
                        severity = IssueSeverity.CRITICAL,
                        category = IssueCategory.BROKEN_SELECTIVE_LOGIC,
                        targetTitle = title,
                        entryUid = entry.uid,
                        description = "Selective Logic (AND) is turned ON, but Secondary Keys are empty—so the secondary condition can never be satisfied.",
                        proposedFixSummary = "Turn off Selective Logic so primary keywords can trigger normally.",
                        autoFixAction = "DISABLE_BROKEN_SELECTIVE",
                        impactTier = AuditImpactTier.HIGH,
                        subgroup = AuditSubgroup.BROKEN_TRIGGERS,
                        fixSafety = AuditFixSafety.SAFE_SETTING
                    )
                )
            }

            // Zero-Probability dead entry
            if (entry.useProbability && entry.probability <= 0) {
                issues.add(
                    CanonIssue(
                        severity = IssueSeverity.CRITICAL,
                        category = IssueCategory.DEAD_PROBABILITY,
                        targetTitle = title,
                        entryUid = entry.uid,
                        description = "Trigger probability is 0% (with probability roll enabled), so this entry can never activate.",
                        proposedFixSummary = "Restore probability to 100%.",
                        autoFixAction = "FIX_DEAD_PROBABILITY",
                        proposedNumber = 100,
                        impactTier = AuditImpactTier.HIGH,
                        subgroup = AuditSubgroup.BROKEN_TRIGGERS,
                        fixSafety = AuditFixSafety.SAFE_SETTING
                    )
                )
            }

            // Short key with explicit matchWholeWords = false -> massive false-positive substring triggers
            if (!entry.constant && !entry.useRegex && entry.matchWholeWords == false) {
                val shortKeys = entry.key.map { it.trim() }.filter { it.length in 1..4 }
                if (shortKeys.isNotEmpty()) {
                    issues.add(
                        CanonIssue(
                            severity = IssueSeverity.MAJOR,
                            category = IssueCategory.SUBSTRING_EXPLOSION,
                            targetTitle = title,
                            entryUid = entry.uid,
                            description = "Short keyword(s) (${shortKeys.joinToString(", ")}) have Match Whole Words turned OFF, causing false triggers inside unrelated words.",
                            proposedFixSummary = "Enable Match Whole Words on this entry.",
                            autoFixAction = "ENABLE_MATCH_WHOLE_WORDS",
                            impactTier = AuditImpactTier.HIGH,
                            subgroup = AuditSubgroup.BROKEN_TRIGGERS,
                            fixSafety = AuditFixSafety.SAFE_SETTING
                        )
                    )
                }
            }

            // Accidental caseSensitive = true on normal non-acronym keys
            if (!entry.constant && !entry.useRegex && entry.caseSensitive && entry.key.isNotEmpty()) {
                val allAcronyms = entry.key.all { ACRONYM_REGEX.matches(it.trim()) }
                if (!allAcronyms) {
                    issues.add(
                        CanonIssue(
                            severity = IssueSeverity.MINOR,
                            category = IssueCategory.CASE_SENSITIVE_TRAP,
                            targetTitle = title,
                            entryUid = entry.uid,
                            description = "Case-Sensitive matching is ON for ordinary keys (${entry.key.take(3).joinToString(", ")}), which causes missed triggers whenever capitalization differs in chat.",
                            proposedFixSummary = "Turn off Case Sensitive matching.",
                            autoFixAction = "DISABLE_CASE_SENSITIVE",
                            impactTier = AuditImpactTier.MEDIUM,
                            subgroup = AuditSubgroup.BROKEN_TRIGGERS,
                            fixSafety = AuditFixSafety.SAFE_SETTING
                        )
                    )
                }
            }

            // Genuine Truncation / Unclosed Bracket check (ADVISORY — never appends fake slop!)
            val trimmed = entry.content.trim()
            val hasUnclosedBracketBlock = trimmed.startsWith("[") && !trimmed.contains("]")
            val hasDanglingEnding = trimmed.length > 40 &&
                (trimmed.endsWith(",") || trimmed.endsWith(" and") || trimmed.endsWith(" the"))
            if (trimmed.isNotEmpty() && (hasUnclosedBracketBlock || hasDanglingEnding)) {
                issues.add(
                    CanonIssue(
                        severity = IssueSeverity.MAJOR,
                        category = IssueCategory.TRUNCATED,
                        targetTitle = title,
                        entryUid = entry.uid,
                        description = "Entry text looks cut off mid-sentence or has an unclosed '[' block.",
                        proposedFixSummary = "Open in Codex to finish or clean up the ending.",
                        autoFixAction = "ADVISORY_ONLY",
                        impactTier = AuditImpactTier.HIGH,
                        subgroup = AuditSubgroup.CANON_DUPLICATES,
                        fixSafety = AuditFixSafety.ADVISORY
                    )
                )
            }

            // --- TIER 2 (MEDIUM IMPACT): Performance, Context, Timing & Keywords ---
            // Broad / generic trigger keywords
            if (!entry.constant && !entry.useRegex && entry.key.isNotEmpty()) {
                val broadKeys = LoreKeywordValidator.findBroadKeywords(entry.key)
                if (broadKeys.isNotEmpty()) {
                    val survivingKeys = entry.key.filter {
                        it.trim().lowercase() !in LoreKeywordValidator.BROAD_KEYS && it.trim().length > 2
                    }
                    val canSafelyRemove = survivingKeys.isNotEmpty()
                    issues.add(
                        CanonIssue(
                            severity = IssueSeverity.MAJOR,
                            category = IssueCategory.BROAD_KEY,
                            targetTitle = title,
                            entryUid = entry.uid,
                            description = "Uses generic trigger key(s) (${broadKeys.joinToString(", ")}) that fire on unrelated dialogue and waste tokens.",
                            proposedFixSummary = if (canSafelyRemove) {
                                "Remove broad key(s) and keep specific keys: ${survivingKeys.joinToString(", ")}."
                            } else {
                                "Replace generic key(s) with '${entry.extractCoreEntityName()}' (review recommended)."
                            },
                            autoFixAction = "REMOVE_BROAD_KEYS",
                            proposedPrimaryKeys = if (canSafelyRemove) survivingKeys else listOf(entry.extractCoreEntityName().ifBlank { title }),
                            impactTier = AuditImpactTier.MEDIUM,
                            subgroup = AuditSubgroup.KEYWORDS_LINKS,
                            fixSafety = if (canSafelyRemove) AuditFixSafety.SAFE_SETTING else AuditFixSafety.TEXT_EDIT
                        )
                    )
                }
            }

            // Heavy single-trigger entry (> 500 tokens) — strictly ADVISORY, never wipes prose!
            if (tokenEstimate > 500) {
                val isNpc = detectedType == EntryTemplateType.CHARACTER
                issues.add(
                    CanonIssue(
                        severity = IssueSeverity.MAJOR,
                        category = if (isNpc) IssueCategory.OVERSIZED_NPC else IssueCategory.HEAVY_ENTRY,
                        targetTitle = title,
                        entryUid = entry.uid,
                        description = "Heavy single-trigger entry (~${tokenEstimate}t). In SillyTavern/Lumiverse, atomic entries (~100–300t) prevent a passing mention from consuming a huge chunk of your turn budget.",
                        proposedFixSummary = if (isNpc) {
                            "Open in Codex to trim or manually split into Identity / Active Presence / Secrets."
                        } else {
                            "Open in Codex to break this entry into focused, atomic sub-entries."
                        },
                        autoFixAction = "ADVISORY_ONLY",
                        impactTier = AuditImpactTier.MEDIUM,
                        subgroup = AuditSubgroup.TOKEN_BUDGET,
                        fixSafety = AuditFixSafety.ADVISORY
                    )
                )
            }

            // No-op timers on Constant entries
            if (entry.constant && (entry.sticky > 0 || entry.cooldown > 0 || entry.delay > 0)) {
                issues.add(
                    CanonIssue(
                        severity = IssueSeverity.MINOR,
                        category = IssueCategory.NOOP_CONSTANT_TIMER,
                        targetTitle = title,
                        entryUid = entry.uid,
                        description = "Constant (Always-On) entry has Sticky=${entry.sticky}, Cooldown=${entry.cooldown}, Delay=${entry.delay}. Timed effects have no effect on constant entries.",
                        proposedFixSummary = "Clear unused Sticky/Cooldown/Delay timers to 0.",
                        autoFixAction = "CLEAR_NOOP_CONSTANT_TIMERS",
                        impactTier = AuditImpactTier.MEDIUM,
                        subgroup = AuditSubgroup.TIMING_PLACEMENT,
                        fixSafety = AuditFixSafety.SAFE_SETTING
                    )
                )
            }

            // Insertion Order Inversion (in SillyTavern, HIGHER order = higher budget priority & closer to prompt end)
            if ((entry.constant || detectedType == EntryTemplateType.WORLD_RULE) &&
                regularOrders.size >= 4 &&
                entry.order < medianRegularOrder
            ) {
                val targetOrder = maxOf(200, medianRegularOrder + 50)
                issues.add(
                    CanonIssue(
                        severity = IssueSeverity.MINOR,
                        category = IssueCategory.ORDER_INVERSION,
                        targetTitle = title,
                        entryUid = entry.uid,
                        description = "Core rule/constant entry has Order ${entry.order}, lower than typical lore entries (median $medianRegularOrder). Under budget pressure, SillyTavern prioritizes larger Order numbers first.",
                        proposedFixSummary = "Raise Insertion Order to $targetOrder so this entry survives budget pruning.",
                        autoFixAction = "FIX_ORDER_PRIORITY",
                        proposedNumber = targetOrder,
                        impactTier = AuditImpactTier.MEDIUM,
                        subgroup = AuditSubgroup.TIMING_PLACEMENT,
                        fixSafety = AuditFixSafety.SAFE_SETTING
                    )
                )
            }

            // Out-of-range @Depth when Position = 4
            if (entry.position == 4 && entry.depth !in 0..16) {
                val safeDepth = entry.depth.coerceIn(0, 8)
                issues.add(
                    CanonIssue(
                        severity = IssueSeverity.MINOR,
                        category = IssueCategory.BAD_DEPTH,
                        targetTitle = title,
                        entryUid = entry.uid,
                        description = "Position is set to @Depth (4) with extreme depth @D${entry.depth}. Values beyond 0–16 bury lore far back in chat history.",
                        proposedFixSummary = "Adjust @Depth to @D$safeDepth.",
                        autoFixAction = "CLAMP_DEPTH",
                        proposedNumber = safeDepth,
                        impactTier = AuditImpactTier.MEDIUM,
                        subgroup = AuditSubgroup.TIMING_PLACEMENT,
                        fixSafety = AuditFixSafety.SAFE_SETTING
                    )
                )
            }

            // Excessive entry-level scanDepth override
            if (entry.scanDepth != null && entry.scanDepth > 10) {
                issues.add(
                    CanonIssue(
                        severity = IssueSeverity.MINOR,
                        category = IssueCategory.HIGH_SCAN_DEPTH,
                        targetTitle = title,
                        entryUid = entry.uid,
                        description = "Entry overrides Scan Depth to ${entry.scanDepth} messages, pulling stale turns and increasing scan overhead.",
                        proposedFixSummary = "Clear override to inherit the book's global Scan Depth.",
                        autoFixAction = "CLAMP_ENTRY_SCAN_DEPTH",
                        impactTier = AuditImpactTier.MEDIUM,
                        subgroup = AuditSubgroup.TIMING_PLACEMENT,
                        fixSafety = AuditFixSafety.SAFE_SETTING
                    )
                )
            }

            // Lumiverse-Only Greeting Protection
            if (options.profile == AuditRuntimeProfile.LUMIVERSE &&
                tokenEstimate > 220 &&
                !entry.excludeGreeting &&
                !entry.constant
            ) {
                issues.add(
                    CanonIssue(
                        severity = IssueSeverity.MINOR,
                        category = IssueCategory.GREETING_OVERFLOW,
                        targetTitle = title,
                        entryUid = entry.uid,
                        description = "Heavy entry (~${tokenEstimate}t) without Lumiverse 'excludeGreeting' can trigger on Turn 0 greeting text.",
                        proposedFixSummary = "Enable excludeGreeting = true.",
                        autoFixAction = "ENABLE_EXCLUDE_GREETING",
                        impactTier = AuditImpactTier.MEDIUM,
                        subgroup = AuditSubgroup.TIMING_PLACEMENT,
                        fixSafety = AuditFixSafety.SAFE_SETTING,
                        runtimeScope = AuditRuntimeProfile.LUMIVERSE
                    )
                )
            }

            // --- TIER 3 (LOW IMPACT · OPT-IN STYLE CHECKS — OFF BY DEFAULT) ---
            if (options.includeStyleChecks && entry.content.isNotBlank()) {
                if (!entry.hasFourDashDelimiter()) {
                    issues.add(
                        CanonIssue(
                            severity = IssueSeverity.MINOR,
                            category = IssueCategory.TOKEN_HYGIENE,
                            targetTitle = title,
                            entryUid = entry.uid,
                            description = "Optional boundary style: entry does not begin with a '----' separator line.",
                            proposedFixSummary = "Prepend '----' on Line 1 (text edit — review before applying).",
                            autoFixAction = "INSERT_FOUR_DASH_DELIMITER",
                            impactTier = AuditImpactTier.LOW,
                            subgroup = AuditSubgroup.STYLE_POLISH,
                            fixSafety = AuditFixSafety.TEXT_EDIT,
                            isStyleCheck = true
                        )
                    )
                }

                if (isTrulyAnonymousEntryBody(entry)) {
                    val entityName = entry.extractCoreEntityName()
                    val catLabel = entry.detectCategoryTag().label
                    issues.add(
                        CanonIssue(
                            severity = IssueSeverity.MINOR,
                            category = IssueCategory.ANONYMOUS_ENTRY,
                            targetTitle = title,
                            entryUid = entry.uid,
                            description = "Opening text doesn't mention '$entityName' or its primary keys. Because titles aren't sent to the LLM, an explicit header helps identify the subject.",
                            proposedFixSummary = "Prepend '[Entity: $entityName ($catLabel)]' header (review diff first).",
                            autoFixAction = "AUTO_CONTEXTUALIZE_ENTITY",
                            impactTier = AuditImpactTier.LOW,
                            subgroup = AuditSubgroup.STYLE_POLISH,
                            fixSafety = AuditFixSafety.TEXT_EDIT,
                            isStyleCheck = true
                        )
                    )
                }

                if (entry.content.trim().length < 55) {
                    issues.add(
                        CanonIssue(
                            severity = IssueSeverity.MINOR,
                            category = IssueCategory.TOO_SHORT,
                            targetTitle = title,
                            entryUid = entry.uid,
                            description = "Very short stub (${entry.content.trim().length} chars). Fine if intentionally minimal, or expand with concrete facts in Codex.",
                            proposedFixSummary = "Open in Codex to flesh out this stub if needed.",
                            autoFixAction = "ADVISORY_ONLY",
                            impactTier = AuditImpactTier.LOW,
                            subgroup = AuditSubgroup.STYLE_POLISH,
                            fixSafety = AuditFixSafety.ADVISORY,
                            isStyleCheck = true
                        )
                    )
                }
            }
        }

        // 4. Character Card <-> Lorebook Sync Audit
        cards.forEach { card ->
            val linkedEntry = entries.find { it.uid == card.linkedLoreEntryUid }
                ?: entries.find { it.comment.contains(card.name, ignoreCase = true) }

            if (linkedEntry == null) {
                issues.add(
                    CanonIssue(
                        severity = IssueSeverity.MINOR,
                        category = IssueCategory.CARD_LORE_MISMATCH,
                        targetTitle = "${card.name} (Character Card)",
                        cardId = card.id,
                        description = "Character Card '${card.name}' has no matching Lorebook entry for multi-character scenes.",
                        proposedFixSummary = "Create and bind a synchronized Lorebook entry for '${card.name}'.",
                        autoFixAction = "SYNC_CARD_TO_LORE",
                        impactTier = AuditImpactTier.MEDIUM,
                        subgroup = AuditSubgroup.KEYWORDS_LINKS,
                        fixSafety = AuditFixSafety.TEXT_EDIT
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
                        description = "Character Card '${card.name}' matches Entry #${linkedEntry.uid} by name, but their link ID isn't bound.",
                        proposedFixSummary = "Bind Character Card '${card.name}' to Entry #${linkedEntry.uid} (metadata only).",
                        autoFixAction = "BIND_CARD_LINK_ONLY",
                        impactTier = AuditImpactTier.MEDIUM,
                        subgroup = AuditSubgroup.KEYWORDS_LINKS,
                        fixSafety = AuditFixSafety.SAFE_SETTING
                    )
                )
            }
        }

        // 5. Merge Deterministic Smart Deep Audit checks (miscategorized [NPC] tags, true duplicates, parenthetical keys)
        val smartDeepIssues = GeminiLoreService.synthesizeSmartDeepAuditIssues(project, options)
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

        return issues.sortedWith(
            compareBy<CanonIssue>(
                { it.impactTier.rank },
                { it.subgroup.ordinal },
                { it.severity.ordinal }
            )
        )
    }

    /**
     * Smarter anonymous-body check so Style Checks don't falsely nag entries that already
     * mention their subject naturally in prose, Markdown headings, YAML/key-value, or XML.
     */
    private fun isTrulyAnonymousEntryBody(entry: STEntry): Boolean {
        val body = entry.content.trim()
        if (body.isBlank()) return false
        val opening = body.take(220).lowercase()
        if (opening.contains("[entity:") || opening.startsWith("# ") || opening.startsWith("## ") ||
            opening.startsWith("name:") || opening.startsWith("<")
        ) {
            return false
        }
        val coreName = entry.extractCoreEntityName().trim().lowercase()
        if (coreName.length >= 3 && opening.contains(coreName)) return false
        val hasPrimaryKeyMention = entry.key.any { k ->
            val clean = k.trim().lowercase()
            clean.length >= 3 && opening.contains(clean)
        }
        return !hasPrimaryKeyMention
    }

    private fun extractInlineRegexPattern(key: String): String? {
        if (!key.startsWith("/") || key.length < 3) return null
        val lastSlash = key.lastIndexOf('/')
        if (lastSlash <= 0) return null
        val flags = key.substring(lastSlash + 1)
        if (flags.any { it !in "gimsuyd" }) return null
        return key.substring(1, lastSlash)
    }

    private fun isCategoryTagGroupName(rawGroup: String): Boolean {
        val trimmed = rawGroup.trim()
        if (trimmed.isBlank()) return false
        val normalized = trimmed.removePrefix("[").removeSuffix("]").trim().lowercase()
        if (INTENTIONAL_GROUP_SUFFIXES.any { normalized.endsWith(it) }) return false
        return normalized in CATEGORY_LIKE_GROUP_NAMES || (trimmed.startsWith("[") && trimmed.endsWith("]"))
    }

    private fun extractCleanKeysFromTitle(entry: STEntry): List<String> {
        val core = entry.extractCoreEntityName()
        val candidates = (listOf(core) + entry.stripTaxonomyPrefix().split("—", "-", ":", "(", ")", ">", "/"))
            .map { it.replace(PAREN_STRIP_REGEX, "").trim() }
            .filter { it.length >= 3 && it.lowercase() !in LoreKeywordValidator.BROAD_KEYS && !it.startsWith("Entry #") }
            .distinctBy { it.lowercase() }
        return candidates.take(4)
    }

    /**
     * Applies a surgical repair for a single CanonIssue.
     * Never injects hardcoded genre slop or destructively wipes user prose.
     */
    fun repairCanonIssue(project: UniverseProject, issue: CanonIssue): UniverseProject {
        if (issue.autoFixAction == "ADVISORY_ONLY" || issue.autoFixAction == "OPEN_IN_CODEX" || issue.autoFixAction.isBlank()) {
            return project
        }

        val entries = project.lorebook.entries.toMutableList()
        val cards = project.characterCards.toMutableList()

        when (issue.autoFixAction) {
            "APPLY_OPTIMAL_BOOK_SETTINGS" -> {
                return applyOptimalBookSettings(project)
            }
            "INCREASE_BUDGET" -> {
                val constantTokens = entries.filter { it.constant && !it.disable }.sumOf { it.estimateTokens() }
                val newBudget = issue.proposedNumber ?: maxOf(3000, (constantTokens * 5) / 2)
                return project.copy(
                    lorebook = project.lorebook.copy(
                        tokenBudget = newBudget,
                        settings = project.lorebook.settings.copy(tokenBudget = newBudget)
                    )
                )
            }
            "CLEAR_CATEGORY_INCLUSION_GROUP" -> {
                val idx = entries.indexOfFirst { it.uid == issue.entryUid }
                if (idx >= 0) {
                    val e = entries[idx]
                    entries[idx] = e.copy(
                        group = "",
                        folder = issue.proposedFolder?.takeIf { it.isNotBlank() } ?: e.folder
                    )
                }
            }
            "FIX_GROUP_OVERRIDE_TIE" -> {
                val idx = entries.indexOfFirst { it.uid == issue.entryUid }
                if (idx >= 0) {
                    val e = entries[idx]
                    entries[idx] = e.copy(order = issue.proposedNumber ?: (e.order + 5))
                }
            }
            "FIX_GROUP_ZERO_WEIGHT" -> {
                val idx = entries.indexOfFirst { it.uid == issue.entryUid }
                if (idx >= 0) {
                    entries[idx] = entries[idx].copy(groupWeight = issue.proposedNumber ?: 100)
                }
            }
            "DISABLE_INVALID_REGEX" -> {
                val idx = entries.indexOfFirst { it.uid == issue.entryUid }
                if (idx >= 0) {
                    entries[idx] = entries[idx].copy(useRegex = false)
                }
            }
            "DISABLE_BROKEN_SELECTIVE" -> {
                val idx = entries.indexOfFirst { it.uid == issue.entryUid }
                if (idx >= 0) {
                    entries[idx] = entries[idx].copy(selective = false)
                }
            }
            "FIX_DEAD_PROBABILITY" -> {
                val idx = entries.indexOfFirst { it.uid == issue.entryUid }
                if (idx >= 0) {
                    entries[idx] = entries[idx].copy(probability = issue.proposedNumber ?: 100)
                }
            }
            "ENABLE_MATCH_WHOLE_WORDS" -> {
                val idx = entries.indexOfFirst { it.uid == issue.entryUid }
                if (idx >= 0) {
                    entries[idx] = entries[idx].copy(matchWholeWords = true)
                }
            }
            "DISABLE_CASE_SENSITIVE" -> {
                val idx = entries.indexOfFirst { it.uid == issue.entryUid }
                if (idx >= 0) {
                    entries[idx] = entries[idx].copy(caseSensitive = false)
                }
            }
            "CLEAR_NOOP_CONSTANT_TIMERS" -> {
                val idx = entries.indexOfFirst { it.uid == issue.entryUid }
                if (idx >= 0) {
                    entries[idx] = entries[idx].copy(sticky = 0, cooldown = 0, delay = 0)
                }
            }
            "FIX_ORDER_PRIORITY" -> {
                val idx = entries.indexOfFirst { it.uid == issue.entryUid }
                if (idx >= 0) {
                    val e = entries[idx]
                    entries[idx] = e.copy(order = issue.proposedNumber ?: maxOf(200, e.order + 50))
                }
            }
            "CLAMP_DEPTH" -> {
                val idx = entries.indexOfFirst { it.uid == issue.entryUid }
                if (idx >= 0) {
                    val e = entries[idx]
                    entries[idx] = e.copy(depth = issue.proposedNumber ?: e.depth.coerceIn(0, 8))
                }
            }
            "CLAMP_ENTRY_SCAN_DEPTH" -> {
                val idx = entries.indexOfFirst { it.uid == issue.entryUid }
                if (idx >= 0) {
                    entries[idx] = entries[idx].copy(scanDepth = null)
                }
            }
            "FIX_KEYWORDS" -> {
                val idx = entries.indexOfFirst { it.uid == issue.entryUid }
                if (idx >= 0) {
                    val e = entries[idx]
                    val extracted = issue.proposedPrimaryKeys.ifEmpty { extractCleanKeysFromTitle(e) }
                    if (extracted.isNotEmpty()) {
                        entries[idx] = e.copy(key = extracted.distinct())
                    }
                }
            }
            "REMOVE_BROAD_KEYS" -> {
                val idx = entries.indexOfFirst { it.uid == issue.entryUid }
                if (idx >= 0) {
                    val e = entries[idx]
                    val filtered = issue.proposedPrimaryKeys.ifEmpty {
                        e.key.filter { it.trim().lowercase() !in LoreKeywordValidator.BROAD_KEYS && it.trim().length > 2 }
                    }.ifEmpty { listOf(e.extractCoreEntityName().ifBlank { "entry_${e.uid}" }) }
                    entries[idx] = e.copy(key = filtered.distinct())
                }
            }
            "REPAIR_AI_KEYWORDS" -> {
                val idx = entries.indexOfFirst { it.uid == issue.entryUid }
                if (idx >= 0) {
                    val e = entries[idx]
                    val cleanedPrimary = issue.proposedPrimaryKeys.ifEmpty {
                        e.key.map { k -> k.replace(PAREN_STRIP_REGEX, "").trim() }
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
                    val cleanedGroup = if (isCategoryTagGroupName(e.group)) "" else e.group
                    entries[idx] = e.copy(
                        comment = issue.proposedTitle.orEmpty().ifBlank { e.comment },
                        group = cleanedGroup,
                        folder = issue.proposedFolder?.takeIf { it.isNotBlank() } ?: e.folder,
                        // Never overwrite `group` with a category tag — clear category misuse while preserving intentional state groups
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
                            .map { it.replace(PAREN_STRIP_REGEX, "").trim() }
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
                        if (b != null && !a.content.contains(b.content.take(40), ignoreCase = true)) {
                            val bBody = b.content.lines()
                                .filterNot { it.trim() == "----" || it.trim().startsWith("[Entity:", ignoreCase = true) }
                                .joinToString("\n")
                                .trim()
                            if (bBody.isNotBlank()) "${a.content.trim()}\n\n$bBody" else a.content
                        } else {
                            a.content
                        }
                    }
                    entries[idxA] = a.copy(
                        comment = issue.proposedTitle.orEmpty().ifBlank { a.comment },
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
            "BREAK_RECURSION_LOOP", "ENABLE_PREVENT_RECURSION" -> {
                val idx = entries.indexOfFirst { it.uid == issue.entryUid }
                if (idx >= 0) {
                    entries[idx] = entries[idx].copy(preventRecursion = true)
                }
            }
            "ENABLE_EXCLUDE_RECURSION" -> {
                val idx = entries.indexOfFirst { it.uid == issue.entryUid }
                if (idx >= 0) {
                    entries[idx] = entries[idx].copy(excludeRecursion = true)
                }
            }
            "BIND_CARD_LINK_ONLY" -> {
                val cIdx = cards.indexOfFirst { it.id == issue.cardId }
                val targetUid = issue.entryUid
                if (cIdx >= 0 && targetUid != null) {
                    cards[cIdx] = cards[cIdx].copy(linkedLoreEntryUid = targetUid)
                }
            }
            "SYNC_CARD_TO_LORE" -> {
                val cIdx = cards.indexOfFirst { it.id == issue.cardId }
                if (cIdx >= 0) {
                    val card = cards[cIdx]
                    val existingIdx = entries.indexOfFirst { it.uid == card.linkedLoreEntryUid || it.comment.contains(card.name, ignoreCase = true) }
                    if (existingIdx >= 0) {
                        cards[cIdx] = card.copy(linkedLoreEntryUid = entries[existingIdx].uid)
                    } else {
                        val newUid = (entries.maxOfOrNull { it.uid } ?: 100) + 1
                        val newEntry = card.toLoreEntry(newUid).copy(displayIndex = entries.size, group = "")
                        entries.add(newEntry)
                        cards[cIdx] = card.copy(linkedLoreEntryUid = newUid)
                    }
                }
            }
            "RESOLVE_CONTRADICTION" -> {
                val idx = entries.indexOfFirst { it.uid == issue.entryUid }
                val aiProposal = issue.proposedContent?.trim().orEmpty()
                if (idx >= 0 && aiProposal.isNotBlank()) {
                    val e = entries[idx]
                    entries[idx] = e.copy(
                        comment = issue.proposedTitle.orEmpty().ifBlank { e.comment },
                        content = aiProposal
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
     * Legacy Before vs After text pair; UI should prefer [StructuredDiffEngine.diffForCanonIssue].
     */
    fun buildIssueDiffPreview(project: UniverseProject, issue: CanonIssue): Pair<String, String> {
        val repairedProject = repairCanonIssue(project, issue)
        if (issue.entryUid != null) {
            val beforeEntry = project.lorebook.entries.find { it.uid == issue.entryUid }
            val afterEntry = repairedProject.lorebook.entries.find { it.uid == issue.entryUid }
            if (beforeEntry != null) {
                return formatEntrySnapshotForDiff(beforeEntry) to
                    (afterEntry?.let { formatEntrySnapshotForDiff(it) } ?: "[Removed]")
            }
        }
        return "Token Budget: ${project.lorebook.tokenBudget}" to "Token Budget: ${repairedProject.lorebook.tokenBudget}"
    }

    fun formatEntrySnapshotForDiff(entry: STEntry): String {
        return buildString {
            appendLine("Title: ${entry.comment} (#${entry.uid})")
            appendLine("Inclusion Group: ${entry.group.ifBlank { "(none)" }}")
            appendLine("Primary Keys: ${entry.key.joinToString(", ").ifBlank { "(none)" }}")
            if (entry.keysecondary.isNotEmpty() || entry.selective) {
                appendLine("Secondary Keys: ${entry.keysecondary.joinToString(", ").ifBlank { "(none)" }} (Selective=${entry.selective}, Logic=${entry.selectiveLogic})")
            }
            appendLine("Flags: Constant=${entry.constant} | Order=${entry.order} | Pos=${entry.position} (@D${entry.depth}) | Sticky=${entry.sticky} | NoRecursion=${entry.preventRecursion}")
            appendLine("Content (~${entry.estimateTokens()}t):")
            append(entry.content.ifBlank { "(empty)" })
        }
    }

    fun explainCanonIssueRationale(
        issue: CanonIssue,
        profile: AuditRuntimeProfile = AuditRuntimeProfile.SILLYTAVERN
    ): String {
        return when (issue.category) {
            IssueCategory.INCLUSION_GROUP_MISUSE ->
                "In SillyTavern (and Lumiverse), the Inclusion Group field makes entries MUTUALLY EXCLUSIVE—if 5 NPCs share group '[NPC]', only ONE can inject per turn and the rest are silently dropped! Clearing Inclusion Group fixes this immediately without touching your entry text."

            IssueCategory.GROUP_OVERRIDE_TIE ->
                "When multiple entries in an Inclusion Group use Group Override, SillyTavern picks the one with the highest Order number. Tied Order values make the winner unpredictable."

            IssueCategory.GROUP_ZERO_WEIGHT ->
                "Entries in a weighted Inclusion Group with weight 0 have a 0% roll chance and will never be picked when competing with other entries in the group."

            IssueCategory.INVALID_REGEX ->
                "When 'Use Regex' is ON, SillyTavern compiles each keyword as a regular expression. A malformed regex pattern causes that entry's keyword matcher to fail silently."

            IssueCategory.BROKEN_SELECTIVE_LOGIC ->
                "Selective Logic (AND ALL / AND ANY) requires secondary keys to match in addition to primary keys. With an empty secondary key list, the gate never opens."

            IssueCategory.DEAD_PROBABILITY ->
                "With probability enabled at 0%, the activation roll always fails even when keywords match."

            IssueCategory.SUBSTRING_EXPLOSION ->
                "Short keywords (≤ 4 letters) with Match Whole Words OFF fire inside unrelated words (e.g., 'cat' firing on 'education'). Turning Match Whole Words ON eliminates false positives."

            IssueCategory.CASE_SENSITIVE_TRAP ->
                "Case-Sensitive matching rejects mentions whenever capitalization differs in chat. Keep it OFF unless matching exact short acronyms."

            IssueCategory.NOOP_CONSTANT_TIMER ->
                "Constant entries inject on every turn regardless of keywords, so Sticky, Cooldown, and Delay timers do nothing on them."

            IssueCategory.ORDER_INVERSION ->
                "In SillyTavern, entries with LARGER Order numbers survive token-budget pruning first and sit closer to the end of the prompt (higher LLM attention). Core rules should outrank flavor entries."

            IssueCategory.BAD_DEPTH ->
                "@Depth injects relative to the bottom of chat history (0 = latest message). Extreme depth values bury lore too far back to influence active scenes."

            IssueCategory.HIGH_SCAN_DEPTH ->
                "Scanning > 10 messages per entry pulls old, finished plotlines back into context and increases processing overhead. Optimal global scan depth is 2–6 messages."

            IssueCategory.HEAVY_ENTRY, IssueCategory.OVERSIZED_NPC ->
                "SillyTavern best practice favors atomic ~100–300 token entries so passing mentions don't consume half your World Info budget. This is advisory only—open Codex to trim or split on your own terms."

            IssueCategory.CONTRADICTION ->
                "Conflicting facts across entries confuse the LLM into hallucinating inconsistent canon. Review the proposed reconciliation carefully before applying."

            IssueCategory.REDUNDANT_ENTRY, IssueCategory.DUPLICATE_ENTRY ->
                "Duplicate entries covering the same subject fire together and waste double tokens. Review the diff to merge unique details or remove the redundant entry."

            IssueCategory.MISCATEGORIZED_TAG ->
                "This entry's bracketed title tag doesn't match its actual subject (for example, a Location or Artifact tagged as [NPC]). Updating the title keeps your Codex organized without altering Inclusion Groups."

            IssueCategory.BROAD_KEY ->
                "Generic words ('city', 'man', 'magic') or parenthetical notes ('Arthur (King)') either fire constantly on unrelated chat or fail to match natural dialogue."

            IssueCategory.NO_KEYWORDS ->
                "Non-constant entries without primary keys can never activate during chat."

            IssueCategory.BUDGET_OVERFLOW ->
                "SillyTavern caps World Info at a share of context (commonly 25%). Keeping always-on constants under 35–40% of your budget leaves plenty of room for dynamic triggers."

            IssueCategory.GREETING_OVERFLOW ->
                "In Lumiverse, enabling 'excludeGreeting' prevents heavy entries from firing on Turn 0 opening greetings before the user responds."

            IssueCategory.TOKEN_HYGIENE ->
                "Optional formatting style: prepending '----' adds a visual boundary between concatenated entries. SillyTavern already supports a global Join String setting, so this is strictly optional."

            IssueCategory.ANONYMOUS_ENTRY ->
                "Optional formatting style: SillyTavern doesn't send the entry title to the LLM, so naming the subject near the start of the body helps the model know who or what the lore describes."

            IssueCategory.CARD_LORE_MISMATCH ->
                "Linking a Character Card to its corresponding Lorebook entry keeps multi-character scenes synchronized."

            else ->
                "Optimized for ${profile.label} World Info activation accuracy and context efficiency."
        }
    }

    fun explainCrossRefRationale(mention: CrossRefMention): String {
        return if (mention.targetType == "UNCREATED_ENTITY") {
            "'${mention.sourceTitle}' mentions '${mention.matchedPhrase}', which doesn't have its own entry yet. Creating a stub spawns a clean starter entry (with empty Inclusion Group) that you can flesh out in Codex."
        } else {
            "'${mention.sourceTitle}' references '${mention.targetTitle}' ('${mention.matchedPhrase}'). Adding it as a secondary key helps related entries co-activate when appropriate."
        }
    }
}
