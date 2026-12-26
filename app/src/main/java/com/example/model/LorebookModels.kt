package com.example.model

import kotlin.math.max

enum class EntryTemplateType(
    val label: String,
    val badgeCode: String,
    val defaultPosition: Int,
    val defaultOrder: Int,
    val defaultConstant: Boolean,
    val defaultPreventRecursion: Boolean,
    val defaultSticky: Int,
    val defaultGroup: String,
    val bracketTemplate: String,
    val description: String
) {
    WORLD_RULE(
        label = "World Rule",
        badgeCode = "RULE",
        defaultPosition = 4,
        defaultOrder = 290,
        defaultConstant = true,
        defaultPreventRecursion = true,
        defaultSticky = 0,
        defaultGroup = "",
        bracketTemplate = "RULE: [Core Law / Metaphysical Constraint]. [Mechanism: how it operates in-world]. Violation WILL [immediate narrative consequence].",
        description = "System-level laws, magic limits, and immutable axioms injected at Author Note depth."
    ),
    CHARACTER(
        label = "Character",
        badgeCode = "CHAR",
        defaultPosition = 1,
        defaultOrder = 200,
        defaultConstant = false,
        defaultPreventRecursion = true,
        defaultSticky = 0,
        defaultGroup = "",
        bracketTemplate = "[ role(); personality(); background(); relationships(); age(); skills(); speech_style(); secret(); ]",
        description = "NPCs, personas, and key figures injected directly after character definitions."
    ),
    LOCATION(
        label = "Location",
        badgeCode = "LOC",
        defaultPosition = 0,
        defaultOrder = 110,
        defaultConstant = false,
        defaultPreventRecursion = false,
        defaultSticky = 0,
        defaultGroup = "",
        bracketTemplate = "[ owner(); atmosphere(); architecture_features(); history(); inhabitants(); hazards(); connected_to(); ]",
        description = "Cities, sanctuaries, districts, and landmarks that can recursively trigger local factions/NPCs."
    ),
    FACTION(
        label = "Faction",
        badgeCode = "FACT",
        defaultPosition = 1,
        defaultOrder = 130,
        defaultConstant = false,
        defaultPreventRecursion = true,
        defaultSticky = 0,
        defaultGroup = "",
        bracketTemplate = "[ purpose(); methods(); leadership(); territory(); reputation(); allies(); rivals(); signature_gear(); ]",
        description = "Orders, syndicates, houses, and institutions shaping political tension."
    ),
    ITEM(
        label = "Artifact / Item",
        badgeCode = "ITEM",
        defaultPosition = 0,
        defaultOrder = 105,
        defaultConstant = false,
        defaultPreventRecursion = true,
        defaultSticky = 0,
        defaultGroup = "",
        bracketTemplate = "[ type(); material(); powers_effect(); cost_limitation(); origin(); current_holder(); ]",
        description = "Relics, weapons, substances, and technology with concrete rules and costs."
    ),
    SCENE_EVENT(
        label = "Scene Event",
        badgeCode = "EVENT",
        defaultPosition = 3,
        defaultOrder = 100,
        defaultConstant = false,
        defaultPreventRecursion = true,
        defaultSticky = 8,
        defaultGroup = "",
        bracketTemplate = "[ event_type(); severity(); sensory_cues(); immediate_effect(); resolution_condition(); ]",
        description = "Sticky atmospheric, combat, or environmental states that persist across turns."
    ),
    DIALOGUE_PATTERN(
        label = "Dialogue & Lexicon",
        badgeCode = "DIAL",
        defaultPosition = 6,
        defaultOrder = 100,
        defaultConstant = false,
        defaultPreventRecursion = true,
        defaultSticky = 0,
        defaultGroup = "",
        bracketTemplate = "[ speaker_or_culture(); cadence(); idioms(); forbidden_phrases(); sample_lines(); ]",
        description = "Cultural idioms, cant, and voice patterns injected at Example Messages Bottom (emAfter)."
    ),
    DYNAMIC_TRIGGER(
        label = "Dynamic Trigger",
        badgeCode = "TRIG",
        defaultPosition = 3,
        defaultOrder = 100,
        defaultConstant = false,
        defaultPreventRecursion = true,
        defaultSticky = 5,
        defaultGroup = "",
        bracketTemplate = "{{char}} will instantly react to [condition] by [concrete behavioral response and consequence].",
        description = "Active instruction hooks injected at Author's Note Bottom (anAfter)."
    ),
    CONCEPT(
        label = "Concept & Lore",
        badgeCode = "LORE",
        defaultPosition = 0,
        defaultOrder = 100,
        defaultConstant = false,
        defaultPreventRecursion = false,
        defaultSticky = 0,
        defaultGroup = "",
        bracketTemplate = "[ category(); core_principle(); cultural_impact(); common_misconception(); secret_truth(); ]",
        description = "History, cosmology, biology, customs, and overarching world concepts."
    );

    companion object {
        fun fromPositionLabels(): Map<Int, String> = mapOf(
            0 to "0 • Before Character Defs (Lumiverse: before)",
            1 to "1 • After Character Defs (Lumiverse: after)",
            2 to "2 • Author's Note Top (Lumiverse: anBefore)",
            3 to "3 • Author's Note Bottom (Lumiverse: anAfter)",
            4 to "4 • At Depth (@D / Lumiverse: depth)",
            5 to "5 • Example Messages Top (Lumiverse: emBefore)",
            6 to "6 • Example Messages Bottom (Lumiverse: emAfter)",
            7 to "7 • Outlet / Pinned Marker ({{outlet::Name}})"
        )

        fun lumiversePositionKey(position: Int): String = when (position) {
            0 -> "before"
            1 -> "after"
            2 -> "anBefore"
            3 -> "anAfter"
            4 -> "depth"
            5 -> "emBefore"
            6 -> "emAfter"
            7 -> "atMarker"
            else -> "before"
        }
    }
}

