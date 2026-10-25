package com.example.data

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

data class UniversalExportResult(
    val target: UniversalExportTarget,
    val payloadString: String,
    val fileName: String,
    val mimeType: String,
    val databankTriageAlerts: List<DatabankTriageItem>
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
                UniversalExportResult(
                    target = target,
                    payloadString = json,
                    fileName = "${safeName}_st_v2.json",
                    mimeType = "application/json",
                    databankTriageAlerts = triage
                )
            }
            UniversalExportTarget.SILLYTAVERN_V2_ARRAY -> {
                val arrayPayload = JSONArray()
                safeBook.entries.forEachIndexed { index, entry ->
                    arrayPayload.put(LorebookAndCardCodec.entryToJson(entry.copy(displayIndex = index)))
                }
                UniversalExportResult(
                    target = target,
                    payloadString = arrayPayload.toString(2),
                    fileName = "${safeName}_st_array.json",
                    mimeType = "application/json",
                    databankTriageAlerts = triage
                )
            }
            UniversalExportTarget.LUMIVERSE_WORLDBOOK_DTO -> {
                val root = JSONObject().apply {
                    put("name", safeBook.name)
                    put("description", safeBook.description)
                    put("version", "2.0")
                    put("platform", "Lumiverse Native")
                    put("token_budget", safeBook.tokenBudget)
                    put("scan_depth", safeBook.scanDepth)
                    put("recursive_scanning", safeBook.recursiveScanning)

                    val entriesArray = JSONArray()
                    safeBook.entries.forEach { entry ->
                        val dto = JSONObject().apply {
                            put("uid", entry.uid)
                            put("name", entry.comment)
                            put("comment", entry.comment)
                            put("content", entry.content)
                            put("keys", JSONArray(entry.key))
                            put("secondary_keys", JSONArray(entry.keysecondary))
                            put("selective_logic", entry.selectiveLogic)
                            put("entry_type", if (entry.constant) "constant" else if (entry.vectorized) "vectorized" else "conditional")
                            put("position", entry.position)
                            put("order", entry.order)
                            put("group", entry.group)
                            put("group_override", entry.groupOverride)
                            put("group_weight", entry.groupWeight)
                            put("sticky", entry.sticky)
                            put("cooldown", entry.cooldown)
                            put("delay", entry.delay)
                            put("prevent_recursion", entry.preventRecursion)
                            put("exclude_greeting", entry.excludeGreeting)
                            put("outlet", entry.outletName)
                            put("lore_recall_metadata", JSONObject().apply {
                                put("is_vector_ready", true)
                                put("semantic_keys", JSONArray(entry.key + entry.keysecondary))
                            })
                        }
                        entriesArray.put(dto)
                    }
                    put("entries", entriesArray)
                }
                UniversalExportResult(
                    target = target,
                    payloadString = root.toString(2),
                    fileName = "${safeName}_lumiverse_worldbook.json",
                    mimeType = "application/json",
                    databankTriageAlerts = triage
                )
            }
            UniversalExportTarget.LUMIVERSE_DATABANK_MD -> {
                val md = buildString {
                    appendLine("# ${safeBook.name} — Lumiverse Databank Offload")
                    appendLine()
                    appendLine("> Generated by LoreMaster Flex. Reference these entries in Lumiverse using `#slug` or `{{databank::slug}}`.")
                    appendLine()
                    safeBook.entries.forEach { entry ->
                        val slug = entry.comment.lowercase().replace(Regex("""[^a-z0-9]+"""), "-").trim('-')
                        appendLine("---")
                        appendLine("## ${entry.comment}")
                        appendLine("- **Slug:** `#$slug`")
                        appendLine("- **Keys:** ${entry.key.joinToString(", ")}")
                        appendLine("- **Type:** ${entry.classifyType().label} | Position: ${entry.position} | Order: ${entry.order}")
                        appendLine()
                        appendLine(entry.content)
                        appendLine()
                    }
                }
                UniversalExportResult(
                    target = target,
                    payloadString = md,
                    fileName = "${safeName}_databanks.md",
                    mimeType = "text/markdown",
                    databankTriageAlerts = triage
                )
            }
        }
    }

    /**
     * Splits an oversized entry (>1,500 tokens) into modular linked sub-entries.
     */
    fun autoSplitOversizedEntry(entry: STEntry, nextAvailableUid: Int): List<STEntry> {
        val lines = entry.content.lines()
        val half = lines.size / 2
        val part1Lines = lines.take(half)
        val part2Lines = lines.drop(half)

        val baseTitle = entry.comment.ifBlank { "Entry #${entry.uid}" }
        val entry1 = entry.copy(
            comment = "$baseTitle (Part 1: Overview)",
            content = (if (part1Lines.firstOrNull()?.startsWith("----") == true) "" else "----\n") + part1Lines.joinToString("\n"),
            keysecondary = (entry.keysecondary + listOf("overview")).distinct()
        )
        val entry2 = entry.copy(
            uid = nextAvailableUid,
            comment = "$baseTitle (Part 2: Deep Chronicles)",
            content = "----\n" + part2Lines.joinToString("\n"),
            keysecondary = (entry.keysecondary + listOf("chronicles", "details")).distinct(),
            order = entry.order - 5
        )
        return listOf(entry1, entry2)
    }
}
