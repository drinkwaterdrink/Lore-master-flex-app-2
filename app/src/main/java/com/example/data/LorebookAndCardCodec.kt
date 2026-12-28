package com.example.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import android.util.Base64
import com.example.model.BlueprintEntryPlan
import com.example.model.CanonTimelineEvent
import com.example.model.CardConceptType
import com.example.model.TimelineConflictState
import com.example.model.TimelineEventKind
import com.example.model.WorldCheckpoint
import com.example.model.CharacterCardV2
import com.example.model.CharxAssetDescriptor
import com.example.model.CharxExpressionAsset
import com.example.model.ConfigRecommendation
import com.example.model.CustomForgeModule
import com.example.model.EntryTemplateType
import com.example.model.ForgeBlueprint
import com.example.model.ForgeConfig
import com.example.model.ForgeGenerationTarget
import com.example.model.ForgeModule
import com.example.model.GenerationSizePreset
import com.example.model.LoreKeywordValidator
import com.example.model.LumiverseCustomAction
import com.example.model.LumiverseModulesConfig
import com.example.model.NamingTaxonomyStyle
import com.example.model.PremiseExpansionMode
import com.example.model.PremiseWizardState
import com.example.model.StoryPillar
import com.example.model.ProceduralDensity
import com.example.model.ProceduralPersistence
import com.example.model.ProceduralSystemType
import com.example.model.ProceduralWeightMode
import com.example.model.STCharacterFilter
import com.example.model.STEntry
import com.example.model.STLorebookRoot
import com.example.model.STSettings
import com.example.model.SelectiveLogicCodec
import com.example.model.SpeculativeIntensity
import com.example.model.SpeculativeMode
import com.example.model.TargetPlatform
import com.example.model.UniverseProject
import com.example.model.WorldDnaAnalysis
import com.example.model.WorldDnaEntity
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets
import java.util.zip.CRC32
import java.util.zip.InflaterInputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class ExportValidationReport(
    val isValid: Boolean,
    val blockingErrors: List<String>,
    val warnings: List<String>,
    val totalEntries: Int,
    val constantEntries: Int,
    val estimatedTokens: Int
)

internal data class ImportedCardDocument(
    val lorebook: STLorebookRoot?,
    val card: CharacterCardV2?,
    val portraitBytes: ByteArray? = null
)

object LorebookAndCardCodec {

    fun validateForExport(lorebook: STLorebookRoot): ExportValidationReport {
        val blocking = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        val seenUids = mutableSetOf<Int>()

        lorebook.entries.forEach { entry ->
            val label = entry.comment.ifBlank { "Entry #${entry.uid}" }
            if (entry.isSectionDivider()) {
                // Section dividers are 0-token organizational entries (e.g. === RULES ===)
                return@forEach
            }
            if (!seenUids.add(entry.uid)) {
                blocking.add("Duplicate UID #${entry.uid} on '$label'.")
            }
            if (entry.content.isBlank()) {
                blocking.add("'$label' has empty content.")
            }
            if (!entry.constant && entry.key.isEmpty()) {
                blocking.add("'$label' has no primary keywords and is not marked Constant.")
            }
            val broad = LoreKeywordValidator.findBroadKeywords(entry.key)
            if (broad.isNotEmpty()) {
                warnings.add("'$label' uses overly broad keys: ${broad.joinToString(", ")}.")
            }
            if (!entry.hasFourDashDelimiter() && entry.content.length > 50) {
                warnings.add("'$label' omits the optional '----' separator on line 1 (recommended to prevent LLM context bleed between adjacent entries).")
            }
            if (entry.useRegex) {
                entry.key.forEach { k ->
                    val pattern = k.removeSurrounding("/")
                    if (runCatching { Regex(pattern) }.isFailure) {
                        blocking.add("'$label' has an invalid regex key: '$k'.")
                    }
                }
            }
            if (entry.group.isNotBlank() && entry.groupOverride && entry.order <= 0) {
                warnings.add("'$label' uses Group Override without an explicit priority Order.")
            }
        }

        val totalTokens = lorebook.entries.sumOf { it.estimateTokens() }
        val constantCount = lorebook.entries.count { it.constant }
        return ExportValidationReport(
            isValid = blocking.isEmpty(),
            blockingErrors = blocking,
            warnings = warnings,
            totalEntries = lorebook.entries.size,
            constantEntries = constantCount,
            estimatedTokens = totalTokens
        )
    }

    fun repairForExport(lorebook: STLorebookRoot): STLorebookRoot {
        var nextUid = 100
        val usedUids = mutableSetOf<Int>()
        val repaired = lorebook.entries.mapIndexed { idx, entry ->
            if (entry.isSectionDivider()) {
                return@mapIndexed entry.copy(displayIndex = idx)
            }
            val safeUid = if (usedUids.add(entry.uid)) entry.uid else {
                while (!usedUids.add(nextUid)) nextUid++
                nextUid
            }
            val cleanedKeys = entry.key
                .map { it.trim() }
                .filter { it.isNotEmpty() && it.lowercase() !in LoreKeywordValidator.BROAD_KEYS }
                .ifEmpty {
                    val fallback = entry.comment
                        .substringBefore("—")
                        .substringBefore(":")
                        .trim()
                        .ifBlank { "lore_entry_$safeUid" }
                    listOf(fallback)
                }
            val rawContent = entry.content.ifBlank {
                "----\nName: ${entry.comment.ifBlank { "Entry #$safeUid" }}\nType: Lore\nDetails: Core canonical record in ${lorebook.name}."
            }
            val safeContent = if (rawContent.trimStart().startsWith("----")) rawContent else "----\n$rawContent"
            entry.copy(
                uid = safeUid,
                key = if (entry.constant) entry.key else cleanedKeys,
                content = safeContent,
                displayIndex = entry.order
            )
        }
        return lorebook.copy(entries = repaired)
    }

    /**
     * Serializes a Lorebook into dual-compatible SillyTavern V2 + Lumiverse JSON format.
     * - Emits `selectiveLogic` using SillyTavern's `world_info_logic` mapping (`0=AND_ANY, 1=NOT_ALL, 2=NOT_ANY, 3=AND_ALL`)
     *   AND `selective_logic` / `extensions.lumiverse_selective_logic` using Lumiverse's native `WorldBookEntryDTO`
     *   mapping (`0=AND_ALL, 1=NOT_NONE, 2=OR_ANY, 3=NOT_ALL`), so BOTH platforms evaluate identical boolean gates!
     * - Emits `order_value`, `insertion_order`, `order`, and sets `displayIndex = entry.order` so Lumiverse's
     *   `resolveImportOrder()` preserves the author's priority order instead of overwriting it with list index.
     */
    fun exportLorebookV2Json(lorebook: STLorebookRoot): String {
        val root = JSONObject()
        root.put("name", lorebook.name)
        root.put("description", lorebook.description)
        root.put("scanDepth", lorebook.scanDepth)
        root.put("scan_depth", lorebook.scanDepth)
        root.put("tokenBudget", lorebook.tokenBudget)
        root.put("token_budget", lorebook.tokenBudget)
        root.put("contextPercent", lorebook.settings.contextPercent)
        root.put("world_info_budget", lorebook.settings.contextPercent)
        root.put("world_info_budget_cap", lorebook.settings.budgetCap)
        root.put("recursiveScanning", lorebook.recursiveScanning)
        root.put("recursive_scanning", lorebook.recursiveScanning)

        val entriesObj = JSONObject()
        lorebook.entries.forEachIndexed { index, entry ->
            val preservedOrderEntry = entry.copy(displayIndex = entry.order)
            entriesObj.put(index.toString(), entryToJson(preservedOrderEntry, forSillyTavernExport = true))
        }
        root.put("entries", entriesObj)

        val settingsObj = JSONObject().apply {
            put("scanDepth", lorebook.settings.scanDepth)
            put("tokenBudget", lorebook.settings.tokenBudget)
            put("contextPercent", lorebook.settings.contextPercent)
            put("budgetCap", lorebook.settings.budgetCap)
            put("contextWindowTokens", lorebook.settings.contextWindowTokens)
            put("recursiveScanning", lorebook.settings.recursiveScanning)
            put("caseInsensitiveKeys", lorebook.settings.caseInsensitiveKeys)
            put("matchWholeWords", lorebook.settings.matchWholeWords)
            put("useRomanNumerals", lorebook.settings.useRomanNumerals)
        }
        root.put("settings", settingsObj)
        root.put(
            "extensions",
            JSONObject()
                .put("generator", "LoreMaster Flex V3 (Lumiverse & STV2)")
                .put("selectiveLogicConvention", "dual_lumiverse_and_st")
        )
        return root.toString(2)
    }

    fun entryToJson(entry: STEntry, forSillyTavernExport: Boolean = true): JSONObject = JSONObject().apply {
        val stSelectiveCode = SelectiveLogicCodec.lumiverseToSt(entry.selectiveLogic)
        val resolvedFolder = entry.resolvedLumiverseFolder()
        val resolvedTags = entry.resolvedLumiverseTags()
        val numericRole = when (entry.role.lowercase()) {
            "user" -> 1
            "assistant", "bot" -> 2
            else -> 0
        }

        // Core CCV3 + SillyTavern + Lumiverse identifiers & keys
        put("id", entry.uid)
        put("uid", entry.uid)
        put("key", JSONArray(entry.key))
        put("keys", JSONArray(entry.key))
        put("keysecondary", JSONArray(entry.keysecondary))
        put("secondary_keys", JSONArray(entry.keysecondary))
        put("content", entry.content)
        put("comment", entry.comment)
        put("name", entry.comment)
        put("probability", entry.probability)
        put("useProbability", entry.useProbability)
        put("depth", entry.depth)
        put("group", entry.group)
        put("group_name", entry.group)
        put("groupWeight", entry.groupWeight)
        put("group_weight", entry.groupWeight)
        put("groupOverride", entry.groupOverride)
        put("group_override", entry.groupOverride)
        // Preserve `order` in `displayIndex` so Lumiverse `resolveImportOrder()` never clobbers priority order
        put("displayIndex", entry.order)
        put("disable", entry.disable)
        put("enabled", !entry.disable)
        put("excludeRecursion", entry.excludeRecursion)
        put("exclude_recursion", entry.excludeRecursion)
        put("preventRecursion", entry.preventRecursion)
        put("prevent_recursion", entry.preventRecursion)
        put("delayUntilRecursion", entry.delayUntilRecursion)
        put("delay_until_recursion", entry.delayUntilRecursion)
        put("delay", entry.delay)
        put("sticky", entry.sticky)
        put("cooldown", entry.cooldown)
        put("selective", entry.selective)
        // `selectiveLogic` uses ST's `world_info_logic` on ST export; `selective_logic` always holds Lumiverse's native code!
        put("selectiveLogic", if (forSillyTavernExport) stSelectiveCode else entry.selectiveLogic)
        put("selective_logic", entry.selectiveLogic)
        put("use_regex", entry.useRegex)
        put("useRegex", entry.useRegex)
        put("folder", resolvedFolder)
        put("tags", JSONArray(resolvedTags))
        if (entry.scanDepth != null) {
            put("scanDepth", entry.scanDepth)
            put("scan_depth", entry.scanDepth)
        } else {
            put("scanDepth", JSONObject.NULL)
            put("scan_depth", JSONObject.NULL)
        }
        if (entry.matchWholeWords != null) {
            put("matchWholeWords", entry.matchWholeWords)
            put("match_whole_words", entry.matchWholeWords)
        } else {
            put("matchWholeWords", JSONObject.NULL)
            put("match_whole_words", JSONObject.NULL)
        }
        put("caseSensitive", entry.caseSensitive)
        put("case_sensitive", entry.caseSensitive)
        put("constant", entry.constant)
        put("position", entry.position)
        put("order", entry.order)
        put("order_value", entry.order)
        put("insertion_order", entry.order)
        put("priority", entry.order)
        put("addMemo", entry.addMemo)
        put("triggers", JSONArray(entry.triggers))
        put("characterFilter", JSONObject().apply {
            put("isExclude", entry.characterFilter.isExclude)
            put("names", JSONArray(entry.characterFilter.names))
            put("tags", JSONArray(entry.characterFilter.tags))
        })
        put("outletName", entry.outletName)
        put("outlet_name", entry.outletName)
        put("wi_marker", entry.outletName)
        put("vectorized", entry.vectorized)
        put("ignoreBudget", entry.ignoreBudget)
        put("ignore_budget", entry.ignoreBudget)
        put("useGroupScoring", entry.useGroupScoring)
        put("use_group_scoring", entry.useGroupScoring)
        put("excludeGreeting", entry.excludeGreeting)
        put("exclude_greeting", entry.excludeGreeting)
        put("role", entry.role)

        // CCV3 & SillyTavern `extensions` block (required for `convertCharacterBook` in ST and vendor round-trip)
        val mergedEntryExtensions = runCatching {
            if (entry.rawExtensionsJson.isNotBlank()) JSONObject(entry.rawExtensionsJson) else JSONObject()
        }.getOrDefault(JSONObject())
        put("extensions", mergedEntryExtensions.apply {
            put("position", entry.position)
            put("selectiveLogic", stSelectiveCode)
            put("lumiverse_selective_logic", entry.selectiveLogic)
            put("depth", entry.depth)
            put("role", numericRole)
            put("probability", entry.probability)
            put("useProbability", entry.useProbability)
            if (entry.scanDepth != null) put("scan_depth", entry.scanDepth)
            if (entry.matchWholeWords != null) put("match_whole_words", entry.matchWholeWords)
            put("case_sensitive", entry.caseSensitive)
            put("group", entry.group)
            put("group_weight", entry.groupWeight)
            put("group_override", entry.groupOverride)
            put("use_group_scoring", entry.useGroupScoring)
            put("prevent_recursion", entry.preventRecursion)
            put("exclude_recursion", entry.excludeRecursion)
            put("delay_until_recursion", entry.delayUntilRecursion)
            put("sticky", entry.sticky)
            put("cooldown", entry.cooldown)
            put("delay", entry.delay)
            put("exclude_greeting", entry.excludeGreeting)
            put("outlet_name", entry.outletName)
            put("ignore_budget", entry.ignoreBudget)
            put("use_regex", entry.useRegex)
            put("folder", resolvedFolder)
            put("tags", JSONArray(resolvedTags))
            put("loreMaster", JSONObject().apply {
                put("sceneEventType", entry.sceneEventType)
                put("sceneSeverity", entry.sceneSeverity)
                put("activeInstructionEnabled", entry.activeInstructionEnabled)
                put("lumiversePositionKey", EntryTemplateType.lumiversePositionKey(entry.position))
            })
        })
        // Keep top-level fallback for backward compatibility with older snapshots
        put("sceneEventType", entry.sceneEventType)
        put("sceneSeverity", entry.sceneSeverity)
        put("activeInstructionEnabled", entry.activeInstructionEnabled)
        put("rawExtensionsJson", entry.rawExtensionsJson)
    }

