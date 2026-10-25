package com.example.model

import java.util.UUID

/**
 * Target Platform selection for Lorebook creation and export.
 */
enum class TargetPlatform(
    val id: String,
    val label: String,
    val badge: String,
    val description: String
) {
    LUMIVERSE_NATIVE(
        id = "lumiverse_native",
        label = "Lumiverse Native",
        badge = "LUMI",
        description = "World Books format with scoped variables ({{@var}}), outlets, <wi-exclude>, and inclusion groups"
    ),
    LUMIVERSE_LORE_RECALL(
        id = "lumiverse_lore_recall",
        label = "Lumiverse + Lore Recall",
        badge = "RECALL",
        description = "Semantic vector retrieval fallback alongside deterministic primary/secondary keyword triggers"
    ),
    SILLYTAVERN_V2_V3(
        id = "sillytavern_v2_v3",
        label = "SillyTavern V2/V3",
        badge = "ST V2/3",
        description = "Standard SillyTavern World Info JSON with dictionary-keyed entries and selective logic gates"
    )
}

/**
 * Creation Wizard configuration containing baseline and toggleable advanced modules.
 * Toggles govern dynamic LLM prompt assembly and generated entry mechanics.
 */
data class CreationWizardConfig(
    // Step 1: Core Setup (Always Visible)
    val targetPlatform: TargetPlatform = TargetPlatform.LUMIVERSE_NATIVE,
    val sourceText: String = "",
    val enableTokenDiet: Boolean = true, // Token Diet / Bloat Compressor: strips flowery prose into dense ---- delimited attribute blocks

    // Step 2: Collapsible Advanced Architecture Toggles
    val showAdvancedPanel: Boolean = false,

    // Toggle 1: 3-Book "Dream Weaver" Split
    val enableThreeBookSplit: Boolean = false,

    // Toggle 2: 3-Part NPC Splitter
    val enableNpcSplit: Boolean = false,

    // Toggle 3: Inclusion Groups & State Machines
    val enableInclusionGroups: Boolean = false,
    val enableStateOverrides: Boolean = true, // Mutually exclusive states (Base vs Transformed), group_override: true
    val enableLocationLockBypass: Boolean = true, // Duplicate entry inside same group (Location+Title vs Character Name)
    val enableWeightedRandom: Boolean = true, // Ambient flavor/rumor entries grouped with group_weight (50, 30, 20)

    // Toggle 4: Temporal State Timers
    val enableTemporalTimers: Boolean = false,
    val defaultPresenceSticky: Int = 3,
    val defaultCombatSticky: Int = 8,
    val defaultCooldown: Int = 3,
    val defaultDelay: Int = 2,

    // Toggle 5: Dynamic Macros & Variable Scripting
    val enableMacros: Boolean = false,
    val macroVariables: List<String> = listOf("trust", "favor", "danger_level", "corruption", "location_state"),

    // Toggle 6: Advanced Routing (Lumiverse Only)
    val enableLumiverseRouting: Boolean = false,

    // Naming & Visual Organization Toggles
    val enableSmartNaming: Boolean = true,
    val namingStyle: NamingTaxonomyStyle = NamingTaxonomyStyle.BRACKETED,
    val insertSectionHeaders: Boolean = false,
    val enableColorCards: Boolean = true
) {
    /**
     * Checks if any advanced toggle is actively enabled.
     */
    fun hasActiveAdvancedModules(): Boolean =
        enableThreeBookSplit || enableNpcSplit || enableInclusionGroups ||
            enableTemporalTimers || enableMacros || (enableLumiverseRouting && targetPlatform != TargetPlatform.SILLYTAVERN_V2_V3) ||
            insertSectionHeaders
}

/**
 * Detected recursion issues and chain links between entries.
 */
data class RecursionNode(
    val uid: Int,
    val title: String,
    val templateType: EntryTemplateType,
    val primaryKeys: List<String>,
    val secondaryKeys: List<String>,
    val preventRecursion: Boolean,
    val excludeRecursion: Boolean,
    val outgoingLinks: List<RecursionEdge> = emptyList()
)

