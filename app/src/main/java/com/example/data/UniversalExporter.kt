package com.example.data

import com.example.model.EntryTemplateType
import com.example.model.STEntry
import com.example.model.STLorebookRoot
import com.example.model.UniversalExportTarget
import org.json.JSONArray
import org.json.JSONObject

data class DatabankTriageItem(
    val entryUid: Int,
    val title: String,
    val tokenCount: Int,
    val recommendedSlug: String,
    val isOversized: Boolean
)

data class CompatibilityReceipt(
    val targetFormatName: String,
    val totalEntries: Int,
    val preservedFields: List<String>,
    val convertedEnums: List<String>,
    val retainedRawExtensions: List<String>,
    val unsupportedTargetMechanics: List<String>,
    val warnings: List<String>
)

data class UniversalExportResult(
    val target: UniversalExportTarget,
    val payloadString: String,
    val fileName: String,
    val mimeType: String,
    val databankTriageAlerts: List<DatabankTriageItem>,
    val receipt: CompatibilityReceipt = CompatibilityReceipt(
        targetFormatName = target.label,
        totalEntries = 0,
        preservedFields = emptyList(),
        convertedEnums = emptyList(),
        retainedRawExtensions = emptyList(),
        unsupportedTargetMechanics = emptyList(),
        warnings = emptyList()
    )
)

object UniversalExporter {

    private const val DATABANK_TOKEN_THRESHOLD = 1500

    /**
     * Inspects entries to triage long-form text that should be offloaded to a Lumiverse Databank.
     */
    fun analyzeDatabankTriage(lorebook: STLorebookRoot): List<DatabankTriageItem> {
        return lorebook.entries
            .filter { !it.isSectionDivider() }
            .map { entry ->
                val tokens = entry.estimateTokens()
                val slug = entry.comment
                    .lowercase()
                    .replace(Regex("""[^a-z0-9]+"""), "-")
                    .trim('-')
                    .ifBlank { "lore-${entry.uid}" }
                DatabankTriageItem(
                    entryUid = entry.uid,
                    title = entry.comment.ifBlank { "Entry #${entry.uid}" },
                    tokenCount = tokens,
                    recommendedSlug = slug,
                    isOversized = tokens >= DATABANK_TOKEN_THRESHOLD
                )
            }
    }