/**
 * Selective Logic Gate for Secondary Keys (`keysecondary` / `secondary_keys`).
 * Internal `code` uses **Lumiverse's native `WorldBookEntryDTO` numbering**:
 * - `0` = AND ALL (all secondary keys must match)
 * - `1` = NOT ANY / NOT NONE (none of the secondary keys may match)
 * - `2` = AND ANY / OR ANY (at least one secondary key must match)
 * - `3` = NOT ALL (not all secondary keys may match simultaneously)
 *
 * When exporting/importing SillyTavern `world_info_logic` (`0=AND_ANY, 1=NOT_ALL, 2=NOT_ANY, 3=AND_ALL`),
 * use [SelectiveLogicCodec] so both Lumiverse and SillyTavern execute identical boolean logic!
 */
enum class SelectiveLogicType(
    val code: Int,
    val stCode: Int,
    val label: String,
    val description: String
) {
    AND_ALL(0, 3, "AND ALL (Lumiverse: 0 / ST: 3)", "Primary key + ALL secondary keys must match"),
    NOT_ANY(1, 2, "NOT NONE / NOT ANY (Lumiverse: 1 / ST: 2)", "Primary key matches, and NONE of secondary keys may appear"),
    AND_ANY(2, 0, "OR ANY / AND ANY (Lumiverse: 2 / ST: 0)", "Primary key + AT LEAST ONE secondary key must match"),
    NOT_ALL(3, 1, "NOT ALL (Lumiverse: 3 / ST: 1)", "Primary key matches, as long as NOT ALL secondary keys appear together");

    companion object {
        fun fromCode(code: Int): SelectiveLogicType = entries.find { it.code == code } ?: AND_ALL
        fun fromStCode(stCode: Int): SelectiveLogicType = entries.find { it.stCode == stCode } ?: AND_ANY
    }
}

object SelectiveLogicCodec {
    /** Converts internal Lumiverse `selective_logic` (0..3) to SillyTavern `world_info_logic` (0..3). */
    fun lumiverseToSt(lumiverseCode: Int): Int = SelectiveLogicType.fromCode(lumiverseCode).stCode

    /** Converts SillyTavern `world_info_logic` (0..3) to internal Lumiverse `selective_logic` (0..3). */
    fun stToLumiverse(stCode: Int): Int = SelectiveLogicType.fromStCode(stCode).code
}

enum class DreamWeaverBook(val label: String, val badge: String, val dividerTag: String, val description: String) {
    ALL("All Entries", "ALL", "", "View all entries in the Lorebook"),
    RULES("Rules Book", "RULES", "=== RULES ===", "Constant re-anchors, magic laws, narrator behavior & state trackers"),
    ATLAS("Atlas / Deep Lore", "ATLAS", "=== ATLAS ===", "Locations, nested topography, factions, artifacts & history"),
    CAST("NPC Cast Book", "CAST", "=== CAST ===", "3-Part Character splits: Identity, Presence, and Deep Secrets"),
    DYNAMICS("Dynamic Hooks", "DYN", "=== DYNAMICS ===", "Scene events, weather, combat phases, and active behavioral triggers");
}

data class STCharacterFilter(
    val isExclude: Boolean = false,
    val names: List<String> = emptyList(),
    val tags: List<String> = emptyList()
)