data class RecursionEdge(
    val targetUid: Int,
    val targetTitle: String,
    val matchedKeyword: String,
    val isCircular: Boolean = false,
    val chainDepth: Int = 1
)

enum class RecursionIssueType(val label: String, val severity: IssueSeverity) {
    CIRCULAR_BOMB("Circular Recursion Bomb (A ↔ B)", IssueSeverity.CRITICAL),
    DEEP_CASCADE("Deep Chain Reaction (3+ Cascading Levels)", IssueSeverity.MAJOR),
    UNPROTECTED_CHILD("Unprotected Recursive Trigger (<wi-exclude> missing)", IssueSeverity.MINOR)
}

data class RecursionLinterAlert(
    val id: String = UUID.randomUUID().toString(),
    val issueType: RecursionIssueType,
    val sourceUid: Int,
    val sourceTitle: String,
    val targetUid: Int,
    val targetTitle: String,
    val triggeringKeyword: String,
    val description: String,
    val quickFixAction: String
)

/**
 * Multi-turn chat simulator conversation turn.
 */
data class SimulatorTurn(
    val id: String = UUID.randomUUID().toString(),
    val turnNumber: Int,
    val role: String, // "user" or "assistant"
    val content: String,
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * Diagnostics for an entry evaluated during simulation.
 */
data class SuppressedEntryDiagnostic(
    val entry: STEntry,
    val reason: String, // e.g. "Overridden by higher-order entry in group", "Suppressed on Turn 1 greeting", "Budget cap"
    val group: String = "",
    val winningUid: Int? = null
)

/**
 * Full multi-turn simulation result with token breakdowns and suppression diagnostics.
 */
data class MultiTurnSimulationResult(
    val turns: List<SimulatorTurn> = emptyList(),
    val constantEntries: List<STEntry> = emptyList(),
    val triggeredSteps: List<ActivatedEntryStep> = emptyList(),
    val suppressedEntries: List<SuppressedEntryDiagnostic> = emptyList(),
    val matchedKeywordsInText: Map<String, List<String>> = emptyMap(), // keyword -> occurrences
    val totalConstantTokens: Int = 0,
    val totalTriggeredTokens: Int = 0,
    val tokenBudget: Int = 3000,
    val simulatedRoleplayReply: String = ""
) {
    val totalActiveTokens: Int get() = totalConstantTokens + totalTriggeredTokens
    val budgetPercent: Float get() = if (tokenBudget > 0) (totalActiveTokens.toFloat() / tokenBudget).coerceIn(0f, 1.5f) else 0f
}

/**
 * Universal JSON export target schema options.
 */
enum class UniversalExportTarget(
    val id: String,
    val label: String,
    val formatExtension: String,
    val description: String
) {
    SILLYTAVERN_V2_DICT(
        id = "st_v2_dict",
        label = "SillyTavern V2/V3 (Keyed Dictionary)",
        formatExtension = "json",
        description = "Standard standalone World Info file with numeric keys {'0': {...}, '1': {...}}"
    ),
    SILLYTAVERN_V2_ARRAY(
        id = "st_v2_array",
        label = "SillyTavern V2/V3 (Array Format)",
        formatExtension = "json",
        description = "Array-based format suitable for Character Card embedded character_book entries"
    ),
    LUMIVERSE_WORLDBOOK_DTO(
        id = "lumiverse_worldbook_dto",
        label = "Lumiverse WorldBookEntryDTO",
        formatExtension = "json",
        description = "Lumiverse native World Books export with entry_type, outlets, exclude_greeting, and Lore Recall vectors"
    ),
    LUMIVERSE_DATABANK_MD(
        id = "lumiverse_databank_md",
        label = "Lumiverse Databank Offloader (.md)",
        formatExtension = "md",
        description = "Standalone Markdown export for long-form lore (>1,500 tokens) referenced via #slug or {{databank::slug}}"
    )
}