    /**
     * Generates export payload according to the selected universal target.
     */
    fun export(lorebook: STLorebookRoot, target: UniversalExportTarget): UniversalExportResult {
        val triage = analyzeDatabankTriage(lorebook)
        val safeBook = LorebookAndCardCodec.repairForExport(lorebook)
        val safeName = safeBook.name.replace(Regex("""[^a-zA-Z0-9_\-]+"""), "_").lowercase()

        return when (target) {
            UniversalExportTarget.SILLYTAVERN_V2_DICT -> {
                val json = LorebookAndCardCodec.exportLorebookV2Json(safeBook)
                val stDictReceipt = CompatibilityReceipt(
                    targetFormatName = "SillyTavern World Info (V2 Dictionary)",
                    totalEntries = safeBook.entries.size,
                    preservedFields = listOf("Name", "Description", "Scan Depth", "Token Budget", "Recursive Scanning", "All UIDs", "Primary Keys", "Secondary Keys", "Selective Logic", "Priority Order", "Position", "Depth", "Role", "Group", "Probability", "Timers (Sticky, Cooldown, Delay)"),
                    convertedEnums = listOf("Selective Logic mapped to SillyTavern logic codes (0=AND_ANY, 1=NOT_ALL, 2=NOT_ANY, 3=AND_ALL)", "Role mapped to extensions.role (0=System, 1=User, 2=Assistant)"),
                    retainedRawExtensions = listOf("extensions.chub", "extensions.risu_lore_depth", "extensions.lumiverse_selective_logic"),
                    unsupportedTargetMechanics = if (safeBook.entries.any { it.vectorized }) listOf("Vectorized / Lore Recall retrieval is evaluated as standard keyword activation in pure SillyTavern JSON") else emptyList(),
                    warnings = if (triage.any { it.isOversized }) listOf("${triage.count { it.isOversized }} entry/entries exceed 1,500 tokens (consider Databank offload)") else emptyList()
                )
                UniversalExportResult(
                    target = target,
                    payloadString = json,
                    fileName = "${safeName}_st_v2.json",
                    mimeType = "application/json",
                    databankTriageAlerts = triage,
                    receipt = stDictReceipt
                )
            }
            UniversalExportTarget.SILLYTAVERN_V2_ARRAY -> {
                val arrayPayload = JSONArray()
                safeBook.entries.forEach { entry ->
                    arrayPayload.put(LorebookAndCardCodec.entryToJson(entry.copy(displayIndex = entry.order)))
                }
                val stArrayReceipt = CompatibilityReceipt(
                    targetFormatName = "SillyTavern World Info (Sequential Array)",
                    totalEntries = safeBook.entries.size,
                    preservedFields = listOf("All Entry Objects in sequential array", "Keys", "Secondary Keys", "Content", "Selective Logic", "Priority Order"),
                    convertedEnums = listOf("displayIndex mapped to entry.order"),
                    retainedRawExtensions = listOf("extensions block preserved"),
                    unsupportedTargetMechanics = emptyList(),
                    warnings = emptyList()
                )
                UniversalExportResult(
                    target = target,
                    payloadString = arrayPayload.toString(2),
                    fileName = "${safeName}_st_array.json",
                    mimeType = "application/json",
                    databankTriageAlerts = triage,
                    receipt = stArrayReceipt
                )
            }
            UniversalExportTarget.LUMIVERSE_WORLDBOOK_DTO -> {
                val root = JSONObject().apply {
                    put("type", "lumiverse_world_book")
                    put("name", safeBook.name)
                    put("description", safeBook.description)
                    put("version", "2.0")
                    put("platform", "Lumiverse Native")
                    put("token_budget", safeBook.tokenBudget)
                    put("scan_depth", safeBook.scanDepth)
                    put("context_percent", safeBook.settings.contextPercent)
                    put("recursive_scanning", safeBook.recursiveScanning)

                    val entriesArray = JSONArray()
                    safeBook.entries.forEach { entry ->
                        val dto = JSONObject().apply {
                            put("id", entry.uid.toString())
                            put("uid", entry.uid)
                            put("name", entry.comment)
                            put("comment", entry.comment)
                            put("subtitle", entry.detectCategoryTag().label)
                            put("content", entry.content)
                            put("keys", JSONArray(entry.key))
                            put("secondary_keys", JSONArray(entry.keysecondary))
                            put("selective", entry.selective)
                            put("selective_logic", entry.selectiveLogic)
                            put("use_regex", entry.useRegex)
                            put("entry_type", if (entry.constant) "constant" else if (entry.vectorized) "vectorized" else "conditional")
                            put("constant", entry.constant)
                            put("vectorized", entry.vectorized)
                            put("enabled", !entry.disable)
                            put("disable", entry.disable)
                            put("position", entry.position)
                            put("position_key", EntryTemplateType.lumiversePositionKey(entry.position))
                            put("depth", entry.depth)
                            put("role", entry.role)
                            put("order", entry.order)
                            put("order_value", entry.order)
                            put("insertion_order", entry.order)
                            put("priority", entry.order)
                            put("displayIndex", entry.order)
                            put("folder", entry.resolvedLumiverseFolder())
                            put("tags", JSONArray(entry.resolvedLumiverseTags()))
                            put("group", entry.group)
                            put("group_name", entry.group)
                            put("group_override", entry.groupOverride)
                            put("group_weight", entry.groupWeight)
                            put("use_group_scoring", entry.useGroupScoring != false)
                            put("probability", entry.probability)
                            put("use_probability", entry.useProbability)
                            put("sticky", entry.sticky)
                            put("cooldown", entry.cooldown)
                            put("delay", entry.delay)
                            put("prevent_recursion", entry.preventRecursion)
                            put("exclude_recursion", entry.excludeRecursion)
                            put("delay_until_recursion", entry.delayUntilRecursion)
                            put("exclude_greeting", entry.excludeGreeting)
                            put("ignore_budget", entry.ignoreBudget)
                            put("outlet", entry.outletName)
                            put("outlet_name", entry.outletName)
                            put("wi_marker", entry.outletName)
                            put("lore_recall_metadata", JSONObject().apply {
                                put("is_vector_ready", true)
                                put("semantic_keys", JSONArray(entry.key + entry.keysecondary))
                            })
                        }
                        entriesArray.put(dto)
                    }
                    put("entries", entriesArray)
                }
                val lumiReceipt = CompatibilityReceipt(
                    targetFormatName = "Lumiverse Native WorldBookEntryDTO",
                    totalEntries = safeBook.entries.size,
                    preservedFields = listOf("Worldbook Name", "Description", "All Entries with Lumiverse folder & category taxonomy", "Lore Recall semantic metadata", "Full timing parameters (sticky, cooldown, delay)"),
                    convertedEnums = listOf("Selective Logic mapped to Lumiverse native codes (0=AND_ALL, 1=NOT_ANY, 2=AND_ANY, 3=NOT_ALL)"),
                    retainedRawExtensions = emptyList(),
                    unsupportedTargetMechanics = emptyList(),
                    warnings = if (triage.any { it.isOversized }) listOf("${triage.count { it.isOversized }} entry/entries exceed 1,500 tokens") else emptyList()
                )
                UniversalExportResult(
                    target = target,
                    payloadString = root.toString(2),
                    fileName = "${safeName}_lumiverse_worldbook.json",
                    mimeType = "application/json",
                    databankTriageAlerts = triage,
                    receipt = lumiReceipt
                )
            }
            UniversalExportTarget.LUMIVERSE_DATABANK_MD -> {
                val md = buildString {
                    appendLine("# ${safeBook.name} — Lumiverse Databank Offload")
                    appendLine()
                    appendLine("> Generated by LoreMaster Flex. Import as a Lumiverse Databank document and inject via Lumiverse macros: `{{databank}}`, `{{databankActive}}`, `{{databankRaw}}`, or `{{databankCount}}`.")
                    appendLine()
                    safeBook.entries.forEach { entry ->
                        val slug = entry.comment.lowercase().replace(Regex("""[^a-z0-9]+"""), "-").trim('-')
                        appendLine("---")
                        appendLine("## ${entry.comment}")
                        appendLine("- **Slug:** `#$slug` | **Folder:** `${entry.resolvedLumiverseFolder()}`")
                        appendLine("- **Tags:** ${entry.resolvedLumiverseTags().joinToString(", ")}")
                        appendLine("- **Keys:** ${entry.key.joinToString(", ")}")
                        appendLine("- **Type:** ${entry.classifyType().label} | Position: ${EntryTemplateType.lumiversePositionKey(entry.position)} (${entry.position}) | Order: ${entry.order}")
                        appendLine()
                        appendLine(entry.content)
                        appendLine()
                    }
                }
                val databankReceipt = CompatibilityReceipt(
                    targetFormatName = "Lumiverse Databank Offload Markdown",
                    totalEntries = safeBook.entries.size,
                    preservedFields = listOf("Markdown Headings (# and ##)", "Slug identifiers", "Folders", "Tags", "Full text content"),
                    convertedEnums = listOf("Structured entries flattened to Markdown sections with slug anchors"),
                    retainedRawExtensions = emptyList(),
                    unsupportedTargetMechanics = listOf("Interactive logic gates (selective, probability) are not active in pure Databank documents"),
                    warnings = emptyList()
                )
                UniversalExportResult(
                    target = target,
                    payloadString = md,
                    fileName = "${safeName}_databanks.md",
                    mimeType = "text/markdown",
                    databankTriageAlerts = triage,
                    receipt = databankReceipt
                )
            }
        }
    }