data class STEntry(
    val uid: Int,
    val key: List<String> = emptyList(),
    val keysecondary: List<String> = emptyList(),
    val content: String = "",
    val comment: String = "",
    val probability: Int = 100,
    val useProbability: Boolean = true,
    val depth: Int = 4,
    val group: String = "",
    val groupWeight: Int = 100,
    val groupOverride: Boolean = false, // Mutually exclusive state machine: only highest-order active entry in group injects
    val displayIndex: Int = 0,
    val disable: Boolean = false,
    val excludeRecursion: Boolean = false,
    val preventRecursion: Boolean = false,
    val delayUntilRecursion: Boolean = false, // Only activates during recursive scanning passes, never direct chat input
    val delay: Int = 0, // ST: message count delay; Lumiverse: sustained theme filter turns
    val sticky: Int = 0, // Turn persistence (3-5 for scenes, 8-12 for combat)
    val cooldown: Int = 0,
    val selective: Boolean = false,
    val selectiveLogic: Int = 0, // Lumiverse native: 0 = AND_ALL, 1 = NOT_ANY (NOT NONE), 2 = AND_ANY (OR ANY), 3 = NOT_ALL
    val useRegex: Boolean = false, // Lumiverse & CCV3 `use_regex` support for regex primary/secondary keys
    val folder: String = "", // Lumiverse native folder organization (`WorldBookEntryDTO.folder`)
    val tags: List<String> = emptyList(), // Lumiverse native entry tags (`WorldBookEntryDTO.tags`)
    val scanDepth: Int? = null,
    val matchWholeWords: Boolean? = null,
    val caseSensitive: Boolean = false,
    val constant: Boolean = false,
    val position: Int = 0, // 0=Before Char, 1=After Char, 2=AN Top, 3=AN Bottom, 4=At Depth, 5=Examples Top, 6=Examples Bottom, 7=Outlet
    val order: Int = 100, // Priority ordering (`order_value` in Lumiverse, `order` / `insertion_order` in ST)
    val addMemo: Boolean = true,
    val triggers: List<String> = emptyList(),
    val characterFilter: STCharacterFilter = STCharacterFilter(),
    val outletName: String = "",
    val vectorized: Boolean = false,
    val ignoreBudget: Boolean = false,
    val useGroupScoring: Boolean = false,
    val excludeGreeting: Boolean = false, // Lumiverse / ST: Prevents heavy entries from bloating turn 1 greeting
    val role: String = "", // "system", "user", "assistant" for depth injection
    // Extended metadata for Scene Event & UI classification
    val sceneEventType: String = "",
    val sceneSeverity: String = "",
    val activeInstructionEnabled: Boolean = false,
    // Raw passthrough JSON for unmapped vendor extensions (F-11)
    val rawExtensionsJson: String = "{}"
) {
    fun estimateTokens(): Int {
        if (isSectionDivider() || content.isBlank()) return 0
        return max(1, (content.length + 3) / 4)
    }

    /**
     * Resolves the module-specific bracket tag (e.g., [Magic], [Rules], [Locations], [Factions], [NPC], [Lore], [Secrets], [Culture], [Speech], [Flora/Fauna]).
     */
    fun detectModuleTag(): String {
        val trimmed = comment.trim()
        val bracketMatch = Regex("""^\[([A-Za-z0-9_/\- ]{2,24})\]""").find(trimmed)
        if (bracketMatch != null) {
            val inside = bracketMatch.groupValues[1].trim()
            val lower = inside.lowercase()
            return when {
                lower == "magic" || lower.startsWith("magic") || lower.contains("ritual") || lower.contains("spell") -> "[Magic]"
                lower == "rules" || lower == "rule" || lower == "sys" || lower == "law" -> "[Rules]"
                lower == "locations" || lower == "location" || lower == "loc" -> "[Locations]"
                lower == "factions" || lower == "faction" || lower == "fac" -> "[Factions]"
                lower == "npc" || lower == "char" || lower == "character" -> "[NPC]"
                lower == "secrets" || lower == "secret" -> "[Secrets]"
                lower == "culture" || lower == "society" -> "[Culture]"
                lower == "speech" || lower == "lexicon" || lower == "dial" -> "[Speech]"
                lower == "lore" || lower == "history" -> "[Lore]"
                lower == "items" || lower == "item" -> "[Items]"
                lower.contains("flora") || lower.contains("fauna") -> "[Flora/Fauna]"
                lower == "dynamics" || lower == "evt" || lower == "event" -> "[Dynamics]"
                lower == "hazards" || lower == "hazard" -> "[Hazards]"
                else -> "[$inside]"
            }
        }
        val lowerGroup = group.lowercase()
        val lowerFolder = folder.lowercase()
        when {
            lowerGroup.contains("magic") || lowerFolder.contains("magic") -> return "[Magic]"
            lowerGroup.contains("rule") || lowerFolder.contains("rule") || lowerGroup.contains("law") -> return "[Rules]"
            lowerGroup.contains("locat") || lowerFolder.contains("locat") -> return "[Locations]"
            lowerGroup.contains("fact") || lowerFolder.contains("fact") -> return "[Factions]"
            lowerGroup.contains("npc") || lowerFolder.contains("npc") || lowerGroup.contains("char") -> return "[NPC]"
            lowerGroup.contains("secret") || lowerFolder.contains("secret") -> return "[Secrets]"
            lowerGroup.contains("cult") || lowerFolder.contains("cult") -> return "[Culture]"
            lowerGroup.contains("speech") || lowerFolder.contains("speech") || lowerGroup.contains("lexic") -> return "[Speech]"
            lowerGroup.contains("flora") || lowerFolder.contains("flora") || lowerGroup.contains("fauna") -> return "[Flora/Fauna]"
            lowerGroup.contains("item") || lowerFolder.contains("item") -> return "[Items]"
            lowerGroup.contains("hazard") || lowerFolder.contains("hazard") -> return "[Hazards]"
            lowerGroup.contains("dynam") || lowerFolder.contains("dynam") -> return "[Dynamics]"
        }
        return when (classifyType()) {
            EntryTemplateType.WORLD_RULE -> "[Rules]"
            EntryTemplateType.CHARACTER -> "[NPC]"
            EntryTemplateType.LOCATION -> "[Locations]"
            EntryTemplateType.FACTION -> "[Factions]"
            EntryTemplateType.ITEM -> "[Items]"
            EntryTemplateType.SCENE_EVENT, EntryTemplateType.DYNAMIC_TRIGGER -> "[Dynamics]"
            EntryTemplateType.DIALOGUE_PATTERN -> "[Speech]"
            EntryTemplateType.CONCEPT -> "[Lore]"
        }
    }

    /**
     * Resolves the native Lumiverse `folder` name for this entry (`WorldBookEntryDTO.folder`).
     * Uses explicit [folder] if set, otherwise maps cleanly from the module taxonomy.
     */
    fun resolvedLumiverseFolder(): String {
        if (folder.isNotBlank()) return folder.trim()
        return when (detectModuleTag()) {
            "[Rules]" -> "01. Systems & Rules"
            "[Magic]" -> "01. Systems & Magic"
            "[NPC]" -> "02. Cast & NPCs"
            "[Locations]" -> "03. Atlas & Locations"
            "[Factions]" -> "04. Factions & Orders"
            "[Items]" -> "04. Artifacts & Items"
            "[Lore]" -> "05. World Lore & History"
            "[Secrets]" -> "05. Secrets & Rumors"
            "[Culture]" -> "05. Culture & Society"
            "[Speech]" -> "06. Lexicon & Speech"
            "[Flora/Fauna]" -> "07. Flora, Fauna & Beasts"
            "[Dynamics]", "[Hazards]" -> "08. Dynamic Events & Hazards"
            else -> "05. World Lore & History"
        }
    }

    /**
     * Resolves the native Lumiverse `tags` list for this entry (`WorldBookEntryDTO.tags`).
     */
    fun resolvedLumiverseTags(): List<String> {
        val modTag = detectModuleTag().removePrefix("[").removeSuffix("]").trim().lowercase()
        val base = mutableListOf(modTag)
        if (group.isNotBlank()) {
            val cleanGroup = group.removePrefix("[").removeSuffix("]").trim().lowercase()
            if (cleanGroup !in base) base.add(cleanGroup)
        }
        if (constant) base.add("constant")
        if (sticky > 0) base.add("sticky")
        return (tags + base).map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    }

    /**
     * Lumiverse 0-token folder divider check (e.g., "=== RULES ===", "═══ 01. SYSTEMS & RULES ═══").
     */
    fun isSectionDivider(): Boolean {
        val trimmed = comment.trim()
        if ((trimmed.startsWith("===") && trimmed.endsWith("===")) ||
            (trimmed.startsWith("═══") && trimmed.endsWith("═══")) ||
            (trimmed.startsWith("───") && trimmed.endsWith("───"))
        ) {
            return true
        }
        return disable && key.isEmpty() && keysecondary.isEmpty() && content.isBlank() &&
            (trimmed.contains("═══") || trimmed.contains("===") || trimmed.contains("BOOK I", ignoreCase = true))
    }

    /**
     * Returns the logical 1..5 folder section index for sorting dividers right above their matching entries:
     * 1 = Systems & Rules ([SYS], [STATE])
     * 2 = Cast & NPCs ([NPC])
     * 3 = Atlas & Locations ([LOC])
     * 4 = Factions & Items ([FAC], [ITEM])
     * 5 = Lore & Events ([LORE], [EVT])
     */
    fun folderSectionIndex(): Int {
        if (isSectionDivider()) {
            val c = comment.uppercase()
            return when {
                c.contains("01.") || c.contains("BOOK I:") || c.contains("SYSTEM") || c.contains("RULE") -> 1
                c.contains("02.") || c.contains("BOOK III:") || c.contains("CAST") || c.contains("NPC") -> 2
                c.contains("03.") || c.contains("BOOK II:") || c.contains("ATLAS") || c.contains("LOCATION") -> 3
                c.contains("04.") || c.contains("FACTION") || c.contains("ITEM") -> 4
                c.contains("05.") || c.contains("LORE") || c.contains("EVENT") -> 5
                else -> 1
            }
        }
        return when (detectCategoryTag()) {
            LoreCategoryTag.SYS, LoreCategoryTag.STATE -> 1
            LoreCategoryTag.NPC -> 2
            LoreCategoryTag.LOC -> 3
            LoreCategoryTag.FAC, LoreCategoryTag.ITEM -> 4
            LoreCategoryTag.LORE, LoreCategoryTag.EVT -> 5
        }
    }

    /**
     * Validates whether content starts with the Lumiverse / ST four-dash token boundary delimiter.
     */
    fun hasFourDashDelimiter(): Boolean {
        val firstLine = content.trimStart().lineSequence().firstOrNull().orEmpty()
        return firstLine.startsWith("----")
    }

    /**
     * Categorizes this entry into the 3-Book "Dream Weaver" architecture.
     */
    fun dreamWeaverBook(): DreamWeaverBook {
        val lowerComment = comment.lowercase()
        val lowerContent = content.lowercase()
        val lowerGroup = group.lowercase()

        if (lowerComment.contains("=== rules ===") || constant && position == 4 || lowerGroup == "foundation" || lowerGroup == "rules" || lowerComment.startsWith("rule:")) {
            return DreamWeaverBook.RULES
        }
        if (lowerComment.contains("=== cast ===") || lowerGroup == "characters" || lowerGroup == "cast" || lowerGroup.contains("npc") ||
            lowerContent.contains("part 1: identity") || lowerContent.contains("part 2: presence") || lowerContent.contains("part 3: secrets") ||
            classifyType() == EntryTemplateType.CHARACTER
        ) {
            return DreamWeaverBook.CAST
        }
        if (lowerComment.contains("=== dynamics ===") || sticky >= 4 || activeInstructionEnabled || classifyType() == EntryTemplateType.SCENE_EVENT || classifyType() == EntryTemplateType.DYNAMIC_TRIGGER) {
            return DreamWeaverBook.DYNAMICS
        }
        return DreamWeaverBook.ATLAS
    }

    fun classifyType(): EntryTemplateType {
        val lowerTitle = comment.lowercase()
        val lowerContent = content.lowercase()
        val lowerGroup = group.lowercase()

        if (constant && position == 4 || lowerContent.startsWith("rule:") || lowerTitle.contains("[sys]") || lowerTitle.contains("[rule]") || lowerGroup == "foundation" || lowerGroup == "law") {
            return EntryTemplateType.WORLD_RULE
        }
        if (activeInstructionEnabled || lowerContent.contains("will instantly") || lowerTitle.contains("trigger")) {
            return EntryTemplateType.DYNAMIC_TRIGGER
        }
        if (sceneEventType.isNotEmpty() || sticky >= 6 && position == 3 || lowerGroup == "events" || lowerTitle.contains("event:") || lowerTitle.contains("[evt]")) {
            return EntryTemplateType.SCENE_EVENT
        }
        if (lowerTitle.contains("[npc]") || lowerTitle.contains("[char]") || lowerTitle.contains("[character]") || lowerContent.contains("(character)") || lowerContent.contains("role(") || lowerContent.contains("personality(") || lowerGroup == "characters" || lowerGroup == "cast" || position == 1 && !lowerGroup.contains("faction") && !lowerTitle.contains("[fac]")) {
            return EntryTemplateType.CHARACTER
        }
        if (lowerTitle.contains("[fac]") || lowerTitle.contains("[faction]") || lowerContent.contains("leadership(") || lowerContent.contains("territory(") || lowerGroup == "factions" || lowerTitle.contains("synod") || lowerTitle.contains("guild") || lowerTitle.contains("order") || lowerTitle.contains("house")) {
            return EntryTemplateType.FACTION
        }
        if (lowerTitle.contains("[loc]") || lowerTitle.contains("[location]") || lowerContent.contains("atmosphere(") || lowerContent.contains("inhabitants(") || lowerGroup == "locations" || lowerTitle.contains("city") || lowerTitle.contains("district") || lowerTitle.contains("sanctum") || lowerTitle.contains("spire")) {
            return EntryTemplateType.LOCATION
        }
        if (lowerTitle.contains("[item]") || lowerTitle.contains("[artifact]") || lowerContent.contains("material(") || lowerContent.contains("powers_effect(") || lowerGroup == "objects" || lowerGroup == "items") {
            return EntryTemplateType.ITEM
        }
        if (position == 2 || position == 5 || position == 6 || lowerGroup == "lexicon" || lowerContent.contains("idioms(") || lowerContent.contains("cadence(")) {
            return EntryTemplateType.DIALOGUE_PATTERN
        }
        return EntryTemplateType.CONCEPT
    }

    fun applyTemplateDefaults(type: EntryTemplateType): STEntry = copy(
        position = type.defaultPosition,
        order = type.defaultOrder,
        constant = type.defaultConstant,
        preventRecursion = type.defaultPreventRecursion,
        sticky = type.defaultSticky,
        group = if (group.isBlank()) type.defaultGroup else group
    )

    /**
     * Detects the 8-category taxonomy tag for this entry (Primary prefix detection + Fallback inference).
     * Never mutates entry.comment.
     */
    /**
     * Detects the 8-category taxonomy tag for this entry (Primary prefix detection + Fallback inference).
     * Never mutates entry.comment.
     */
    fun detectCategoryTag(): LoreCategoryTag {
        val modTag = detectModuleTag()
        return when (modTag) {
            "[Rules]", "[Magic]" -> LoreCategoryTag.SYS
            "[NPC]" -> LoreCategoryTag.NPC
            "[Locations]" -> LoreCategoryTag.LOC
            "[Factions]" -> LoreCategoryTag.FAC
            "[Items]" -> LoreCategoryTag.ITEM
            "[Dynamics]", "[Hazards]" -> LoreCategoryTag.EVT
            "[Lore]", "[Culture]", "[Secrets]", "[Speech]", "[Flora/Fauna]" -> LoreCategoryTag.LORE
            else -> when (classifyType()) {
                EntryTemplateType.WORLD_RULE -> LoreCategoryTag.SYS
                EntryTemplateType.CHARACTER -> LoreCategoryTag.NPC
                EntryTemplateType.LOCATION -> LoreCategoryTag.LOC
                EntryTemplateType.FACTION -> LoreCategoryTag.FAC
                EntryTemplateType.ITEM -> LoreCategoryTag.ITEM
                EntryTemplateType.SCENE_EVENT, EntryTemplateType.DYNAMIC_TRIGGER -> LoreCategoryTag.EVT
                else -> LoreCategoryTag.LORE
            }
        }
    }

    /**
     * Strips any existing `[TAG]`, Emoji `👤 NPC:`, Slash Tree `NPC / `, legacy `RULE: 1)`,
     * or multi-bracket Lumiverse prefixes (`[...] [World]`) from `comment`
     * so titles can be cleanly switched between Plain, Bracketed, Emoji, and Slash Tree formats.
     */
    fun stripTaxonomyPrefix(): String {
        var result = comment.trim()
        // Strip repeated leading bracket tags like "[Magic] ", "[Rules] ", "[Locations] ", "[NPC] ", "[Character] "
        val leadingBracketsRegex = Regex("""^(?:\[[^\]]{1,24}\]\s*)+""", RegexOption.IGNORE_CASE)
        result = result.replace(leadingBracketsRegex, "")
        // Strip emoji prefixes like "👤 NPC: ", "✨ MAGIC: ", "⚖️ RULES: " or "🔵 SYS: "
        val emojiPrefixRegex = Regex("""^(?:[🔵🩵🟣🟢🟠⚔️📜🎲✨⚖️👤📍🏛️🗝️🎭💬🌿⚠️]\s*[A-Za-z0-9_/\- ]{2,20}\s*:\s*)""")
        result = result.replace(emojiPrefixRegex, "")
        LoreCategoryTag.entries.forEach { cat ->
            val emojiPrefix = "${cat.emoji} ${cat.code}:"
            if (result.startsWith(emojiPrefix, ignoreCase = true)) {
                result = result.substring(emojiPrefix.length).trimStart()
            }
        }
        // Strip tree prefixes like "NPC / ", "MAGIC / ", "RULES / "
        val treeRegex = Regex("""^(?:SYS|RULE|RULES|STATE|NPC|LOC|LOCATIONS|FAC|FACTIONS|ITEM|ITEMS|LORE|EVT|MAGIC|SECRETS|CULTURE|SPEECH|HAZARDS|DYNAMICS)\s*/\s*""", RegexOption.IGNORE_CASE)
        result = result.replace(treeRegex, "")
        // Strip legacy "RULE: 1) ", "RULE: ", "EVENT: ", "TRIGGER: "
        val legacyPrefixRegex = Regex("""^(?:RULE|EVENT|TRIGGER|LAW|SYSTEM)\s*:\s*(?:\d+[\)\.]\s*)?""", RegexOption.IGNORE_CASE)
        result = result.replace(legacyPrefixRegex, "")
        // Strip leading numbered prefix like "1) " if left over
        result = result.replace(Regex("""^\d+\)\s+"""), "").trim()
        return result.ifBlank { "Entry #$uid" }
    }

    /**
     * Extracts the core proper-noun entity name from `comment` (without category prefix,
     * ` — 1. Identity` sub-part suffix, or `(30%)` probability badge).
     */
    fun extractCoreEntityName(): String {
        val base = stripTaxonomyPrefix()
        return base
            .substringBefore(" — ")
            .substringBefore(" / ")
            .replace(Regex("""\s*\(\d+%\)\s*$"""), "")
            .trim()
            .ifBlank { base }
    }

    /**
     * Non-destructively formats `comment` according to `enableSmartNaming` and `namingStyle`.
     */
    fun formatTitleWithTaxonomy(
        enableSmartNaming: Boolean,
        style: NamingTaxonomyStyle
    ): String {
        if (isSectionDivider()) return comment
        val modTag = detectModuleTag()
        val rawBody = stripTaxonomyPrefix()
        // Normalize tree separators vs em-dash separators in body
        val parts = rawBody
            .replace(Regex("""\s*\(\d+%\)\s*$"""), "")
            .split(Regex("""\s*(?:—|/)\s*"""))
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val probSuffix = if (probability in 1..99 && (modTag == "[Dynamics]" || group.isNotBlank())) {
            " (${probability}%)"
        } else {
            ""
        }

        if (!enableSmartNaming) {
            return parts.joinToString(" — ") + probSuffix
        }

        val tagCode = modTag.removePrefix("[").removeSuffix("]").trim()
        val emoji = when (modTag) {
            "[Magic]" -> "✨"
            "[Rules]" -> "⚖️"
            "[NPC]" -> "👤"
            "[Locations]" -> "📍"
            "[Factions]" -> "🏛️"
            "[Lore]" -> "📜"
            "[Secrets]" -> "🗝️"
            "[Culture]" -> "🎭"
            "[Speech]" -> "💬"
            "[Flora/Fauna]" -> "🌿"
            "[Items]" -> "⚔️"
            "[Dynamics]" -> "🎲"
            "[Hazards]" -> "⚠️"
            else -> "📜"
        }

        return when (style) {
            NamingTaxonomyStyle.BRACKETED -> {
                "$modTag ${parts.joinToString(" — ")}$probSuffix"
            }
            NamingTaxonomyStyle.EMOJI -> {
                "$emoji $tagCode: ${parts.joinToString(" — ")}$probSuffix"
            }
            NamingTaxonomyStyle.TREE -> {
                "$tagCode / ${parts.joinToString(" / ")}$probSuffix"
            }
        }
    }

    /**
     * Quick Activation Mode Toggle: cycles between Constant -> Keyword -> Vectorized.
     */
    fun cycleActivationMode(): STEntry {
        return when {
            constant -> copy(constant = false, vectorized = false)
            !vectorized -> copy(constant = false, vectorized = true)
            else -> copy(constant = true, vectorized = false)
        }
    }

    /**
     * Returns a clean 1-line preview of `content`, stripping leading `----` delimiter lines.
     */
    fun stripDelimiterPreview(): String {
        return content
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("----") }
            .joinToString(" ")
            .ifBlank { "(Empty divider / 0-token header)" }
    }

    /**
     * Feature 1 ("Stop Sending Anonymous Entries"):
     * Checks if this entry's content completely omits its own entity name or primary trigger keys.
     * Since SillyTavern & Lumiverse do NOT send `entry.comment` (the title) to the LLM, an entry whose body
     * only says "He is a tall man with a scar..." without ever naming the character/place leaves the AI
     * guessing who or what the injected lore is about.
     *
     * Avoids false positives by checking if:
     * - The entry already has `[Entity:` or `name(` or `title(`
     * - Or any significant word (>= 4 chars) from the entity name or `key` appears in `content`.
     */
    fun isAnonymousEntry(): Boolean {
        if (isSectionDivider() || disable || content.isBlank()) return false
        val cat = detectCategoryTag()
        if (cat == LoreCategoryTag.SYS || cat == LoreCategoryTag.STATE || cat == LoreCategoryTag.EVT) return false
        val entityName = extractCoreEntityName()
        if (entityName.length < 3) return false
        if (content.contains("[Entity:", ignoreCase = true) ||
            content.contains("name(", ignoreCase = true) ||
            content.contains("title(", ignoreCase = true)
        ) {
            return false
        }

        val stopWords = setOf(
            "the", "and", "for", "with", "from", "into", "over", "under", "upon",
            "part", "tier", "book", "rule", "lore", "item", "city", "area", "zone"
        )
        val leafEntity = if (entityName.contains(">")) entityName.substringAfterLast(">").trim() else entityName
        val significantTokens = (
            leafEntity.split(Regex("[^A-Za-z0-9']+")) +
                key.flatMap { it.split(Regex("[^A-Za-z0-9']+")) }
            )
            .map { it.trim() }
            .filter { it.length >= 4 && it.lowercase() !in stopWords }
            .distinct()

        if (significantTokens.isEmpty()) return false
        val mentionsOwnName = significantTokens.any { token ->
            content.contains(token, ignoreCase = true)
        }
        return !mentionsOwnName
    }

    /**
     * Auto-injects `[Entity: Name (Category)]` immediately after `----` so the LLM always knows
     * which character, location, faction, or item the lore block describes.
     */
    fun autoContextualizeContent(): String {
        if (!isAnonymousEntry()) return content
        val cat = detectCategoryTag()
        val entityName = extractCoreEntityName()
        val headerLine = "[Entity: $entityName (${cat.label})]"
        val trimmed = content.trimStart()
        return if (trimmed.startsWith("----")) {
            val afterDashes = trimmed.removePrefix("----").trimStart()
            "----\n$headerLine\n$afterDashes"
        } else {
            "----\n$headerLine\n$trimmed"
        }
    }

    /**
     * Maps this entry's numeric `order` (priority) into one of the 6 Kanban Priority Tiers.
     */
    fun kanbanPriorityTier(): KanbanPriorityTier = KanbanPriorityTier.fromOrder(order)

    companion object {
        /**
         * Generates the 5 standardized 0-token Visual Folder Divider entries (`disable = true`, `key = []`, `content = ""`)
         * with tiered `order` values (`100`, `80`, `60`, `40`, `20`).
         */
        fun buildSectionHeaderEntries(startingUid: Int = 9000): List<STEntry> {
            val headers = listOf(
                Triple("═══ 01. SYSTEMS & RULES ═══", 100, "foundation"),
                Triple("═══ 02. CAST & NPCS ═══", 80, "characters"),
                Triple("═══ 03. ATLAS & LOCATIONS ═══", 60, "locations"),
                Triple("═══ 04. FACTIONS & ITEMS ═══", 40, "factions"),
                Triple("═══ 05. LORE & EVENTS ═══", 20, "events")
            )
            return headers.mapIndexed { idx, (title, orderVal, grp) ->
                STEntry(
                    uid = startingUid + idx,
                    key = emptyList(),
                    keysecondary = emptyList(),
                    comment = title,
                    content = "",
                    constant = false,
                    disable = true,
                    order = orderVal,
                    position = 0,
                    group = grp,
                    displayIndex = idx
                )
            }
        }

        /**
         * Generates the 3 Dream Weaver 0-token Book Divider entries (`=== RULES ===`, `=== ATLAS ===`, `=== CAST ===`).
         */
        fun buildDreamWeaverHeaderEntries(startingUid: Int = 9100): List<STEntry> {
            val headers = listOf(
                Triple("=== BOOK I: WORLD RULES & MECHANICS ===", 95, "foundation"),
                Triple("=== BOOK II: ATLAS, FACTIONS & LORE ===", 65, "locations"),
                Triple("=== BOOK III: DRAMATIS PERSONAE (CAST) ===", 85, "characters")
            )
            return headers.mapIndexed { idx, (title, orderVal, grp) ->
                STEntry(
                    uid = startingUid + idx,
                    key = emptyList(),
                    keysecondary = emptyList(),
                    comment = title,
                    content = "",
                    constant = false,
                    disable = true,
                    order = orderVal,
                    position = 0,
                    group = grp,
                    displayIndex = idx
                )
            }
        }
    }
}