    fun entryFromJson(obj: JSONObject, fallbackUid: Int): STEntry {
        fun jsonArrayToStrings(arr: JSONArray?): List<String> {
            if (arr == null) return emptyList()
            return (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
        }
        fun extractKeyList(primaryField: String, altField: String): List<String> {
            val arr = obj.optJSONArray(primaryField) ?: obj.optJSONArray(altField)
            if (arr != null) return jsonArrayToStrings(arr)
            val rawStr = obj.optString(primaryField, "").ifBlank { obj.optString(altField, "") }
            if (rawStr.isNotBlank() && !rawStr.trimStart().startsWith("[")) {
                return rawStr.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            }
            return emptyList()
        }
        val ext = obj.optJSONObject("extensions")
        val loreMasterExt = ext?.optJSONObject("loreMaster")
        val filterObj = obj.optJSONObject("characterFilter") ?: ext?.optJSONObject("character_filter")
        val filter = if (filterObj != null) {
            STCharacterFilter(
                isExclude = filterObj.optBoolean("isExclude", filterObj.optBoolean("is_exclude", false)),
                names = jsonArrayToStrings(filterObj.optJSONArray("names")),
                tags = jsonArrayToStrings(filterObj.optJSONArray("tags"))
            )
        } else STCharacterFilter()

        // Resolve Selective Logic:
        // 1. If `lumiverse_selective_logic` or `selective_logic` is present, it is already in Lumiverse native numbering (0=AND_ALL, 1=NOT_ANY, 2=AND_ANY, 3=NOT_ALL).
        // 2. Otherwise if `selectiveLogic` comes from a SillyTavern file/extension, convert ST (0=AND_ANY, 1=NOT_ALL, 2=NOT_ANY, 3=AND_ALL) -> Lumiverse native!
        val resolvedSelectiveLogic = when {
            ext != null && ext.has("lumiverse_selective_logic") -> ext.optInt("lumiverse_selective_logic", 0)
            obj.has("selective_logic") -> obj.optInt("selective_logic", 0)
            ext != null && ext.has("selectiveLogic") -> SelectiveLogicCodec.stToLumiverse(ext.optInt("selectiveLogic", 0))
            obj.has("selectiveLogic") -> {
                // Check if this is an older local snapshot that had `sceneEventType` without `extensions`
                val rawCode = obj.optInt("selectiveLogic", 0)
                if (obj.has("sceneEventType") && ext == null) rawCode else SelectiveLogicCodec.stToLumiverse(rawCode)
            }
            else -> 0
        }

        // Resolve position (supports numeric 0..7 or CCV3 "before_char"/"after_char" + `extensions.position`)
        val resolvedPosition = when {
            ext != null && ext.has("position") -> ext.optInt("position", 0)
            obj.opt("position") is Number -> obj.optInt("position", 0)
            obj.optString("position") == "after_char" -> 1
            else -> 0
        }

        // Resolve role (supports string "system"/"user"/"assistant" or ST numeric 0/1/2 in `extensions.role`)
        val rawRoleStr = obj.optString("role", "")
        val resolvedRole = if (rawRoleStr.isNotBlank()) {
            rawRoleStr
        } else {
            when (ext?.optInt("role", -1)) {
                1 -> "user"
                2 -> "assistant"
                0 -> "system"
                else -> ""
            }
        }

        val resolvedScanDepth = when {
            !obj.isNull("scanDepth") && obj.has("scanDepth") -> obj.optInt("scanDepth", 4)
            !obj.isNull("scan_depth") && obj.has("scan_depth") -> obj.optInt("scan_depth", 4)
            ext != null && !ext.isNull("scan_depth") && ext.has("scan_depth") -> ext.optInt("scan_depth", 4)
            else -> null
        }

        val resolvedMatchWholeWords = when {
            !obj.isNull("matchWholeWords") && obj.has("matchWholeWords") -> obj.optBoolean("matchWholeWords", true)
            !obj.isNull("match_whole_words") && obj.has("match_whole_words") -> obj.optBoolean("match_whole_words", true)
            ext != null && !ext.isNull("match_whole_words") && ext.has("match_whole_words") -> ext.optBoolean("match_whole_words", true)
            else -> null
        }

        val resolvedOrder = when {
            obj.has("order_value") -> obj.optInt("order_value", 100)
            obj.has("order") -> obj.optInt("order", 100)
            obj.has("insertion_order") -> obj.optInt("insertion_order", 100)
            obj.has("priority") -> obj.optInt("priority", 100)
            else -> 100
        }

        val resolvedUid = when {
            obj.has("uid") && obj.opt("uid") is Number -> obj.optInt("uid", fallbackUid)
            obj.has("uid") -> obj.optString("uid").toIntOrNull() ?: fallbackUid
            obj.has("id") && obj.opt("id") is Number -> obj.optInt("id", fallbackUid)
            obj.has("id") -> obj.optString("id").toIntOrNull() ?: fallbackUid
            else -> fallbackUid
        }
        return STEntry(
            uid = resolvedUid,
            key = extractKeyList("key", "keys"),
            keysecondary = extractKeyList("keysecondary", "secondary_keys"),
            content = obj.optString("content", ""),
            comment = obj.optString("comment", obj.optString("name", "Imported Entry")),
            probability = obj.optInt("probability", ext?.optInt("probability", 100) ?: 100),
            useProbability = obj.optBoolean("useProbability", ext?.optBoolean("useProbability", true) ?: true),
            depth = obj.optInt("depth", ext?.optInt("depth", 4) ?: 4),
            group = obj.optString("group", obj.optString("group_name", ext?.optString("group", "") ?: "")),
            groupWeight = obj.optInt("groupWeight", obj.optInt("group_weight", ext?.optInt("group_weight", 100) ?: 100)),
            groupOverride = obj.optBoolean(
                "groupOverride",
                obj.optBoolean(
                    "group_override",
                    ext?.optBoolean("group_override", obj.optBoolean("prioritizeInclusion", false)) ?: false
                )
            ),
            displayIndex = obj.optInt("displayIndex", resolvedOrder),
            disable = obj.optBoolean("disable", !obj.optBoolean("enabled", true)),
            excludeRecursion = obj.optBoolean("excludeRecursion", obj.optBoolean("exclude_recursion", ext?.optBoolean("exclude_recursion", false) ?: false)),
            preventRecursion = obj.optBoolean("preventRecursion", obj.optBoolean("prevent_recursion", ext?.optBoolean("prevent_recursion", false) ?: false)),
            delayUntilRecursion = obj.optBoolean("delayUntilRecursion", obj.optBoolean("delay_until_recursion", ext?.optBoolean("delay_until_recursion", false) ?: false)),
            delay = obj.optInt("delay", ext?.optInt("delay", 0) ?: 0),
            sticky = obj.optInt("sticky", ext?.optInt("sticky", 0) ?: 0),
            cooldown = obj.optInt("cooldown", ext?.optInt("cooldown", 0) ?: 0),
            selective = obj.optBoolean("selective", true),
            selectiveLogic = resolvedSelectiveLogic,
            useRegex = obj.optBoolean("use_regex", obj.optBoolean("useRegex", ext?.optBoolean("use_regex", false) ?: false)),
            folder = obj.optString("folder", ext?.optString("folder", "") ?: ""),
            tags = jsonArrayToStrings(obj.optJSONArray("tags") ?: ext?.optJSONArray("tags")),
            scanDepth = resolvedScanDepth,
            matchWholeWords = resolvedMatchWholeWords,
            caseSensitive = obj.optBoolean("caseSensitive", obj.optBoolean("case_sensitive", ext?.optBoolean("case_sensitive", false) ?: false)),
            constant = obj.optBoolean("constant", false),
            position = resolvedPosition,
            order = resolvedOrder,
            addMemo = obj.optBoolean("addMemo", true),
            triggers = jsonArrayToStrings(obj.optJSONArray("triggers")),
            characterFilter = filter,
            outletName = obj.optString("outletName", obj.optString("outlet_name", obj.optString("wi_marker", ext?.optString("outlet_name", "") ?: ""))),
            vectorized = obj.optBoolean("vectorized", false),
            ignoreBudget = obj.optBoolean("ignoreBudget", obj.optBoolean("ignore_budget", ext?.optBoolean("ignore_budget", false) ?: false)),
            useGroupScoring = obj.optBoolean("useGroupScoring", obj.optBoolean("use_group_scoring", ext?.optBoolean("use_group_scoring", false) ?: false)),
            excludeGreeting = obj.optBoolean("excludeGreeting", obj.optBoolean("exclude_greeting", ext?.optBoolean("exclude_greeting", false) ?: false)),
            role = resolvedRole,
            sceneEventType = loreMasterExt?.optString("sceneEventType", obj.optString("sceneEventType", "")) ?: obj.optString("sceneEventType", ""),
            sceneSeverity = loreMasterExt?.optString("sceneSeverity", obj.optString("sceneSeverity", "")) ?: obj.optString("sceneSeverity", ""),
            activeInstructionEnabled = loreMasterExt?.optBoolean("activeInstructionEnabled", obj.optBoolean("activeInstructionEnabled", false)) ?: obj.optBoolean("activeInstructionEnabled", false),
            rawExtensionsJson = ext?.toString() ?: obj.optString("rawExtensionsJson", "{}")
        )
    }

    /**
     * Serializes a CharacterCardV2 into CCV3 (`chara_card_v3`) or CCV2 (`chara_card_v2`) JSON,
     * optionally embedding the project's Lorebook as `character_book` with full CCV3 + SillyTavern + Lumiverse extensions.
     */
    fun exportCharacterCardV2Json(
        card: CharacterCardV2,
        lorebook: STLorebookRoot? = null,
        useCcv3Spec: Boolean = card.specVersion.startsWith("3")
    ): String {
        val root = JSONObject()
        root.put("spec", if (useCcv3Spec) "chara_card_v3" else "chara_card_v2")
        root.put("spec_version", if (useCcv3Spec) "3.0" else "2.0")

        val data = JSONObject().apply {
            put("name", card.name)
            put("nickname", card.nickname.ifBlank { card.name })
            put("description", card.description)
            put("personality", card.personality)
            put("scenario", card.scenario)
            put("first_mes", card.firstMes)
            put("mes_example", card.mesExample)
            put("creator_notes", card.creatorNotes)
            put("system_prompt", card.systemPrompt)
            put("post_history_instructions", card.postHistoryInstructions)
            put("alternate_greetings", JSONArray(card.alternateGreetings))
            put("group_only_greetings", JSONArray(card.groupOnlyGreetings))
            put("tags", JSONArray(card.tags))
            put("creator", card.creator)
            put("character_version", card.characterVersion)
            put("creation_date", card.creationDate)
            put("modification_date", System.currentTimeMillis() / 1000L)

            // CCV3 Assets array: preserve custom `card.assets` if present, otherwise derive from expressions
            val assetsArr = JSONArray()
            val effectiveAssets = card.assets
                .filterNot { it.uri == "embeded://assets/background/images/sanctum.png" }
                .ifEmpty { CharacterCardV2.defaultAssetDescriptors(card.expressions) }
            effectiveAssets.forEach { asset ->
                assetsArr.put(JSONObject().apply {
                    put("type", asset.type)
                    put("uri", asset.uri)
                    put("name", asset.name)
                    put("ext", asset.ext)
                })
            }
            put("assets", assetsArr)

            if (card.embedLorebookOnExport && lorebook != null) {
                val bookObj = JSONObject().apply {
                    put("name", lorebook.name)
                    put("description", lorebook.description)
                    put("scan_depth", lorebook.scanDepth)
                    put("token_budget", lorebook.tokenBudget)
                    put("recursive_scanning", lorebook.recursiveScanning)
                    val entriesArr = JSONArray()
                    lorebook.entries.forEach { entry ->
                        // `entryToJson` now includes `id`, `keys`, `secondary_keys`, `enabled`, `insertion_order`,
                        // `use_regex`, `folder`, `tags`, AND the full `extensions` object required by SillyTavern's `convertCharacterBook()`!
                        entriesArr.put(entryToJson(entry.copy(displayIndex = entry.order), forSillyTavernExport = true))
                    }
                    put("entries", entriesArr)
                }
                put("character_book", bookObj)
            }

            // Merge preserved vendor `extensions` with `depth_prompt`, `world`, `talkativeness`, and `lumiverse`
            val mergedExtensions = runCatching {
                if (card.rawExtensionsJson.isNotBlank()) JSONObject(card.rawExtensionsJson) else JSONObject()
            }.getOrDefault(JSONObject())

            val effectiveDepthPrompt = card.depthPrompt.ifBlank { card.postHistoryInstructions }
            if (effectiveDepthPrompt.isNotBlank()) {
                mergedExtensions.put("depth_prompt", JSONObject().apply {
                    put("prompt", effectiveDepthPrompt)
                    put("depth", card.depthPromptDepth)
                    put("role", card.depthPromptRole.ifBlank { "system" })
                })
            }
            val effectiveWorldName = card.worldBookName.ifBlank { lorebook?.name.orEmpty() }
            if (effectiveWorldName.isNotBlank()) {
                mergedExtensions.put("world", effectiveWorldName)
            }
            mergedExtensions.put("talkativeness", card.talkativeness.toDouble())
            mergedExtensions.put("lumiverse", buildLumiverseModulesJson(card))

            put("extensions", mergedExtensions)
        }
        root.put("data", data)
        // Top-level compatibility fields expected by SillyTavern & Lumiverse importers
        root.put("name", card.name)
        root.put("description", card.description)
        root.put("personality", card.personality)
        root.put("scenario", card.scenario)
        root.put("first_mes", card.firstMes)
        root.put("mes_example", card.mesExample)
        return root.toString(2)
    }

    /**
     * Builds the `lumiverse_modules.json` structure for CHARX archives and `data.extensions.lumiverse`.
     */
    fun buildLumiverseModulesJson(card: CharacterCardV2): JSONObject = JSONObject().apply {
        val mod = card.lumiverseModules
        put("module_name", mod.moduleName.ifBlank { "${card.name} Lumiverse Module" })
        put("version", mod.version)
        put("role_title", card.roleTitle)
        put("faction_affiliation", card.factionAffiliation)
        put("archetype", card.archetype)
        put("voice_cadence", card.voiceCadence)
        put("hidden_agenda", card.hiddenAgenda)
        put("avatar_color_hex", card.avatarColorHex)
        if (card.linkedLoreEntryUid != null) {
            put("linked_lore_uid", card.linkedLoreEntryUid)
        }
        put("ui_settings", JSONObject().apply {
            put("theme_accent", mod.uiThemeAccent)
            put("immersive_hud_enabled", mod.immersiveHudEnabled)
            put("expression_pack_enabled", mod.expressionPackEnabled)
            put("auto_sync_worldbook", mod.autoSyncWorldbook)
            put("state_tracker_fields", JSONArray(mod.stateTrackerFields))
        })
        val exprArr = JSONArray()
        card.expressions.forEach { expr ->
            val clean = expr.emotion.lowercase().replace(" ", "_")
            exprArr.put(JSONObject().apply {
                put("emotion", expr.emotion)
                put("trigger_cue", expr.triggerCue)
                put("accent_hex", expr.accentHex)
                put("asset_uri", "embeded://assets/emotion/images/$clean.png")
            })
        }
        put("expression_mappings", exprArr)

        val actionsArr = JSONArray()
        mod.customActions.forEach { act ->
            actionsArr.put(JSONObject().apply {
                put("id", act.id)
                put("label", act.label)
                put("macro_command", act.macroCommand)
                put("description", act.description)
            })
        }
        put("custom_actions", actionsArr)
        put("system_extensions", JSONObject().apply {
            put("extension_script", mod.systemExtensionScript)
        })
    }

    /**
     * Generates a genuine Lumiverse / CCV3 `.charx` ZIP Archive bundle containing:
     * 1. `card.json` (CCV3 specification `chara_card_v3`)
     * 2. `lumiverse_modules.json` (Lumiverse custom actions, UI settings, expression mappings & system extensions)
     * 3. `lorebooks/<world_name>.json` (Embedded standalone Lorebook V2/V3 if enabled)
     * 4. `assets/icon/images/main.png` (Main avatar portrait PNG)
     * 5. `assets/emotion/images/<emotion>.png` (Expression sprite assets for each emotion)
     */
    fun exportCharxArchiveBytes(
        card: CharacterCardV2,
        lorebook: STLorebookRoot? = null,
        sourceImageBytes: ByteArray? = null
    ): ByteArray {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zip ->
            // 1. card.json (CCV3)
            val cardJsonBytes = exportCharacterCardV2Json(card, lorebook, useCcv3Spec = true)
                .toByteArray(StandardCharsets.UTF_8)
            zip.putNextEntry(ZipEntry("card.json"))
            zip.write(cardJsonBytes)
            zip.closeEntry()

            // 2. lumiverse_modules.json
            val lumiverseBytes = buildLumiverseModulesJson(card).toString(2)
                .toByteArray(StandardCharsets.UTF_8)
            zip.putNextEntry(ZipEntry("lumiverse_modules.json"))
            zip.write(lumiverseBytes)
            zip.closeEntry()

            // 3. Embedded lorebooks/<name>.json
            if (card.embedLorebookOnExport && lorebook != null) {
                val safeBookName = lorebook.name.replace(Regex("[^a-zA-Z0-9_-]"), "_").lowercase().ifBlank { "worldbook" }
                val lorebookBytes = exportLorebookV2Json(lorebook).toByteArray(StandardCharsets.UTF_8)
                zip.putNextEntry(ZipEntry("lorebooks/$safeBookName.json"))
                zip.write(lorebookBytes)
                zip.closeEntry()
            }

            // 4. Main Avatar PNG in assets/icon/images/main.png (preserve original bytes when available, F-09)
            val avatarPngBytes = sourceImageBytes?.let { cleanExistingCardMetadataFromPng(it) }
                ?: renderCharacterPortraitPng(
                    title = card.name,
                    subtitle = card.roleTitle,
                    badge = "CHARX • CCV3",
                    accentHex = card.lumiverseModules.uiThemeAccent
                )
            zip.putNextEntry(ZipEntry("assets/icon/images/main.png"))
            zip.write(avatarPngBytes)
            zip.closeEntry()

            // 5. Expression Sprite PNGs in assets/emotion/images/<emotion>.png
            card.expressions.forEach { expr ->
                val cleanName = expr.emotion.lowercase().replace(" ", "_").ifBlank { "neutral" }
                val exprPng = renderCharacterPortraitPng(
                    title = card.name,
                    subtitle = "Expression: ${expr.emotion.uppercase()}",
                    badge = expr.triggerCue.take(28),
                    accentHex = expr.accentHex,
                    width = 320,
                    height = 320
                )
                zip.putNextEntry(ZipEntry("assets/emotion/images/$cleanName.png"))
                zip.write(exprPng)
                zip.closeEntry()
            }
        }
        return baos.toByteArray()
    }