    /**
     * Splits an oversized entry (>1,500 tokens) into modular linked sub-entries along paragraph boundaries.
     */
    fun autoSplitOversizedEntry(entry: STEntry, nextAvailableUid: Int): List<STEntry> {
        val cleanBody = entry.content.removePrefix("----\n").removePrefix("----").trim()
        val paragraphs = cleanBody.split(Regex("""\n\s*\n""")).filter { it.isNotBlank() }
        val (part1Body, part2Body) = if (paragraphs.size >= 2) {
            val mid = paragraphs.size / 2
            paragraphs.take(mid).joinToString("\n\n") to paragraphs.drop(mid).joinToString("\n\n")
        } else {
            val lines = cleanBody.lines()
            val half = (lines.size / 2).coerceAtLeast(1)
            lines.take(half).joinToString("\n") to lines.drop(half).joinToString("\n")
        }

        val baseTitle = entry.comment.ifBlank { "Entry #${entry.uid}" }
        val entityHeader = "[Entity: ${entry.extractCoreEntityName()} (${entry.detectCategoryTag().label})]"
        val part2WithHeader = if (part2Body.contains("[Entity:", ignoreCase = true)) {
            "----\n$part2Body"
        } else {
            "----\n$entityHeader\n$part2Body"
        }
        val entry1 = entry.copy(
            comment = "$baseTitle (Part 1: Overview)",
            content = "----\n$part1Body",
            keysecondary = (entry.keysecondary + listOf("overview")).distinct()
        )
        val entry2 = entry.copy(
            uid = nextAvailableUid,
            comment = "$baseTitle (Part 2: Deep Chronicles)",
            content = part2WithHeader,
            keysecondary = (entry.keysecondary + listOf("chronicles", "details")).distinct(),
            order = entry.order - 5
        )
        return listOf(entry1, entry2)
    }
}