/**
 * Naming Style Selector for the 3-Layer Entry Naming Taxonomy.
 */
enum class NamingTaxonomyStyle(
    val code: String,
    val label: String,
    val example: String
) {
    BRACKETED("bracketed", "Bracketed [TAG]", "[NPC] John Doe — 1. Identity"),
    EMOJI("emoji", "Emoji Prefix", "👤 NPC: John Doe — 1. Identity"),
    TREE("tree", "Slash Tree", "NPC / John Doe / 1. Identity")
}

/**
 * Standardized 8-Category Taxonomy & Color Mapping for Color-Coded Entry Cards and Top Filter Bar.
 */
enum class LoreCategoryTag(
    val code: String,
    val label: String,
    val filterPillLabel: String,
    val emoji: String,
    val hexColor: Long,
    val roleDescription: String
) {
    SYS(
        code = "SYS",
        label = "System / Rule",
        filterPillLabel = "🔵 Rules",
        emoji = "🔵",
        hexColor = 0xFF3B82F6L, // Electric Blue
        roleDescription = "World laws, narrator directives, constants"
    ),
    STATE(
        code = "STATE",
        label = "State / Tracker",
        filterPillLabel = "🩵 State",
        emoji = "🩵",
        hexColor = 0xFF06B6D4L, // Cyan / Teal
        roleDescription = "Dynamic variable trackers, JSON stat blocks, outlets"
    ),
    NPC(
        code = "NPC",
        label = "Character",
        filterPillLabel = "🟣 NPCs",
        emoji = "👤",
        hexColor = 0xFFA855F7L, // Purple / Violet
        roleDescription = "Characters, identity stubs, presence & secrets"
    ),
    LOC(
        code = "LOC",
        label = "Location",
        filterPillLabel = "🟢 Locations",
        emoji = "📍",
        hexColor = 0xFF10B981L, // Emerald Green
        roleDescription = "Locations, regions, rooms & breadcrumb hierarchies"
    ),
    FAC(
        code = "FAC",
        label = "Faction",
        filterPillLabel = "🟠 Factions",
        emoji = "🏛️",
        hexColor = 0xFFF97316L, // Amber / Orange
        roleDescription = "Factions, guilds, corporations, religions"
    ),
    ITEM(
        code = "ITEM",
        label = "Item / Artifact",
        filterPillLabel = "⚔️ Items",
        emoji = "⚔️",
        hexColor = 0xFFEAB308L, // Gold / Yellow
        roleDescription = "Weapons, artifacts, vehicles, consumables"
    ),
    LORE(
        code = "LORE",
        label = "World Lore",
        filterPillLabel = "📜 Lore",
        emoji = "📜",
        hexColor = 0xFF64748BL, // Slate / Silver
        roleDescription = "History, magic systems, species, cultures"
    ),
    EVT(
        code = "EVT",
        label = "Dynamic Event",
        filterPillLabel = "🎲 Events",
        emoji = "🎲",
        hexColor = 0xFFF43F5EL, // Crimson / Rose
        roleDescription = "Dynamic events, random encounters, weather, plot twists"
    );

    val borderColorHex: Long get() = hexColor
    val bgTintHex: Long get() = (0x1F000000L or (hexColor and 0x00FFFFFFL))
}