    private fun renderCharacterPortraitPng(
        title: String,
        subtitle: String,
        badge: String,
        accentHex: String = "#06B6D4",
        width: Int = 512,
        height: Int = 768
    ): ByteArray {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val accentColor = runCatching { Color.parseColor(accentHex) }.getOrDefault(0xFF06B6D4.toInt())

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(0xFF06070B.toInt(), 0xFF121629.toInt(), 0xFF1E1B38.toInt()),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 5f
            color = accentColor
        }
        canvas.drawRoundRect(20f, 20f, width - 20f, height - 20f, 26f, 26f, borderPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFF8FAFC.toInt()
            textSize = if (width >= 500) 40f else 26f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(title.take(22), width / 2f, height / 2f, titlePaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = if (width >= 500) 22f else 16f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(subtitle.take(30), width / 2f, height / 2f + 44f, subPaint)

        if (badge.isNotBlank()) {
            val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF94A3B8.toInt()
                textSize = if (width >= 500) 18f else 13f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(badge.take(32), width / 2f, height - 48f, badgePaint)
        }

        val stream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        return stream.toByteArray()
    }

    /**
     * Generates a valid SillyTavern / Lumiverse PNG Character Card with embedded `tEXt` ("chara" AND "ccv3") base64 metadata chunks.
     * Ensures any pre-existing metadata chunks are purified first so external platforms never read stale data (BUG-01).
     */
    fun exportCharacterCardPngBytes(
        card: CharacterCardV2,
        lorebook: STLorebookRoot? = null,
        sourceImageBytes: ByteArray? = null
    ): ByteArray {
        val jsonV2Payload = exportCharacterCardV2Json(card, lorebook, useCcv3Spec = false)
        val jsonV3Payload = exportCharacterCardV2Json(card, lorebook, useCcv3Spec = true)
        val base64Chara = Base64.encodeToString(jsonV2Payload.toByteArray(StandardCharsets.UTF_8), Base64.NO_WRAP)
        val base64Ccv3 = Base64.encodeToString(jsonV3Payload.toByteArray(StandardCharsets.UTF_8), Base64.NO_WRAP)

        val rawPngBytes = sourceImageBytes ?: renderCharacterPortraitPng(
            title = card.name,
            subtitle = card.roleTitle,
            badge = "CCV2 + CCV3 PNG",
            accentHex = card.avatarColorHex
        )
        val purified = cleanExistingCardMetadataFromPng(rawPngBytes)
        val withChara = injectPngTextChunk(purified, "chara", base64Chara)
        return injectPngTextChunk(withChara, "ccv3", base64Ccv3)
    }

    /**
     * Strips pre-existing chara, ccv3, or character_book tEXt/zTXt/iTXt chunks from a PNG stream (BUG-01, F-09).
     */
    fun cleanExistingCardMetadataFromPng(pngBytes: ByteArray): ByteArray {
        if (pngBytes.size < 8) return pngBytes
        val out = ByteArrayOutputStream(pngBytes.size)
        out.write(pngBytes, 0, 8) // write 8-byte PNG signature

        var offset = 8
        while (offset + 8 <= pngBytes.size) {
            val length = ByteBuffer.wrap(pngBytes, offset, 4).int
            if (length < 0 || length > pngBytes.size - offset - 12) {
                out.write(pngBytes, offset, pngBytes.size - offset)
                break
            }
            val type = String(pngBytes, offset + 4, 4, StandardCharsets.US_ASCII)
            var shouldDrop = false
            if (type == "tEXt" || type == "zTXt" || type == "iTXt") {
                val dataStart = offset + 8
                var nullSep = dataStart
                while (nullSep < dataStart + length && pngBytes[nullSep].toInt() != 0) {
                    nullSep++
                }
                val keyword = String(pngBytes, dataStart, nullSep - dataStart, StandardCharsets.ISO_8859_1).trim().lowercase()
                if (keyword == "chara" || keyword == "ccv3" || keyword == "character_book") {
                    shouldDrop = true
                }
            }

            if (!shouldDrop) {
                out.write(pngBytes, offset, 12 + length)
            }
            offset += 12 + length
        }
        return out.toByteArray()
    }

    private fun injectPngTextChunk(pngBytes: ByteArray, keyword: String, text: String): ByteArray {
        val iendIndex = findIendChunkIndex(pngBytes)
        if (iendIndex < 8) return pngBytes

        val keyBytes = keyword.toByteArray(StandardCharsets.ISO_8859_1)
        val textBytes = text.toByteArray(StandardCharsets.ISO_8859_1)
        val chunkData = ByteArray(keyBytes.size + 1 + textBytes.size)
        System.arraycopy(keyBytes, 0, chunkData, 0, keyBytes.size)
        chunkData[keyBytes.size] = 0
        System.arraycopy(textBytes, 0, chunkData, keyBytes.size + 1, textBytes.size)

        val typeBytes = "tEXt".toByteArray(StandardCharsets.US_ASCII)
        val crc = CRC32()
        crc.update(typeBytes)
        crc.update(chunkData)
        val crcValue = crc.value.toInt()

        val out = ByteArrayOutputStream(pngBytes.size + chunkData.size + 12)
        out.write(pngBytes, 0, iendIndex)
        out.write(ByteBuffer.allocate(4).putInt(chunkData.size).array())
        out.write(typeBytes)
        out.write(chunkData)
        out.write(ByteBuffer.allocate(4).putInt(crcValue).array())
        out.write(pngBytes, iendIndex, pngBytes.size - iendIndex)
        return out.toByteArray()
    }

    private fun findIendChunkIndex(pngBytes: ByteArray): Int {
        var offset = 8
        while (offset + 8 <= pngBytes.size) {
            val length = ByteBuffer.wrap(pngBytes, offset, 4).int
            val type = String(pngBytes, offset + 4, 4, StandardCharsets.US_ASCII)
            if (type == "IEND") return offset
            offset += 12 + length
        }
        return -1
    }

    private fun decodeBase64Safe(raw: String): ByteArray {
        val cleaned = raw.replace(Regex("""\s+"""), "")
        return runCatching { Base64.decode(cleaned, Base64.DEFAULT) }
            .getOrElse { throw IllegalArgumentException("Invalid Base64 metadata payload in PNG card.") }
    }

    /**
     * Extracts embedded `ccv3` or `chara` JSON from a PNG Character Card's `tEXt` or `iTXt` chunk
     * (supporting both uncompressed and zlib-compressed iTXt chunks).
     */
    fun extractCharaJsonFromPng(pngBytes: ByteArray): String? {
        if (pngBytes.size < 16) return null
        var offset = 8
        var fallbackChara: String? = null
        while (offset + 8 <= pngBytes.size) {
            val length = ByteBuffer.wrap(pngBytes, offset, 4).int
            if (length < 0 || length > pngBytes.size - offset - 12) break
            val type = String(pngBytes, offset + 4, 4, StandardCharsets.US_ASCII)
            val dataStart = offset + 8
            val dataEnd = dataStart + length
            if (type == "tEXt") {
                var nullSep = dataStart
                while (nullSep < dataEnd && pngBytes[nullSep].toInt() != 0) {
                    nullSep++
                }
                val keyword = String(pngBytes, dataStart, nullSep - dataStart, StandardCharsets.ISO_8859_1)
                if ((keyword.equals("ccv3", ignoreCase = true) || keyword.equals("chara", ignoreCase = true)) && nullSep + 1 < dataEnd) {
                    val payloadLength = dataEnd - nullSep - 1
                    if (payloadLength > MAX_CARD_METADATA_BYTES) {
                        throw ImportLimitException("Embedded PNG card metadata is limited to 4 MiB.")
                    }
                    val rawPayload = String(pngBytes, nullSep + 1, payloadLength, StandardCharsets.ISO_8859_1).trim()
                    val decoded = if (rawPayload.startsWith("{")) rawPayload else {
                        String(decodeBase64Safe(rawPayload), StandardCharsets.UTF_8)
                    }
                    if (keyword.equals("ccv3", ignoreCase = true)) return decoded
                    fallbackChara = decoded
                }
            } else if (type == "iTXt") {
                var idx = dataStart
                while (idx < dataEnd && pngBytes[idx].toInt() != 0) idx++
                val keyword = String(pngBytes, dataStart, idx - dataStart, StandardCharsets.ISO_8859_1)
                if ((keyword.equals("ccv3", ignoreCase = true) || keyword.equals("chara", ignoreCase = true)) && idx + 3 < dataEnd) {
                    val compressionFlag = pngBytes[idx + 1].toInt() and 0xFF
                    // Skip null + compressionFlag + compressionMethod
                    idx += 3
                    // Skip language tag (null-terminated)
                    while (idx < dataEnd && pngBytes[idx].toInt() != 0) idx++
                    idx++
                    // Skip translated keyword (null-terminated)
                    while (idx < dataEnd && pngBytes[idx].toInt() != 0) idx++
                    idx++
                    if (idx < dataEnd) {
                        val payloadBytes = if (compressionFlag == 1) {
                            InflaterInputStream(ByteArrayInputStream(pngBytes, idx, dataEnd - idx)).use {
                                it.readCardPngMetadata()
                            }
                        } else {
                            if (dataEnd - idx > MAX_CARD_METADATA_BYTES) {
                                throw ImportLimitException("Embedded PNG card metadata is limited to 4 MiB.")
                            }
                            pngBytes.copyOfRange(idx, dataEnd)
                        }
                        val rawPayload = String(payloadBytes, StandardCharsets.UTF_8).trim()
                        val decoded = if (rawPayload.startsWith("{")) rawPayload else {
                            String(decodeBase64Safe(rawPayload), StandardCharsets.UTF_8)
                        }
                        if (keyword.equals("ccv3", ignoreCase = true)) return decoded
                        fallbackChara = decoded
                    }
                }
            }
            offset += 12 + length
        }
        return fallbackChara
    }

    /**
     * Locates the start of a ZIP archive inside `bytes`.
     * Supports standard `.charx` / `.zip` (offset 0) AND RisuAI / Lumiverse JPEG+ZIP or PNG+ZIP polyglot files!
     * Uses fast PNG IEND chunk skipping + validated ZIP local file header inspection so high-res polyglot cards
     * of any size are detected accurately without false-positives on compressed image bytes.
     */
    fun findZipHeaderOffset(bytes: ByteArray): Int {
        fun isValidZipLocalHeader(offset: Int): Boolean {
            if (offset < 0 || offset + 30 > bytes.size) return false
            if (bytes[offset] != 0x50.toByte() ||
                bytes[offset + 1] != 0x4B.toByte() ||
                bytes[offset + 2] != 0x03.toByte() ||
                bytes[offset + 3] != 0x04.toByte()
            ) {
                return false
            }
            val versionNeeded = (bytes[offset + 4].toInt() and 0xFF) or ((bytes[offset + 5].toInt() and 0xFF) shl 8)
            val fileNameLen = (bytes[offset + 26].toInt() and 0xFF) or ((bytes[offset + 27].toInt() and 0xFF) shl 8)
            return versionNeeded in 1..63 && fileNameLen in 1..512 && (offset + 30 + fileNameLen <= bytes.size)
        }

        if (isValidZipLocalHeader(0)) return 0

        // Fast path for PNG+ZIP polyglots: jump directly after the PNG IEND chunk (12 bytes: 4 len + 4 "IEND" + 4 CRC)
        if (bytes.size > 16 && bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte()) {
            val iendOffset = findIendChunkIndex(bytes)
            if (iendOffset > 0 && isValidZipLocalHeader(iendOffset + 12)) {
                return iendOffset + 12
            }
        }

        // General validated scan for JPEG+ZIP or custom offset polyglots
        for (i in 1..(bytes.size - 30)) {
            if (bytes[i] == 0x50.toByte() && isValidZipLocalHeader(i)) {
                return i
            }
        }
        return -1
    }

    /**
     * Universal importer that supports:
     * 1. `.charx` ZIP archives (`card.json` CCV3 + `lumiverse_modules.json` + embedded `lorebooks/` JSON + `assets/`)
     * 2. RisuAI / Lumiverse JPEG+ZIP or PNG+ZIP polyglot bundles
     * 3. PNG Character Cards (`ccv3` and `chara` tEXt chunks)
     * 4. Raw JSON (`chara_card_v3`, `chara_card_v2`, or SillyTavern V2 Lorebook)
     */
    fun importUniversalBytes(bytes: ByteArray, fileName: String): Pair<STLorebookRoot?, CharacterCardV2?> {
        val document = importCardDocument(bytes, fileName, includePortrait = false)
        return document.lorebook to document.card
    }

    internal fun importCardDocument(
        bytes: ByteArray,
        fileName: String,
        includePortrait: Boolean = true
    ): ImportedCardDocument {
        if (bytes.size > MAX_DOCUMENT_IMPORT_BYTES) {
            throw ImportLimitException("The selected file exceeds the 32 MiB import limit.")
        }
        val isPng = bytes.size > 8 && bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte()
        val zipOffset = findZipHeaderOffset(bytes)
        if (zipOffset >= 0 && (fileName.endsWith(".charx", ignoreCase = true) ||
                fileName.endsWith(".zip", ignoreCase = true) || zipOffset == 0 || zipOffset > 16)) {
            val archive = try {
                parseCharxZipSlice(bytes, zipOffset, includePortrait)
            } catch (limit: ImportLimitException) {
                throw limit
            } catch (error: java.io.IOException) {
                if (!isPng) throw error
                null
            }
            if (archive != null && (archive.lorebook != null || archive.card != null)) {
                if (archive.card != null && includePortrait && archive.portraitBytes == null && isPng && zipOffset > 16) {
                    return archive.copy(portraitBytes = cleanExistingCardMetadataFromPng(bytes.copyOfRange(0, zipOffset)))
                }
                return archive
            }
        }

        if (isPng || fileName.endsWith(".png", ignoreCase = true)) {
            val extractedJson = extractCharaJsonFromPng(bytes)
                ?: throw IllegalArgumentException("PNG file does not contain an embedded 'ccv3' or 'chara' chunk or CHARX polyglot archive.")
            val (book, card) = parseImportedJson(extractedJson, fileName)
            val portrait = if (card != null && includePortrait) cleanExistingCardMetadataFromPng(bytes) else null
            return ImportedCardDocument(book, card, portrait)
        }

        val rawText = String(bytes, StandardCharsets.UTF_8).removePrefix("\uFEFF").trim()
        if (rawText.isBlank()) {
            throw IllegalArgumentException("Selected file '$fileName' is empty.")
        }

        if ((fileName.endsWith(".md", ignoreCase = true) || fileName.endsWith(".txt", ignoreCase = true)) &&
            !rawText.startsWith("{") && !rawText.startsWith("[")
        ) {
            return ImportedCardDocument(parseMarkdownLorebook(rawText, fileName), null)
        }

        val (book, card) = parseImportedJson(rawText, fileName)
        return ImportedCardDocument(book, card)
    }

    private fun parseCharxZipSlice(bytes: ByteArray, offset: Int, includePortrait: Boolean): ImportedCardDocument {
        var cardJsonStr: String? = null
        var lumiverseModulesStr: String? = null
        var portraitBytes: ByteArray? = null
        var portraitPriority = 0
        val extraLorebooks = mutableListOf<STLorebookRoot>()
        val discoveredEmotionNames = mutableListOf<String>()

        ZipInputStream(ByteArrayInputStream(bytes, offset, bytes.size - offset)).use { zip ->
            val archive = CardArchiveReader(zip)
            archive.forEachEntry { entryName ->
                val name = entryName.lowercase()
                val iconFile = name.contains("assets/icon/") || name == "icon.png" || name == "main.png"
                val iconPriority = when {
                    name.endsWith("assets/icon/images/main.png") -> 2
                    iconFile && name.substringAfterLast('.') in setOf("png", "jpg", "jpeg", "webp") -> 1
                    else -> 0
                }
                when {
                    name == "card.json" || name.endsWith("/card.json") -> cardJsonStr = archive.readMetadata()
                    name == "lumiverse_modules.json" || name.endsWith("/lumiverse_modules.json") ->
                        lumiverseModulesStr = archive.readMetadata()
                    name.endsWith(".json") && name != "manifest.json" -> {
                        val text = archive.readMetadata().removePrefix("\uFEFF").trim()
                        runCatching { parseImportedJson(text, entryName).first }.getOrNull()
                            ?.takeIf { it.entries.isNotEmpty() }?.let(extraLorebooks::add)
                    }
                    name.contains("assets/emotion/") || name.contains("expressions/") -> {
                        val emotion = entryName.substringAfterLast("/").substringBeforeLast(".")
                        if (emotion.isNotBlank()) discoveredEmotionNames.add(emotion)
                    }
                    includePortrait && iconPriority > portraitPriority -> {
                        val candidate = archive.readPortrait()
                        if (candidate.isNotEmpty()) {
                            portraitBytes = candidate
                            portraitPriority = iconPriority
                        }
                    }
                }
            }
        }

        var (parsedLorebook, parsedCard) = if (cardJsonStr != null) {
            parseImportedJson(cardJsonStr!!)
        } else {
            null to null
        }

        // Merge standalone lumiverse_modules.json if present in the .charx bundle
        if (lumiverseModulesStr != null && parsedCard != null) {
            val lumObj = runCatching { JSONObject(lumiverseModulesStr!!) }.getOrNull()
            if (lumObj != null) {
                parsedCard = applyLumiverseJsonToCard(parsedCard, lumObj)
            }
        }

        // Add any discovered emotion sprite files from the .charx zip that weren't in JSON
        if (parsedCard != null && discoveredEmotionNames.isNotEmpty()) {
            val existingEmotions = parsedCard.expressions.map { it.emotion.lowercase() }.toSet()
            val additional = discoveredEmotionNames
                .filter { it.lowercase() !in existingEmotions }
                .map { CharxExpressionAsset(emotion = it, triggerCue = "Bundled CHARX emotion sprite") }
            if (additional.isNotEmpty()) {
                val mergedExpr = parsedCard.expressions + additional
                parsedCard = parsedCard.copy(
                    expressions = mergedExpr,
                    assets = CharacterCardV2.defaultAssetDescriptors(mergedExpr)
                )
            }
        }

        // Merge any standalone lorebooks/*.json from the .charx bundle while deduplicating against card.json's character_book (F-10)
        if (extraLorebooks.isNotEmpty()) {
            val baseEntries = parsedLorebook?.entries.orEmpty()
            val seenFingerprints = baseEntries.map { e ->
                "${e.comment.trim().lowercase()}|${e.content.trim().hashCode()}"
            }.toMutableSet()
            val uniqueExtras = extraLorebooks.flatMap { it.entries }.filter { extra ->
                val fp = "${extra.comment.trim().lowercase()}|${extra.content.trim().hashCode()}"
                seenFingerprints.add(fp)
            }
            val combinedEntries = baseEntries + uniqueExtras
            val baseBook = parsedLorebook ?: extraLorebooks.first()
            parsedLorebook = baseBook.copy(entries = combinedEntries)
        }

        val portrait = if (parsedCard == null) null else portraitBytes?.let {
            if (it.size > 8 && it[0] == 0x89.toByte() && it[1] == 0x50.toByte()) {
                cleanExistingCardMetadataFromPng(it)
            } else it
        }
        return ImportedCardDocument(parsedLorebook, parsedCard, portrait)
    }

    private fun applyLumiverseJsonToCard(card: CharacterCardV2, ext: JSONObject): CharacterCardV2 {
        val uiObj = ext.optJSONObject("ui_settings")
        val sysObj = ext.optJSONObject("system_extensions")

        val customActions = mutableListOf<LumiverseCustomAction>()
        val actArr = ext.optJSONArray("custom_actions")
        if (actArr != null) {
            for (i in 0 until actArr.length()) {
                val a = actArr.optJSONObject(i) ?: continue
                customActions.add(
                    LumiverseCustomAction(
                        id = a.optString("id", "act_$i"),
                        label = a.optString("label", "Action ${i + 1}"),
                        macroCommand = a.optString("macro_command", ""),
                        description = a.optString("description", "")
                    )
                )
            }
        }

        val expressions = mutableListOf<CharxExpressionAsset>()
        val exprArr = ext.optJSONArray("expression_mappings")
        if (exprArr != null) {
            for (i in 0 until exprArr.length()) {
                val e = exprArr.optJSONObject(i) ?: continue
                expressions.add(
                    CharxExpressionAsset(
                        emotion = e.optString("emotion", "neutral"),
                        triggerCue = e.optString("trigger_cue", ""),
                        accentHex = e.optString("accent_hex", "#38BDF8")
                    )
                )
            }
        }

        val trackerFields = mutableListOf<String>()
        val tfArr = uiObj?.optJSONArray("state_tracker_fields")
        if (tfArr != null) {
            for (i in 0 until tfArr.length()) {
                val s = tfArr.optString(i)
                if (s.isNotBlank()) trackerFields.add(s)
            }
        }

        val updatedModules = card.lumiverseModules.copy(
            moduleName = ext.optString("module_name", card.lumiverseModules.moduleName),
            version = ext.optString("version", card.lumiverseModules.version),
            uiThemeAccent = uiObj?.optString("theme_accent") ?: ext.optString("avatar_color_hex", card.avatarColorHex),
            immersiveHudEnabled = uiObj?.optBoolean("immersive_hud_enabled", true) ?: true,
            expressionPackEnabled = uiObj?.optBoolean("expression_pack_enabled", true) ?: true,
            autoSyncWorldbook = uiObj?.optBoolean("auto_sync_worldbook", true) ?: true,
            stateTrackerFields = trackerFields.ifEmpty { card.lumiverseModules.stateTrackerFields },
            customActions = customActions.ifEmpty { card.lumiverseModules.customActions },
            systemExtensionScript = sysObj?.optString("extension_script") ?: card.lumiverseModules.systemExtensionScript
        )

        return card.copy(
            roleTitle = ext.optString("role_title", card.roleTitle).ifBlank { card.roleTitle },
            factionAffiliation = ext.optString("faction_affiliation", card.factionAffiliation),
            archetype = ext.optString("archetype", card.archetype),
            voiceCadence = ext.optString("voice_cadence", card.voiceCadence),
            hiddenAgenda = ext.optString("hidden_agenda", card.hiddenAgenda),
            avatarColorHex = ext.optString("avatar_color_hex", card.avatarColorHex),
            linkedLoreEntryUid = if (ext.has("linked_lore_uid")) ext.optInt("linked_lore_uid") else card.linkedLoreEntryUid,
            expressions = expressions.ifEmpty { card.expressions },
            lumiverseModules = updatedModules
        )
    }

    /**
     * Universal JSON parser that handles:
     * - Character Card V2/V3 JSON (`chara_card_v3`, `chara_card_v2`)
     * - Full LoreMaster `UniverseProject` backup JSON (`lorebook` + `characterCards`)
     * - SillyTavern V2 Lorebook Dictionary OR Sequential Entry Array (`[...]`)
     * - Lumiverse WorldBookEntryDTO JSON (`type: "lumiverse_world_book"`)
     * - Nested `data.entries`, `world_info.entries`, `character_book.entries`, or `lorebook.entries`
     */
    fun parseImportedJson(rawJson: String, sourceFileName: String = "Imported Lorebook"): Pair<STLorebookRoot?, CharacterCardV2?> {
        val cleaned = rawJson.removePrefix("\uFEFF").trim()
        val fallbackTitle = sourceFileName
            .substringAfterLast("/")
            .substringAfterLast("\\")
            .substringBeforeLast(".")
            .replace("_", " ")
            .trim()
            .ifBlank { "Imported Lorebook" }

        // Support top-level JSONArray of lorebook entries (e.g., SillyTavern V2 Array export)
        if (cleaned.startsWith("[")) {
            val arr = JSONArray(cleaned)
            val wrapped = JSONObject().apply {
                put("name", fallbackTitle)
                put("entries", arr)
            }
            return parseLorebookObject(wrapped, fallbackTitle) to null
        }

        val obj = JSONObject(cleaned)

        // Support full LoreMaster UniverseProject JSON backup
        if (obj.has("lorebook") && obj.optJSONObject("lorebook") != null) {
            val restoredProject = runCatching { deserializeProject(cleaned) }.getOrNull()
            if (restoredProject != null) {
                return restoredProject.lorebook to restoredProject.characterCards.firstOrNull()
            }
            val bookObj = obj.getJSONObject("lorebook")
            return parseLorebookObject(bookObj, obj.optString("name", fallbackTitle)) to null
        }

        val spec = obj.optString("spec")
        if (spec == "chara_card_v3" || spec == "chara_card_v2" || obj.has("first_mes") || obj.optJSONObject("data")?.has("first_mes") == true) {
            val data = obj.optJSONObject("data") ?: obj
            val allExtensionsObj = data.optJSONObject("extensions")
            val ext = allExtensionsObj?.optJSONObject("lumiverse")
            val depthPromptObj = allExtensionsObj?.optJSONObject("depth_prompt")

            fun toStrList(arr: JSONArray?): List<String> =
                if (arr == null) emptyList() else (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }

            val greetings = toStrList(data.optJSONArray("alternate_greetings"))
            val groupGreetings = toStrList(data.optJSONArray("group_only_greetings"))
            val tags = toStrList(data.optJSONArray("tags"))

            val assetsArr = data.optJSONArray("assets")
            val parsedAssets = mutableListOf<CharxAssetDescriptor>()
            if (assetsArr != null) {
                for (i in 0 until assetsArr.length()) {
                    val a = assetsArr.optJSONObject(i) ?: continue
                    parsedAssets.add(
                        CharxAssetDescriptor(
                            type = a.optString("type", "icon"),
                            uri = a.optString("uri", ""),
                            name = a.optString("name", "main"),
                            ext = a.optString("ext", "png")
                        )
                    )
                }
            }

            var card = CharacterCardV2(
                name = data.optString("name", "Imported Character"),
                nickname = data.optString("nickname", ""),
                roleTitle = ext?.optString("role_title") ?: "Imported Persona",
                factionAffiliation = ext?.optString("faction_affiliation") ?: "",
                description = data.optString("description", ""),
                personality = data.optString("personality", ""),
                scenario = data.optString("scenario", ""),
                firstMes = data.optString("first_mes", ""),
                mesExample = data.optString("mes_example", ""),
                creatorNotes = data.optString("creator_notes", ""),
                systemPrompt = data.optString("system_prompt", ""),
                postHistoryInstructions = data.optString("post_history_instructions", ""),
                alternateGreetings = greetings,
                groupOnlyGreetings = groupGreetings,
                tags = tags,
                creator = data.optString("creator", "Lumiverse / ST Import"),
                characterVersion = data.optString("character_version", "3.0"),
                specVersion = if (spec == "chara_card_v2") "2.0" else "3.0",
                depthPrompt = depthPromptObj?.optString("prompt", "") ?: "",
                depthPromptDepth = depthPromptObj?.optInt("depth", 4) ?: 4,
                depthPromptRole = depthPromptObj?.optString("role", "system") ?: "system",
                worldBookName = allExtensionsObj?.optString("world", "") ?: "",
                talkativeness = allExtensionsObj?.optDouble("talkativeness", 0.5)?.toFloat() ?: 0.5f,
                rawExtensionsJson = allExtensionsObj?.toString() ?: "{}",
                assets = parsedAssets.ifEmpty { CharacterCardV2.defaultAssetDescriptors(CharacterCardV2.defaultExpressions()) }
            )

            if (ext != null) {
                card = applyLumiverseJsonToCard(card, ext)
            }

            val bookObj = data.optJSONObject("character_book")
            val embeddedLorebook = if (bookObj != null) parseLorebookObject(bookObj, "${card.name} Lorebook") else null
            return embeddedLorebook to card
        }

        // Unwrap common container wrappers if top-level `entries` is missing
        val candidateBookObj = when {
            obj.has("entries") -> obj
            obj.optJSONObject("character_book")?.has("entries") == true -> obj.getJSONObject("character_book")
            obj.optJSONObject("world_info")?.has("entries") == true -> obj.getJSONObject("world_info")
            obj.optJSONObject("data")?.has("entries") == true -> obj.getJSONObject("data")
            else -> obj
        }
        return parseLorebookObject(candidateBookObj, obj.optString("name", fallbackTitle).ifBlank { fallbackTitle }) to null
    }

    /**
     * Parses a Lumiverse Databank Markdown file (`## Entry Title` sections) into an [STLorebookRoot].
     */
    fun parseMarkdownLorebook(markdown: String, sourceFileName: String): STLorebookRoot {
        val fallbackTitle = sourceFileName
            .substringAfterLast("/")
            .substringAfterLast("\\")
            .substringBeforeLast(".")
            .replace("_", " ")
            .trim()
            .ifBlank { "Imported Databank" }

        val lines = markdown.lines()
        val bookTitle = lines.firstOrNull { it.trim().startsWith("# ") }
            ?.trim()?.removePrefix("# ")?.substringBefore("—")?.trim()
            ?.ifBlank { fallbackTitle } ?: fallbackTitle

        val entries = mutableListOf<STEntry>()
        var currentTitle: String? = null
        var currentKeys = mutableListOf<String>()
        var currentFolder = ""
        val currentBody = StringBuilder()

        fun flush() {
            val title = currentTitle?.trim() ?: return
            val bodyText = currentBody.toString().trim()
            if (title.isBlank() && bodyText.isBlank()) return
            val keys = currentKeys.ifEmpty {
                listOf(title.replace(Regex("""^\[[^\]]+]\s*"""), "").trim().ifBlank { title })
            }
            entries.add(
                STEntry(
                    uid = 100 + entries.size,
                    comment = title,
                    key = keys,
                    content = if (bodyText.startsWith("----")) bodyText else "----\n$bodyText",
                    folder = currentFolder,
                    displayIndex = entries.size
                )
            )
            currentTitle = null
            currentKeys = mutableListOf()
            currentFolder = ""
            currentBody.clear()
        }

        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.startsWith("## ")) {
                flush()
                currentTitle = trimmed.removePrefix("## ").trim()
            } else if (currentTitle != null) {
                when {
                    trimmed == "---" -> Unit
                    trimmed.startsWith("- **Keys:**", ignoreCase = true) -> {
                        val raw = trimmed.substringAfter(":").replace("**", "").trim()
                        currentKeys.addAll(raw.split(",").map { it.trim() }.filter { it.isNotEmpty() })
                    }
                    trimmed.startsWith("- **Slug:**", ignoreCase = true) && trimmed.contains("Folder:", ignoreCase = true) -> {
                        currentFolder = trimmed.substringAfter("Folder:").replace("`", "").replace("*", "").trim()
                    }
                    trimmed.startsWith("- **Tags:**", ignoreCase = true) ||
                        trimmed.startsWith("- **Type:**", ignoreCase = true) -> Unit
                    else -> currentBody.appendLine(line)
                }
            }
        }
        flush()