/**
 * Feature 2: The "6-Tier Priority" Kanban Board.
 * Maps abstract Insertion Order (`order`: 0–1000) into 6 intuitive, human-readable priority lanes.
 */
enum class KanbanPriorityTier(
    val tierNumber: Int,
    val title: String,
    val badgeRange: String,
    val defaultOrder: Int,
    val defaultPosition: Int,
    val defaultDepth: Int,
    val hexColor: Long,
    val description: String
) {
    TIER_1_FLAVOR(
        tierNumber = 1,
        title = "Tier 1: Flavor",
        badgeRange = "Order 10–25",
        defaultOrder = 20,
        defaultPosition = 0,
        defaultDepth = 4,
        hexColor = 0xFF64748BL,
        description = "Atmospheric flavor, background rumors & low-priority color"
    ),
    TIER_2_MINOR_LORE(
        tierNumber = 2,
        title = "Tier 2: Minor Lore",
        badgeRange = "Order 30–45",
        defaultOrder = 38,
        defaultPosition = 0,
        defaultDepth = 4,
        hexColor = 0xFFEAB308L,
        description = "Items, historical context, NPC Identity stubs & lexicon"
    ),
    TIER_3_FACTIONS_PLACES(
        tierNumber = 3,
        title = "Tier 3: Factions & Places",
        badgeRange = "Order 50–65",
        defaultOrder = 58,
        defaultPosition = 0,
        defaultDepth = 4,
        hexColor = 0xFF10B981L,
        description = "Active locations, guilds, regional politics & architecture"
    ),
    TIER_4_ACTIVE_CAST(
        tierNumber = 4,
        title = "Tier 4: Active Cast",
        badgeRange = "Order 70–85",
        defaultOrder = 78,
        defaultPosition = 1,
        defaultDepth = 4,
        hexColor = 0xFFA855F7L,
        description = "NPC physical presence, voice mannerisms & triggered secrets"
    ),
    TIER_5_SCENE_COMBAT(
        tierNumber = 5,
        title = "Tier 5: Scene & Combat State",
        badgeRange = "Order 90–99",
        defaultOrder = 94,
        defaultPosition = 4,
        defaultDepth = 2,
        hexColor = 0xFF06B6D4L,
        description = "Dynamic state trackers, active hazards & combat triggers"
    ),
    TIER_6_NUCLEAR_CORE_RULES(
        tierNumber = 6,
        title = "Tier 6: Nuclear / Core Rules",
        badgeRange = "Order 100+",
        defaultOrder = 120,
        defaultPosition = 4,
        defaultDepth = 1,
        hexColor = 0xFF3B82F6L,
        description = "Unbreakable world laws, narrator directives & core constants"
    );

    val label: String get() = title
    val orderRangeLabel: String get() = badgeRange
    val shortBadge: String get() = "T$tierNumber: $badgeRange"
    val orderRange: IntRange
        get() = when (this) {
            TIER_1_FLAVOR -> 0..27
            TIER_2_MINOR_LORE -> 28..47
            TIER_3_FACTIONS_PLACES -> 48..67
            TIER_4_ACTIVE_CAST -> 68..87
            TIER_5_SCENE_COMBAT -> 88..99
            TIER_6_NUCLEAR_CORE_RULES -> 100..1000
        }
    val subtitle: String get() = description
    val borderColorHex: Long get() = hexColor
    val bgTintHex: Long get() = (0x1F000000L or (hexColor and 0x00FFFFFFL))

    companion object {
        val TIER_6_NUCLEAR_RULES: KanbanPriorityTier get() = TIER_6_NUCLEAR_CORE_RULES

        fun fromOrder(order: Int): KanbanPriorityTier = when {
            order < 28 -> TIER_1_FLAVOR
            order < 48 -> TIER_2_MINOR_LORE
            order < 68 -> TIER_3_FACTIONS_PLACES
            order < 88 -> TIER_4_ACTIVE_CAST
            order < 100 -> TIER_5_SCENE_COMBAT
            else -> TIER_6_NUCLEAR_CORE_RULES
        }
    }
}

data class STSettings(
    val scanDepth: Int = 4,
    val tokenBudget: Int = 3000,
    val contextPercent: Int = 25, // SillyTavern `world_info_budget` (% of context window, default 25%)
    val budgetCap: Int = 0,       // SillyTavern `world_info_budget_cap` (0 = uncapped, or fixed token cap)
    val contextWindowTokens: Int = 16384, // Target context window for % budget evaluation
    val recursiveScanning: Boolean = true,
    val caseInsensitiveKeys: Boolean = true,
    val matchWholeWords: Boolean = true,
    val useRomanNumerals: Boolean = false
) {
    fun effectiveTokenCeiling(fallbackTokenBudget: Int = tokenBudget): Int {
        val fromPercent = (contextWindowTokens * contextPercent.coerceIn(5, 100)) / 100
        return if (budgetCap > 0) minOf(fromPercent, budgetCap) else maxOf(fallbackTokenBudget, fromPercent)
    }
}

data class STLorebookRoot(
    val name: String = "Untitled Lorebook",
    val description: String = "",
    val scanDepth: Int = 4,
    val tokenBudget: Int = 3000,
    val recursiveScanning: Boolean = true,
    val entries: List<STEntry> = emptyList(),
    val settings: STSettings = STSettings()
) {
    fun effectiveTokenCeiling(): Int = settings.effectiveTokenCeiling(tokenBudget)
}