        return STLorebookRoot(
            name = bookTitle,
            description = "Imported from Markdown Databank ($sourceFileName)",
            entries = entries
        )
    }

    private fun parseLorebookObject(obj: JSONObject, fallbackName: String): STLorebookRoot {
        val entriesList = mutableListOf<STEntry>()
        val entriesNode = obj.opt("entries")
        when (entriesNode) {
            is JSONArray -> {
                for (i in 0 until entriesNode.length()) {
                    val item = entriesNode.optJSONObject(i) ?: continue
                    entriesList.add(entryFromJson(item, 100 + i))
                }
            }
            is JSONObject -> {
                val keys = entriesNode.keys().asSequence().toList()
                keys.forEachIndexed { idx, key ->
                    val item = entriesNode.optJSONObject(key) ?: return@forEachIndexed
                    entriesList.add(entryFromJson(item, 100 + idx))
                }
            }
        }
        val used = mutableSetOf<Int>()
        var nextUid = 100
        val deduplicated = entriesList.mapIndexed { index, entry ->
            val uid = if (used.add(entry.uid)) entry.uid else {
                while (!used.add(nextUid)) nextUid++
                nextUid
            }
            entry.copy(uid = uid, displayIndex = index)
        }

        val settingsNode = obj.optJSONObject("settings")
        val name = obj.optString("name", fallbackName).ifBlank { fallbackName }
        val desc = obj.optString("description", "")
        val scanDepth = obj.optInt("scanDepth", obj.optInt("scan_depth", settingsNode?.optInt("scanDepth", 4) ?: 4))
        val tokenBudget = obj.optInt("tokenBudget", obj.optInt("token_budget", settingsNode?.optInt("tokenBudget", 3000) ?: 3000))
        val contextPercent = obj.optInt("contextPercent", obj.optInt("world_info_budget", settingsNode?.optInt("contextPercent", 25) ?: 25)).coerceIn(5, 100)
        val budgetCap = obj.optInt("world_info_budget_cap", settingsNode?.optInt("budgetCap", 0) ?: 0)
        val contextWindow = settingsNode?.optInt("contextWindowTokens", 16384) ?: 16384
        val recursive = obj.optBoolean("recursiveScanning", obj.optBoolean("recursive_scanning", true))

        return STLorebookRoot(
            name = name,
            description = desc,
            scanDepth = scanDepth,
            tokenBudget = tokenBudget,
            recursiveScanning = recursive,
            entries = deduplicated,
            settings = STSettings(
                scanDepth = scanDepth,
                tokenBudget = tokenBudget,
                contextPercent = contextPercent,
                budgetCap = budgetCap,
                contextWindowTokens = contextWindow,
                recursiveScanning = recursive
            )
        )
    }

    /**
     * Full UniverseProject serialization for Room SQLite storage.
     * Persists ALL fields including Wizard State (Speculative Gate & Intensity),
     * ForgeConfig (Preset, Modules, Procedural, 9 Tone Sliders, Procedural Tuning),
     * WorldDnaAnalysis, ForgeBlueprint, and CHARX/CCV3 Character Cards.
     */
    fun serializeProject(project: UniverseProject): String {
        val obj = JSONObject()
        obj.put("id", project.id)
        obj.put("name", project.name)
        obj.put("description", project.description)
        obj.put("genre", project.genre)
        obj.put("tone", project.tone)
        obj.put("createdAt", project.createdAt)
        obj.put("updatedAt", project.updatedAt)
        obj.put("revision", project.revision)
        obj.put("lorebook", JSONObject(exportLorebookV2Json(project.lorebook)))

        val cardsArr = JSONArray()
        project.characterCards.forEach { card ->
            cardsArr.put(JSONObject().apply {
                put("id", card.id)
                put("name", card.name)
                put("nickname", card.nickname)
                put("roleTitle", card.roleTitle)
                put("factionAffiliation", card.factionAffiliation)
                put("description", card.description)
                put("personality", card.personality)
                put("scenario", card.scenario)
                put("firstMes", card.firstMes)
                put("mesExample", card.mesExample)
                put("creatorNotes", card.creatorNotes)
                put("systemPrompt", card.systemPrompt)
                put("postHistoryInstructions", card.postHistoryInstructions)
                put("alternateGreetings", JSONArray(card.alternateGreetings))
                if (card.alternateGreetingNames.isNotEmpty()) put("alternateGreetingNames", JSONArray(card.alternateGreetingNames))
                put("groupOnlyGreetings", JSONArray(card.groupOnlyGreetings))
                put("tags", JSONArray(card.tags))
                put("creator", card.creator)
                put("characterVersion", card.characterVersion)
                put("specVersion", card.specVersion)
                put("avatarColorHex", card.avatarColorHex)
                if (card.linkedLoreEntryUid != null) put("linkedLoreEntryUid", card.linkedLoreEntryUid)
                put("embedLorebookOnExport", card.embedLorebookOnExport)
                put("archetype", card.archetype)
                put("voiceCadence", card.voiceCadence)
                put("hiddenAgenda", card.hiddenAgenda)
                put("depthPrompt", card.depthPrompt)
                put("depthPromptDepth", card.depthPromptDepth)
                put("depthPromptRole", card.depthPromptRole)
                put("worldBookName", card.worldBookName)
                put("talkativeness", card.talkativeness.toDouble())
                put("rawExtensionsJson", card.rawExtensionsJson)
                put("portraitAssetHash", card.portraitAssetHash)
                val cardAssetsArr = JSONArray()
                card.assets.forEach { a ->
                    cardAssetsArr.put(JSONObject().apply {
                        put("type", a.type)
                        put("uri", a.uri)
                        put("name", a.name)
                        put("ext", a.ext)
                    })
                }
                put("assets", cardAssetsArr)
                put("lumiverseModules", buildLumiverseModulesJson(card))
            })
        }
        obj.put("characterCards", cardsArr)

        // Complete PremiseWizardState serialization
        obj.put("wizardState", JSONObject().apply {
            put("isDetailedMode", project.wizardState.isDetailedMode)
            put("expansionMode", project.wizardState.expansionMode.name)
            put("storyArchetype", project.wizardState.storyArchetype)
            put("freeformScenario", project.wizardState.freeformScenario)
            put("genre", project.wizardState.genre)
            put("subgenre", project.wizardState.subgenre)
            put("era", project.wizardState.era)
            put("vibes", project.wizardState.vibes)
            put("conflict", project.wizardState.conflict)
            put("strangeFactor", project.wizardState.strangeFactor)
            put("protagonist", project.wizardState.protagonist)
            put("mustInclude", project.wizardState.mustInclude)
            put("avoid", project.wizardState.avoid)
            put("hardRules", project.wizardState.hardRules)
            put("tokenCap", project.wizardState.tokenCap)
            put("speculativeMode", project.wizardState.speculativeMode.name)
            put("speculativeIntensity", project.wizardState.speculativeIntensity.name)
            put("lockedCanonEntities", JSONArray(project.wizardState.lockedCanonEntities))
            val pillarsArr = JSONArray()
            project.wizardState.storyPillars.forEach { p ->
                pillarsArr.put(JSONObject().apply {
                    put("id", p.id)
                    put("title", p.title)
                    put("categoryHint", p.categoryHint)
                    put("content", p.content)
                    put("targetModule", p.targetModule.name)
                })
            }
            put("storyPillars", pillarsArr)
        })

        // Complete ForgeConfig serialization
        val cfg = project.forgeConfig
        obj.put("forgeConfig", JSONObject().apply {
            put("generationTarget", cfg.generationTarget.name)
            put("cardConceptType", cfg.cardConceptType.name)
            put("targetEntryCount", cfg.targetEntryCount.coerceIn(10, 250))
            put("lorebookNpcCount", cfg.lorebookNpcCount.coerceIn(0, 250))
            put("sizePreset", cfg.sizePreset.name)
            put("maxTokenCap", cfg.maxTokenCap)
            put("enabledModules", JSONArray(cfg.enabledModules.map { it.name }))
            val customModsArr = JSONArray()
            cfg.customModules.forEach { cm ->
                customModsArr.put(JSONObject().apply {
                    put("id", cm.id)
                    put("name", cm.name)
                    put("description", cm.description)
                    put("defaultType", cm.defaultType.name)
                })
            }
            put("customModules", customModsArr)
            put("enabledCustomModuleIds", JSONArray(cfg.enabledCustomModuleIds.toList()))
            put("enabledProcedural", JSONArray(cfg.enabledGenerators.map { it.name }))
            put("enabledGenerators", JSONArray(cfg.enabledGenerators.map { it.name }))
            val toneObj = JSONObject()
            cfg.toneAxes.forEach { (k, v) -> toneObj.put(k, v) }
            put("toneAxes", toneObj)
            put("castSize", cfg.castSize)
            put("relationshipDensity", cfg.relationshipDensity)
            put("secretDensity", cfg.secretDensity)
            put("keyStrategy", cfg.keyStrategy)
            put("keyStrictness", cfg.keyStrictness)
            put("temperature", cfg.temperature.toDouble())
            put("autoGenerateCharacterCards", cfg.autoGenerateCharacterCards)
            put("enforceNensNaming", cfg.enforceNensNaming)
            put("randomnessLevel", cfg.randomnessLevel)
            put("forgeBatchCountOverride", cfg.forgeBatchCountOverride)
            put("contentDensity", cfg.contentDensity.name)
            put("persistenceMode", cfg.persistenceMode.name)
            put("weightDistribution", cfg.weightDistribution.name)
            put("enableSmartNaming", cfg.enableSmartNaming)
            put("namingStyle", cfg.namingStyle.name)
            put("insertSectionHeaders", cfg.insertSectionHeaders)
            put("enableColorCards", cfg.enableColorCards)
            put("targetPlatform", cfg.targetPlatform.name)
            put("enableTokenDiet", cfg.enableTokenDiet)
            put("enableThreeBookSplit", cfg.enableThreeBookSplit)
            put("enableNpcSplit", cfg.enableNpcSplit)
            put("enableInclusionGroups", cfg.enableInclusionGroups)
            put("enableStateOverrides", cfg.enableStateOverrides)
            put("enableLocationLockBypass", cfg.enableLocationLockBypass)
            put("enableWeightedRandom", cfg.enableWeightedRandom)
            put("enableTemporalTimers", cfg.enableTemporalTimers)
            put("defaultPresenceSticky", cfg.defaultPresenceSticky)
            put("defaultCombatSticky", cfg.defaultCombatSticky)
            put("enableMacros", cfg.enableMacros)
            put("enableLumiverseRouting", cfg.enableLumiverseRouting)
        })

        // Complete WorldDnaAnalysis serialization
        project.dnaAnalysis?.let { dna ->
            obj.put("dnaAnalysis", JSONObject().apply {
                put("logline", dna.logline)
                put("settingSummary", dna.settingSummary)
                put("coreConflict", dna.coreConflict)
                put("themes", JSONArray(dna.themes))
                put("stakes", dna.stakes)
                put("darkness", dna.darkness)
                put("complexity", dna.complexity)
                put("danger", dna.danger)
                put("hope", dna.hope)
                put("mystery", dna.mystery)
                put("clarity", dna.clarity)
                put("originality", dna.originality)
                put("conflictDensity", dna.conflictDensity)
                put("mysteryLoad", dna.mysteryLoad)
                put("castPressure", dna.castPressure)
                put("complexityRisk", dna.complexityRisk)
                put("narrativeHooks", JSONArray(dna.narrativeHooks))
                put("missingPillars", JSONArray(dna.missingPillars))
                val entArr = JSONArray()
                dna.extractedEntities.forEach { e ->
                    entArr.put(JSONObject().apply {
                        put("name", e.name)
                        put("type", e.type.name)
                        put("importance", e.importance)
                        put("summary", e.summary)
                        put("enabled", e.enabled)
                    })
                }
                put("extractedEntities", entArr)
                val recArr = JSONArray()
                dna.recommendations.forEach { r ->
                    recArr.put(JSONObject().apply {
                        put("id", r.id)
                        put("title", r.title)
                        put("rationale", r.rationale)
                        put("impact", r.impact)
                        r.moduleToEnable?.let { put("moduleToEnable", it.name) }
                        if (r.modulesToDisable.isNotEmpty()) {
                            put("modulesToDisable", JSONArray(r.modulesToDisable.map { it.name }))
                        }
                        r.recommendedModulesSet?.let { set ->
                            put("recommendedModulesSet", JSONArray(set.map { it.name }))
                        }
                        r.recommendedSpeculativeMode?.let { put("recommendedSpeculativeMode", it.name) }
                        r.sliderKey?.let { put("sliderKey", it) }
                        r.sliderTargetValue?.let { put("sliderTargetValue", it) }
                        put("selected", r.selected)
                    })
                }
                put("recommendations", recArr)
            })
        }

        // Complete ForgeBlueprint serialization
        project.activeBlueprint?.let { bp ->
            obj.put("activeBlueprint", JSONObject().apply {
                put("universeTitle", bp.universeTitle)
                put("linkingStrategySummary", bp.linkingStrategySummary)
                put("generationTarget", bp.generationTarget.name)
                put("cardConceptType", bp.cardConceptType.name)
                put("batchSize", bp.batchSize)
                bp.plannedPrimaryCard?.let { pc ->
                    put("plannedPrimaryCard", JSONObject().apply {
                        put("id", pc.id)
                        put("name", pc.name)
                        put("nickname", pc.nickname)
                        put("roleTitle", pc.roleTitle)
                        put("factionAffiliation", pc.factionAffiliation)
                        put("description", pc.description)
                        put("personality", pc.personality)
                        put("scenario", pc.scenario)
                        put("firstMes", pc.firstMes)
                        put("mesExample", pc.mesExample)
                        put("creatorNotes", pc.creatorNotes)
                        put("systemPrompt", pc.systemPrompt)
                        put("postHistoryInstructions", pc.postHistoryInstructions)
                        put("alternateGreetings", JSONArray(pc.alternateGreetings))
                        put("groupOnlyGreetings", JSONArray(pc.groupOnlyGreetings))
                        put("tags", JSONArray(pc.tags))
                        put("archetype", pc.archetype)
                        put("voiceCadence", pc.voiceCadence)
                        put("hiddenAgenda", pc.hiddenAgenda)
                        put("embedLorebookOnExport", pc.embedLorebookOnExport)
                    })
                }
                val plansArr = JSONArray()
                bp.plannedEntries.forEach { p ->
                    plansArr.put(JSONObject().apply {
                        put("id", p.id)
                        put("title", p.title)
                        put("module", p.module.name)
                        if (!p.customModuleName.isNullOrBlank()) put("customModuleName", p.customModuleName)
                        put("templateType", p.templateType.name)
                        put("primaryKeys", JSONArray(p.primaryKeys))
                        put("secondaryKeys", JSONArray(p.secondaryKeys))
                        put("shouldMentionEntities", JSONArray(p.shouldMentionEntities))
                        put("briefDirective", p.briefDirective)
                        put("isCharacterCardCandidate", p.isCharacterCardCandidate)
                        put("forgedContent", p.forgedContent)
                        put("isForged", p.isForged)
                        if (!p.lastError.isNullOrBlank()) put("lastError", p.lastError)
                    })
                }
                put("plannedEntries", plansArr)
            })
        }

        if (project.timelineEvents.isNotEmpty()) {
            val timelineArr = JSONArray()
            project.timelineEvents.forEach { event ->
                timelineArr.put(JSONObject().apply {
                    put("id", event.id)
                    put("title", event.title)
                    put("summary", event.summary)
                    put("storyTimeLabel", event.storyTimeLabel)
                    put("sequenceOrder", event.sequenceOrder)
                    put("kind", event.kind.name)
                    put("sourceTurnRef", event.sourceTurnRef)
                    put("involvedEntryUids", JSONArray(event.involvedEntryUids))
                    put("isInferred", event.isInferred)
                    put("expiresAfterStoryLabel", event.expiresAfterStoryLabel)
                    put("conflictState", event.conflictState.name)
                    put("conflictNote", event.conflictNote)
                    put("createdAt", event.createdAt)
                    put("updatedAt", event.updatedAt)
                })
            }
            obj.put("timelineEvents", timelineArr)
        }

        return obj.toString()
    }

    fun deserializeProject(jsonStr: String): UniverseProject {
        val obj = JSONObject(jsonStr)
        val id = obj.optString("id", "universe-default")
        val name = obj.optString("name", "Untitled Universe")
        val description = obj.optString("description", "")
        val genre = obj.optString("genre", "Speculative Fiction")
        val tone = obj.optString("tone", "Atmospheric")
        val createdAt = obj.optLong("createdAt", System.currentTimeMillis())
        val updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
        val revision = obj.optLong("revision", 1L)

        val lorebookObj = obj.optJSONObject("lorebook")
        val lorebook = if (lorebookObj != null) {
            parseLorebookObject(lorebookObj, name)
        } else {
            STLorebookRoot(name = name, description = description)
        }

        fun jsonArrStrings(arr: JSONArray?): List<String> =
            if (arr == null) emptyList() else (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }

        val cards = mutableListOf<CharacterCardV2>()
        val cardsArr = obj.optJSONArray("characterCards")
        if (cardsArr != null) {
            for (i in 0 until cardsArr.length()) {
                val c = cardsArr.optJSONObject(i) ?: continue
                var card = CharacterCardV2(
                    id = c.optString("id"),
                    name = c.optString("name"),
                    nickname = c.optString("nickname", ""),
                    roleTitle = c.optString("roleTitle"),
                    factionAffiliation = c.optString("factionAffiliation"),
                    description = c.optString("description"),
                    personality = c.optString("personality"),
                    scenario = c.optString("scenario"),
                    firstMes = c.optString("firstMes"),
                    mesExample = c.optString("mesExample"),
                    creatorNotes = c.optString("creatorNotes"),
                    systemPrompt = c.optString("systemPrompt"),
                    postHistoryInstructions = c.optString("postHistoryInstructions"),
                    alternateGreetings = jsonArrStrings(c.optJSONArray("alternateGreetings")),
                    alternateGreetingNames = c.optJSONArray("alternateGreetingNames")?.let { arr ->
                        (0 until arr.length()).map { arr.optString(it, "") }
                    } ?: emptyList(),
                    groupOnlyGreetings = jsonArrStrings(c.optJSONArray("groupOnlyGreetings")),
                    tags = jsonArrStrings(c.optJSONArray("tags")),
                    creator = c.optString("creator", "LoreMaster Flex"),
                    characterVersion = c.optString("characterVersion", "3.0"),
                    specVersion = c.optString("specVersion", "3.0"),
                    avatarColorHex = c.optString("avatarColorHex", "#06B6D4"),
                    linkedLoreEntryUid = if (c.has("linkedLoreEntryUid")) c.optInt("linkedLoreEntryUid") else null,
                    embedLorebookOnExport = c.optBoolean("embedLorebookOnExport", true),
                    archetype = c.optString("archetype", ""),
                    voiceCadence = c.optString("voiceCadence", ""),
                    hiddenAgenda = c.optString("hiddenAgenda", ""),
                    depthPrompt = c.optString("depthPrompt", ""),
                    depthPromptDepth = c.optInt("depthPromptDepth", 4),
                    depthPromptRole = c.optString("depthPromptRole", "system"),
                    worldBookName = c.optString("worldBookName", ""),
                    talkativeness = c.optDouble("talkativeness", 0.5).toFloat(),
                    rawExtensionsJson = c.optString("rawExtensionsJson", "{}"),
                    portraitAssetHash = c.optString("portraitAssetHash", "")
                )
                val savedAssetsArr = c.optJSONArray("assets")
                if (savedAssetsArr != null && savedAssetsArr.length() > 0) {
                    val loadedAssets = mutableListOf<CharxAssetDescriptor>()
                    for (aIdx in 0 until savedAssetsArr.length()) {
                        val ao = savedAssetsArr.optJSONObject(aIdx) ?: continue
                        loadedAssets.add(
                            CharxAssetDescriptor(
                                type = ao.optString("type", "icon"),
                                uri = ao.optString("uri", ""),
                                name = ao.optString("name", "main"),
                                ext = ao.optString("ext", "png")
                            )
                        )
                    }
                    if (loadedAssets.isNotEmpty()) {
                        card = card.copy(assets = loadedAssets)
                    }
                }
                c.optJSONObject("lumiverseModules")?.let { lumObj ->
                    card = applyLumiverseJsonToCard(card, lumObj)
                }
                cards.add(card)
            }
        }

        val wObj = obj.optJSONObject("wizardState")
        val wizardState = if (wObj != null) {
            val specMode = runCatching {
                SpeculativeMode.valueOf(wObj.optString("speculativeMode", SpeculativeMode.SPECULATIVE.name))
            }.getOrDefault(SpeculativeMode.SPECULATIVE)
            val specIntensity = runCatching {
                SpeculativeIntensity.valueOf(wObj.optString("speculativeIntensity", SpeculativeIntensity.MODERATE.name))
            }.getOrDefault(SpeculativeIntensity.MODERATE)

            val expMode = runCatching {
                PremiseExpansionMode.valueOf(wObj.optString("expansionMode", PremiseExpansionMode.FLESH_OUT_CANON.name))
            }.getOrDefault(PremiseExpansionMode.FLESH_OUT_CANON)
            val lockedArr = wObj.optJSONArray("lockedCanonEntities")
            val lockedEntities = if (lockedArr != null) {
                (0 until lockedArr.length()).mapNotNull { lockedArr.optString(it).takeIf { s -> s.isNotBlank() } }
            } else emptyList()
            val pillarsArr = wObj.optJSONArray("storyPillars")
            val parsedPillars = mutableListOf<StoryPillar>()
            if (pillarsArr != null) {
                for (i in 0 until pillarsArr.length()) {
                    val po = pillarsArr.optJSONObject(i) ?: continue
                    val mod = runCatching {
                        ForgeModule.valueOf(po.optString("targetModule", ForgeModule.FOUNDATION.name))
                    }.getOrDefault(ForgeModule.FOUNDATION)
                    parsedPillars.add(
                        StoryPillar(
                            id = po.optString("id", java.util.UUID.randomUUID().toString()),
                            title = po.optString("title", "Story Pillar ${i + 1}"),
                            categoryHint = po.optString("categoryHint", "LORE"),
                            content = po.optString("content", ""),
                            targetModule = mod
                        )
                    )
                }
            }

            PremiseWizardState(
                isDetailedMode = wObj.optBoolean("isDetailedMode", true),
                expansionMode = expMode,
                storyArchetype = wObj.optString("storyArchetype", ""),
                freeformScenario = wObj.optString("freeformScenario", ""),
                genre = wObj.optString("genre", genre),
                subgenre = wObj.optString("subgenre", ""),
                era = wObj.optString("era", ""),
                vibes = wObj.optString("vibes", ""),
                conflict = wObj.optString("conflict", ""),
                strangeFactor = wObj.optString("strangeFactor", ""),
                protagonist = wObj.optString("protagonist", ""),
                mustInclude = wObj.optString("mustInclude", ""),
                avoid = wObj.optString("avoid", ""),
                hardRules = wObj.optString("hardRules", ""),
                tokenCap = wObj.optInt("tokenCap", 3500),
                speculativeMode = specMode,
                speculativeIntensity = specIntensity,
                lockedCanonEntities = lockedEntities,
                storyPillars = parsedPillars
            )
        } else PremiseWizardState(genre = genre)

        // Deserialize ForgeConfig
        val cObj = obj.optJSONObject("forgeConfig")
        val defaultCfg = ForgeConfig()
        val forgeConfig = if (cObj != null) {
            val genTarget = runCatching {
                ForgeGenerationTarget.valueOf(cObj.optString("generationTarget", defaultCfg.generationTarget.name))
            }.getOrDefault(defaultCfg.generationTarget)

            val conceptType = runCatching {
                CardConceptType.valueOf(cObj.optString("cardConceptType", defaultCfg.cardConceptType.name))
            }.getOrDefault(defaultCfg.cardConceptType)

            val preset = runCatching {
                GenerationSizePreset.valueOf(cObj.optString("sizePreset", defaultCfg.sizePreset.name))
            }.getOrDefault(defaultCfg.sizePreset)

            val targetEntries = cObj.optInt("targetEntryCount", preset.targetEntries).coerceIn(10, 250)
            val npcCount = cObj.optInt("lorebookNpcCount", defaultCfg.lorebookNpcCount).coerceIn(0, targetEntries)

            val modArr = cObj.optJSONArray("enabledModules")
            val modules = if (modArr != null) {
                (0 until modArr.length()).mapNotNull { idx ->
                    runCatching { ForgeModule.valueOf(modArr.optString(idx)) }.getOrNull()
                }.toSet()
            } else defaultCfg.enabledModules

            val customModsArr = cObj.optJSONArray("customModules")
            val customModules = if (customModsArr != null) {
                (0 until customModsArr.length()).mapNotNull { idx ->
                    val cmObj = customModsArr.optJSONObject(idx) ?: return@mapNotNull null
                    val cmName = cmObj.optString("name", "").trim()
                    if (cmName.isEmpty()) return@mapNotNull null
                    val cmType = runCatching {
                        EntryTemplateType.valueOf(cmObj.optString("defaultType", EntryTemplateType.CONCEPT.name))
                    }.getOrDefault(EntryTemplateType.CONCEPT)
                    CustomForgeModule(
                        id = cmObj.optString("id", java.util.UUID.randomUUID().toString()),
                        name = cmName,
                        description = cmObj.optString("description", ""),
                        defaultType = cmType
                    )
                }
            } else defaultCfg.customModules

            val enabledCustomIdsArr = cObj.optJSONArray("enabledCustomModuleIds")
            val enabledCustomModuleIds = if (enabledCustomIdsArr != null) {
                jsonArrStrings(enabledCustomIdsArr).toSet()
            } else defaultCfg.enabledCustomModuleIds

            val procArr = cObj.optJSONArray("enabledGenerators") ?: cObj.optJSONArray("enabledProcedural")
            val procedurals = if (procArr != null) {
                (0 until procArr.length()).mapNotNull { idx ->
                    runCatching { ProceduralSystemType.valueOf(procArr.optString(idx)) }.getOrNull()
                }.toSet()
            } else defaultCfg.enabledGenerators

            val toneObj = cObj.optJSONObject("toneAxes")
            val tones = if (toneObj != null) {
                val map = defaultCfg.toneAxes.toMutableMap()
                toneObj.keys().forEach { k -> map[k] = toneObj.optInt(k, map[k] ?: 50) }
                map
            } else defaultCfg.toneAxes

            val density = runCatching {
                ProceduralDensity.valueOf(cObj.optString("contentDensity", defaultCfg.contentDensity.name))
            }.getOrDefault(defaultCfg.contentDensity)

            val persistence = runCatching {
                ProceduralPersistence.valueOf(cObj.optString("persistenceMode", defaultCfg.persistenceMode.name))
            }.getOrDefault(defaultCfg.persistenceMode)

            val weightDist = runCatching {
                ProceduralWeightMode.valueOf(cObj.optString("weightDistribution", defaultCfg.weightDistribution.name))
            }.getOrDefault(defaultCfg.weightDistribution)

            val namingStyle = runCatching {
                NamingTaxonomyStyle.valueOf(cObj.optString("namingStyle", defaultCfg.namingStyle.name))
            }.getOrDefault(defaultCfg.namingStyle)

            val targetPlat = runCatching {
                TargetPlatform.valueOf(cObj.optString("targetPlatform", defaultCfg.targetPlatform.name))
            }.getOrDefault(defaultCfg.targetPlatform)

            ForgeConfig(
                generationTarget = genTarget,
                cardConceptType = conceptType,
                targetEntryCount = targetEntries,
                lorebookNpcCount = npcCount,
                sizePreset = preset,
                maxTokenCap = cObj.optInt("maxTokenCap", 0),
                enabledModules = modules,
                customModules = customModules,
                enabledCustomModuleIds = enabledCustomModuleIds,
                enabledProcedural = procedurals,
                enabledGenerators = procedurals,
                toneAxes = tones,
                castSize = cObj.optInt("castSize", npcCount.coerceAtLeast(1)),
                relationshipDensity = cObj.optString("relationshipDensity", defaultCfg.relationshipDensity),
                secretDensity = cObj.optString("secretDensity", defaultCfg.secretDensity),
                keyStrategy = cObj.optString("keyStrategy", defaultCfg.keyStrategy),
                keyStrictness = cObj.optString("keyStrictness", defaultCfg.keyStrictness),
                temperature = cObj.optDouble("temperature", defaultCfg.temperature.toDouble()).toFloat(),
                autoGenerateCharacterCards = cObj.optBoolean("autoGenerateCharacterCards", defaultCfg.autoGenerateCharacterCards),
                enforceNensNaming = cObj.optBoolean("enforceNensNaming", defaultCfg.enforceNensNaming),
                randomnessLevel = cObj.optInt("randomnessLevel", defaultCfg.randomnessLevel),
                forgeBatchCountOverride = cObj.optInt("forgeBatchCountOverride", defaultCfg.forgeBatchCountOverride).coerceIn(0, 12),
                contentDensity = density,
                persistenceMode = persistence,
                weightDistribution = weightDist,
                enableSmartNaming = cObj.optBoolean("enableSmartNaming", defaultCfg.enableSmartNaming),
                namingStyle = namingStyle,
                insertSectionHeaders = cObj.optBoolean("insertSectionHeaders", defaultCfg.insertSectionHeaders),
                enableColorCards = cObj.optBoolean("enableColorCards", defaultCfg.enableColorCards),
                targetPlatform = targetPlat,
                enableTokenDiet = cObj.optBoolean("enableTokenDiet", defaultCfg.enableTokenDiet),
                enableThreeBookSplit = cObj.optBoolean("enableThreeBookSplit", defaultCfg.enableThreeBookSplit),
                enableNpcSplit = cObj.optBoolean("enableNpcSplit", defaultCfg.enableNpcSplit),
                enableInclusionGroups = cObj.optBoolean("enableInclusionGroups", defaultCfg.enableInclusionGroups),
                enableStateOverrides = cObj.optBoolean("enableStateOverrides", defaultCfg.enableStateOverrides),
                enableLocationLockBypass = cObj.optBoolean("enableLocationLockBypass", defaultCfg.enableLocationLockBypass),
                enableWeightedRandom = cObj.optBoolean("enableWeightedRandom", defaultCfg.enableWeightedRandom),
                enableTemporalTimers = cObj.optBoolean("enableTemporalTimers", defaultCfg.enableTemporalTimers),
                defaultPresenceSticky = cObj.optInt("defaultPresenceSticky", defaultCfg.defaultPresenceSticky),
                defaultCombatSticky = cObj.optInt("defaultCombatSticky", defaultCfg.defaultCombatSticky),
                enableMacros = cObj.optBoolean("enableMacros", defaultCfg.enableMacros),
                enableLumiverseRouting = cObj.optBoolean("enableLumiverseRouting", defaultCfg.enableLumiverseRouting)
            )
        } else defaultCfg

        // Deserialize WorldDnaAnalysis
        val dObj = obj.optJSONObject("dnaAnalysis")
        val dnaAnalysis = if (dObj != null) {
            val entArr = dObj.optJSONArray("extractedEntities")
            val entities = mutableListOf<WorldDnaEntity>()
            if (entArr != null) {
                for (i in 0 until entArr.length()) {
                    val eo = entArr.optJSONObject(i) ?: continue
                    val eType = runCatching { EntryTemplateType.valueOf(eo.optString("type")) }
                        .getOrDefault(EntryTemplateType.CONCEPT)
                    entities.add(
                        WorldDnaEntity(
                            name = eo.optString("name"),
                            type = eType,
                            importance = eo.optString("importance", "MAJOR"),
                            summary = eo.optString("summary", ""),
                            enabled = eo.optBoolean("enabled", true)
                        )
                    )
                }
            }
            val recArr = dObj.optJSONArray("recommendations")
            val parsedRecs = mutableListOf<ConfigRecommendation>()
            if (recArr != null && recArr.length() > 0) {
                for (i in 0 until recArr.length()) {
                    val ro = recArr.optJSONObject(i) ?: continue
                    val modToEnable = ro.optString("moduleToEnable").takeIf { it.isNotBlank() }?.let {
                        runCatching { ForgeModule.valueOf(it) }.getOrNull()
                    }
                    val modsToDisable = jsonArrStrings(ro.optJSONArray("modulesToDisable")).mapNotNull {
                        runCatching { ForgeModule.valueOf(it) }.getOrNull()
                    }.toSet()
                    val recModSet = ro.optJSONArray("recommendedModulesSet")?.let { arr ->
                        jsonArrStrings(arr).mapNotNull { runCatching { ForgeModule.valueOf(it) }.getOrNull() }.toSet()
                    }
                    val recSpecMode = ro.optString("recommendedSpeculativeMode").takeIf { it.isNotBlank() }?.let {
                        runCatching { com.example.model.SpeculativeMode.valueOf(it) }.getOrNull()
                    }
                    val sliderK = ro.optString("sliderKey").takeIf { it.isNotBlank() }
                    val sliderV = if (ro.has("sliderTargetValue")) ro.optInt("sliderTargetValue") else null
                    val recTitle = ro.optString("title", "Configure Tailored Modules")
                    parsedRecs.add(
                        ConfigRecommendation(
                            id = ro.optString("id").ifBlank { "rec_${i}_${recTitle.hashCode()}" },
                            title = recTitle,
                            rationale = ro.optString("rationale", ""),
                            impact = ro.optString("impact", "HIGH"),
                            moduleToEnable = modToEnable,
                            modulesToDisable = modsToDisable,
                            recommendedModulesSet = recModSet,
                            recommendedSpeculativeMode = recSpecMode,
                            sliderKey = sliderK,
                            sliderTargetValue = sliderV,
                            selected = ro.optBoolean("selected", true)
                        )
                    )
                }
            }
            val finalRecommendations = parsedRecs.ifEmpty {
                com.example.ai.GeminiLoreService.buildStoryTailoredRecommendations(
                    archetype = wizardState.storyArchetype,
                    rawText = wizardState.freeformScenario.ifBlank { wizardState.conflict },
                    genre = wizardState.genre.ifBlank { genre },
                    pillars = wizardState.storyPillars
                ).mapIndexed { idx, r ->
                    r.copy(id = "rec_${idx}_${r.title.hashCode()}")
                }
            }
            WorldDnaAnalysis(
                logline = dObj.optString("logline"),
                settingSummary = dObj.optString("settingSummary"),
                coreConflict = dObj.optString("coreConflict"),
                themes = jsonArrStrings(dObj.optJSONArray("themes")),
                stakes = dObj.optString("stakes"),
                darkness = dObj.optInt("darkness", 72),
                complexity = dObj.optInt("complexity", 84),
                danger = dObj.optInt("danger", 68),
                hope = dObj.optInt("hope", 38),
                mystery = dObj.optInt("mystery", 88),
                clarity = dObj.optInt("clarity", 90),
                originality = dObj.optInt("originality", 86),
                conflictDensity = dObj.optInt("conflictDensity", 82),
                mysteryLoad = dObj.optInt("mysteryLoad", 78),
                castPressure = dObj.optInt("castPressure", 64),
                complexityRisk = dObj.optInt("complexityRisk", 42),
                extractedEntities = entities,
                narrativeHooks = jsonArrStrings(dObj.optJSONArray("narrativeHooks")),
                missingPillars = jsonArrStrings(dObj.optJSONArray("missingPillars")),
                recommendations = finalRecommendations
            )
        } else if (id == "universe-vaelis-synod") {
            StarterUniverseSeeds.createDefaultUniverses().firstOrNull()?.dnaAnalysis
        } else null

        // Deserialize ForgeBlueprint
        val bpObj = obj.optJSONObject("activeBlueprint")
        val activeBlueprint = if (bpObj != null) {
            val plansArr = bpObj.optJSONArray("plannedEntries")
            val plans = mutableListOf<BlueprintEntryPlan>()
            if (plansArr != null) {
                for (i in 0 until plansArr.length()) {
                    val po = plansArr.optJSONObject(i) ?: continue
                    val mod = runCatching { ForgeModule.valueOf(po.optString("module")) }
                        .getOrDefault(ForgeModule.FOUNDATION)
                    val tpl = runCatching { EntryTemplateType.valueOf(po.optString("templateType")) }
                        .getOrDefault(mod.defaultType)
                    plans.add(
                        BlueprintEntryPlan(
                            id = po.optString("id", "plan_$i"),
                            title = po.optString("title"),
                            module = mod,
                            customModuleName = po.optString("customModuleName", "").takeIf { it.isNotBlank() },
                            templateType = tpl,
                            primaryKeys = jsonArrStrings(po.optJSONArray("primaryKeys")),
                            secondaryKeys = jsonArrStrings(po.optJSONArray("secondaryKeys")),
                            shouldMentionEntities = jsonArrStrings(po.optJSONArray("shouldMentionEntities")),
                            briefDirective = po.optString("briefDirective"),
                            isCharacterCardCandidate = po.optBoolean("isCharacterCardCandidate", false),
                            forgedContent = po.optString("forgedContent", ""),
                            isForged = po.optBoolean("isForged", false),
                            lastError = po.optString("lastError", "").takeIf { it.isNotBlank() }
                        )
                    )
                }
            }
            val bpTarget = runCatching {
                ForgeGenerationTarget.valueOf(bpObj.optString("generationTarget", forgeConfig.generationTarget.name))
            }.getOrDefault(forgeConfig.generationTarget)
            val bpConcept = runCatching {
                CardConceptType.valueOf(bpObj.optString("cardConceptType", forgeConfig.cardConceptType.name))
            }.getOrDefault(forgeConfig.cardConceptType)
            val pcObj = bpObj.optJSONObject("plannedPrimaryCard")
            val plannedCard = if (pcObj != null) {
                CharacterCardV2(
                    id = pcObj.optString("id", "primary-card"),
                    name = pcObj.optString("name", name),
                    nickname = pcObj.optString("nickname", ""),
                    roleTitle = pcObj.optString("roleTitle", bpConcept.defaultRoleLabel),
                    factionAffiliation = pcObj.optString("factionAffiliation", ""),
                    description = pcObj.optString("description", ""),
                    personality = pcObj.optString("personality", ""),
                    scenario = pcObj.optString("scenario", ""),
                    firstMes = pcObj.optString("firstMes", ""),
                    mesExample = pcObj.optString("mesExample", ""),
                    creatorNotes = pcObj.optString("creatorNotes", ""),
                    systemPrompt = pcObj.optString("systemPrompt", ""),
                    postHistoryInstructions = pcObj.optString("postHistoryInstructions", ""),
                    alternateGreetings = jsonArrStrings(pcObj.optJSONArray("alternateGreetings")),
                    groupOnlyGreetings = jsonArrStrings(pcObj.optJSONArray("groupOnlyGreetings")),
                    tags = jsonArrStrings(pcObj.optJSONArray("tags")),
                    archetype = pcObj.optString("archetype", bpConcept.label),
                    voiceCadence = pcObj.optString("voiceCadence", ""),
                    hiddenAgenda = pcObj.optString("hiddenAgenda", ""),
                    embedLorebookOnExport = pcObj.optBoolean("embedLorebookOnExport", bpTarget.includesLorebook)
                )
            } else null

            ForgeBlueprint(
                universeTitle = bpObj.optString("universeTitle", name),
                linkingStrategySummary = bpObj.optString("linkingStrategySummary"),
                plannedEntries = plans,
                plannedPrimaryCard = plannedCard,
                generationTarget = bpTarget,
                cardConceptType = bpConcept,
                batchSize = bpObj.optInt("batchSize", 5)
            )
        } else null

        val timelineEvents = buildList {
            val timelineArr = obj.optJSONArray("timelineEvents")
            if (timelineArr != null) {
                for (i in 0 until timelineArr.length()) {
                    val t = timelineArr.optJSONObject(i) ?: continue
                    val uidsArr = t.optJSONArray("involvedEntryUids")
                    val uids = if (uidsArr == null) emptyList() else (0 until uidsArr.length()).map { uidsArr.optInt(it) }
                    val kind = runCatching {
                        TimelineEventKind.valueOf(t.optString("kind", TimelineEventKind.EVENT.name))
                    }.getOrDefault(TimelineEventKind.EVENT)
                    val conflictState = runCatching {
                        TimelineConflictState.valueOf(t.optString("conflictState", TimelineConflictState.CLEAR.name))
                    }.getOrDefault(TimelineConflictState.CLEAR)
                    add(
                        CanonTimelineEvent(
                            id = t.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                            title = t.optString("title", "Untitled Event"),
                            summary = t.optString("summary", ""),
                            storyTimeLabel = t.optString("storyTimeLabel", ""),
                            sequenceOrder = t.optInt("sequenceOrder", i),
                            kind = kind,
                            sourceTurnRef = t.optString("sourceTurnRef", ""),
                            involvedEntryUids = uids,
                            isInferred = t.optBoolean("isInferred", false),
                            expiresAfterStoryLabel = t.optString("expiresAfterStoryLabel", ""),
                            conflictState = conflictState,
                            conflictNote = t.optString("conflictNote", ""),
                            createdAt = t.optLong("createdAt", createdAt),
                            updatedAt = t.optLong("updatedAt", updatedAt)
                        )
                    )
                }
            }
        }

        return UniverseProject(
            id = id,
            name = name,
            description = description,
            genre = genre,
            tone = tone,
            createdAt = createdAt,
            updatedAt = updatedAt,
            revision = revision,
            lorebook = lorebook,
            characterCards = cards,
            wizardState = wizardState,
            forgeConfig = forgeConfig,
            dnaAnalysis = dnaAnalysis,
            activeBlueprint = activeBlueprint,
            timelineEvents = timelineEvents
        )
    }

    /**
     * Wraps a serialized world into a portable JSON backup envelope with explicit opt-in
     * for including or omitting durable World History checkpoints.
     */
    fun exportPortableBackupJson(
        project: UniverseProject,
        checkpoints: List<WorldCheckpoint> = emptyList(),
        includeCheckpoints: Boolean = false
    ): String {
        val root = JSONObject()
            .put("format", "loremaster_portable_backup_v1")
            .put("exportedAt", System.currentTimeMillis())
            .put("includesCheckpoints", includeCheckpoints)
            .put("project", JSONObject(serializeProject(project)))
        if (includeCheckpoints) {
            val arr = JSONArray()
            checkpoints.forEach { cp ->
                arr.put(
                    JSONObject()
                        .put("id", cp.id)
                        .put("worldId", cp.worldId)
                        .put("label", cp.label)
                        .put("origin", cp.origin)
                        .put("revision", cp.revision)
                        .put("entryCount", cp.entryCount)
                        .put("cardCount", cp.cardCount)
                        .put("timelineCount", cp.timelineCount)
                        .put("createdAt", cp.createdAt)
                        .put("snapshotJson", cp.snapshotJson)
                )
            }
            root.put("checkpoints", arr)
        }
        return root.toString(2)
    }
}