data class KeywordValidationWarning(
    val keyword: String,
    val reason: String
)

object LoreKeywordValidator {
    val BROAD_KEYS = setOf(
        "the", "a", "an", "he", "she", "they", "it", "man", "woman", "person",
        "city", "town", "world", "magic", "sword", "weapon", "house", "room",
        "day", "night", "time", "dark", "light", "good", "bad", "war", "king",
        "queen", "lord", "lady", "god", "place", "thing", "item", "secret",
        "talk", "speak", "look", "walk", "run", "fight", "attack", "blood"
    )

    fun findBroadKeywords(keys: List<String>): List<String> {
        return keys.filter { k ->
            val trimmed = k.trim().lowercase()
            trimmed.length <= 2 || trimmed in BROAD_KEYS
        }
    }

    fun validateKeywords(keys: List<String>): List<KeywordValidationWarning> {
        return findBroadKeywords(keys).map { k ->
            val trimmed = k.trim()
            val reason = if (trimmed.length <= 2) {
                "2 chars or fewer — triggers almost every turn"
            } else {
                "Common noun/pronoun — may cause false-positive context bloat"
            }
            KeywordValidationWarning(keyword = trimmed, reason = reason)
        }
    }
}

/**
 * Native Lumiverse / SillyTavern Sort Options for the Codex Directory.
 */
enum class LorebookSortOption(val label: String, val shortLabel: String) {
    CATEGORY_AND_PRIORITY("Category Folders & Priority (Recommended)", "Category & Priority"),
    PRIORITY_DESC("Priority / Order (High → Low)", "Priority ↓"),
    PRIORITY_ASC("Priority / Order (Low → High)", "Priority ↑"),
    TITLE_ASC("Title / Name (A → Z)", "Title A→Z"),
    TITLE_DESC("Title / Name (Z → A)", "Title Z→A"),
    TOKENS_DESC("Token Size (Largest → Smallest)", "Tokens ↓"),
    TOKENS_ASC("Token Size (Smallest → Largest)", "Tokens ↑"),
    UID_ASC("Entry UID (# Low → High)", "UID # ↑")
}

/**
 * Native Lumiverse / SillyTavern Status & Activation Mode Filter for the Codex Directory.
 */
enum class LorebookStatusFilter(val label: String, val shortLabel: String) {
    ALL("All Entries", "All Status"),
    ENABLED_ONLY("Enabled Only (ON)", "ON Only"),
    DISABLED_ONLY("Disabled Only (OFF)", "OFF Only"),
    CONSTANT_ONLY("🔵 Constant (Always Active)", "🔵 Constant"),
    KEYWORD_ONLY("🟢 Keyword Triggered", "🟢 Keyword"),
    VECTOR_ONLY("🔗 Vectorized Only", "🔗 Vector")
}

