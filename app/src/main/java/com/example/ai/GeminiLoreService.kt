package com.example.ai

import android.util.Log
import com.example.model.AiProviderType
import com.example.model.ArchitectActionType
import com.example.model.ArchitectMessage
import com.example.model.ArchitectProposal
import com.example.model.BlueprintEntryPlan
import com.example.model.CanonProfile
import com.example.model.CanonSuggestion
import com.example.model.CardConceptType
import com.example.model.CharacterCardV2
import com.example.model.ConfigRecommendation
import com.example.model.ConnectionProfile
import com.example.model.EntryTemplateType
import com.example.model.ForgeBlueprint
import com.example.model.ForgeConfig
import com.example.model.ForgeGenerationTarget
import com.example.model.ForgeModule
import com.example.model.LumiverseModulesConfig
import com.example.model.PremiseWizardState
import com.example.model.STCharacterFilter
import com.example.model.STEntry
import com.example.model.UniverseProject
import com.example.model.WorldDnaAnalysis
import com.example.model.WorldDnaEntity
import com.example.model.CreationWizardConfig
import com.example.model.CardSlimDownResult
import com.example.model.DeltaLorebookProposal
import com.example.model.DeltaUpdateType
import com.example.model.LoreCategoryTag
import com.example.domain.DynamicPromptBuilder
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "GeminiLoreService"

/**
 * Live telemetry state emitted while any AI generation or reasoning task is running.
 * Allows the UI to display a collapsible live reasoning log, token stream preview,
 * provider/model badge, and an explicit Cancel button (with no forced timeout).
 */
data class AiReasoningTelemetry(
    val isGenerating: Boolean = false,
    val taskTitle: String = "",
    val activeModelBadge: String = "Built-in Gemini 2.5 Flash",
    val steps: List<String> = emptyList(),
    val reasoningText: String = "",
    val outputPreview: String = "",
    val chunksReceived: Int = 0,
    val startedAtEpochMs: Long = 0L
) {
    val thinkingStreamText: String
        get() = reasoningText.ifBlank { steps.joinToString("\n") }
    val stageLabel: String
        get() = taskTitle
    val modelName: String
        get() = activeModelBadge
}

/**
 * Centralized AI Service Layer for LoreMaster Flex.
 * Supports:
 * 1. Built-in Gemini via Firebase AI Logic (`gemini-3.8-flash`) with real-time `generateContentStream`
 * 2. BYOK Connection Profiles (`OpenRouter`, `NanoGPT`, `Google AI Studio`, `Custom OpenAI-Compatible`)
 *    with live SSE streaming & `<think>` / `reasoning_content` extraction
 * 3. Instant Offline Synthesis Mode (Mock Mode) for zero-latency local testing
 */
object GeminiLoreService {

    private val _reasoningTelemetry = MutableStateFlow(AiReasoningTelemetry())
    val reasoningTelemetry: StateFlow<AiReasoningTelemetry> = _reasoningTelemetry.asStateFlow()

    @Volatile
    var activeProfile: ConnectionProfile = ConnectionProfile()

    // Internal system prompts — never exposed in user-facing textareas
    private const val NENS_NAMING_DIRECTIVE = """
NENS v3.0 (Narrative Entity Naming System):
- NEVER use overused AI-default names (e.g., Elara, Kael, Thorne, Vance, Lyra, Aethelgard, Whispering Woods, Shadow Syndicate).
- Construct culturally grounded, phonetically distinct names drawing from the premise's era, linguistics, and material culture.
- Pair every faction, landmark, and character with a concrete epithet or sensory hallmark.
"""

    private val WRITER_BRACKET_DIRECTIVE = """
SillyTavern & Lumiverse (World Books) High-Performance Lore Architecture:
1. TOKEN HYGIENE & DELIMITERS:
   - Begin EVERY entry with four dashes ('----') on the very first line to establish a strict token boundary preventing stacked prompt bleeding.
   - Follow '----' with compact metadata headers (Name:, AKA:, Type:, Location:), followed by evocative, high-density prose.
2. STRUCTURED SCENE TAGS:
   - For locations, factions, and events, use explicit directives: Definition:, Sensory Anchors:, Atmosphere:, and Pacing / Phases:.
3. WORLD RULES & STATE ANCHORS:
   - For WORLD_RULE entries, format as: ---- followed by newline, then RULE: [Axiom / Metaphysical Law]. [Mechanism: how it operates]. Violation WILL [immediate narrative consequence].
4. DYNAMIC HOOKS & LUMIVERSE MACROS:
   - Support Lumiverse variables ({{@var}}, {{\${'$'}}var}}), conditionals ({{if @var >= 1}}...{{/if}}), random pickers ({{pick::A::B::C}}), dice rolls ({{roll::1d20}}), and active reaction hooks: {{char}} will instantly...
5. CROSS-LINKING & RECURSION:
   - Explicitly weave the exact names of 2-3 companion entities into each entry's prose so recursive keyword activation fires reliably.
"""

    private val textModel by lazy {
        Firebase.ai.generativeModel(modelName = "gemini-3.8-flash")
    }

    private val dnaSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "logline" to Schema.string("One-sentence high-concept hook"),
                "settingSummary" to Schema.string("Condensed world setting overview"),
                "coreConflict" to Schema.string("Central ideological or factional struggle"),
                "stakes" to Schema.string("What happens if the conflict boils over"),
                "themes" to Schema.array(Schema.string(), "3-5 thematic pillars"),
                "darkness" to Schema.integer("0-100 tone score"),
                "complexity" to Schema.integer("0-100 tone score"),
                "danger" to Schema.integer("0-100 tone score"),
                "hope" to Schema.integer("0-100 tone score"),
                "mystery" to Schema.integer("0-100 tone score"),
                "narrativeHooks" to Schema.array(Schema.string(), "3 actionable roleplay mystery hooks"),
                "missingPillars" to Schema.array(Schema.string(), "2-3 underdeveloped world-building areas"),
                "entities" to Schema.array(
                    Schema.obj(
                        properties = mapOf(
                            "name" to Schema.string(),
                            "type" to Schema.string("WORLD_RULE, CHARACTER, LOCATION, FACTION, ITEM, or CONCEPT"),
                            "importance" to Schema.string("CORE, MAJOR, or SUPPORTING"),
                            "summary" to Schema.string()
                        )
                    )
                )
            )
        )
    }

    private val dnaModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = dnaSchema
            }
        )
    }

    private val blueprintSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "universeTitle" to Schema.string("Evocative universe title"),
                "linkingStrategySummary" to Schema.string("How entries cross-reference one another"),
                "entries" to Schema.array(
                    Schema.obj(
                        properties = mapOf(
                            "title" to Schema.string(),
                            "module" to Schema.string("foundation, characters, locations, factions, objects, systems, secrets, dynamics, or lexicon"),
                            "templateType" to Schema.string("WORLD_RULE, CHARACTER, LOCATION, FACTION, ITEM, SCENE_EVENT, DIALOGUE_PATTERN, DYNAMIC_TRIGGER, or CONCEPT"),
                            "primaryKeys" to Schema.array(Schema.string()),
                            "secondaryKeys" to Schema.array(Schema.string()),
                            "shouldMentionEntities" to Schema.array(Schema.string()),
                            "briefDirective" to Schema.string(),
                            "isCharacterCardCandidate" to Schema.boolean()
                        )
                    )
                )
            )
        )
    }

    private val blueprintModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = blueprintSchema
            }
        )
    }

    private val batchForgeSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "forgedEntries" to Schema.array(
                    Schema.obj(
                        properties = mapOf(
                            "title" to Schema.string(),
                            "content" to Schema.string("Rich bracketed SillyTavern V2 content"),
                            "primaryKeys" to Schema.array(Schema.string()),
                            "secondaryKeys" to Schema.array(Schema.string())
                        )
                    )
                )
            )
        )
    }

    private val batchForgeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = batchForgeSchema
            }
        )
    }

    private fun beginTelemetry(taskTitle: String, initialStep: String) {
        val profile = activeProfile
        val badge = "${profile.providerType.label} • ${profile.modelId.ifBlank { profile.providerType.defaultModel }}"
        _reasoningTelemetry.value = AiReasoningTelemetry(
            isGenerating = true,
            taskTitle = taskTitle,
            activeModelBadge = badge,
            steps = listOf(initialStep),
            reasoningText = "",
            outputPreview = "",
            chunksReceived = 0,
            startedAtEpochMs = System.currentTimeMillis()
        )
    }

    fun appendReasoningStep(step: String) {
        _reasoningTelemetry.update { current ->
            current.copy(steps = (current.steps + step).takeLast(40))
        }
    }

    private fun appendStreamDelta(reasoningDelta: String = "", contentDelta: String = "") {
        _reasoningTelemetry.update { current ->
            val nextReasoning = if (reasoningDelta.isNotEmpty()) {
                (current.reasoningText + reasoningDelta).takeLast(32000)
            } else current.reasoningText
            val nextPreview = if (contentDelta.isNotEmpty()) {
                (current.outputPreview + contentDelta).takeLast(12000)
            } else current.outputPreview
            current.copy(
                reasoningText = nextReasoning,
                outputPreview = nextPreview,
                chunksReceived = current.chunksReceived + 1
            )
        }
    }

    fun endTelemetry() {
        _reasoningTelemetry.update { it.copy(isGenerating = false) }
    }

    /**
     * Unified dispatcher that runs either:
     * - Built-in Firebase AI Logic with live `generateContentStream` (and fallback to `generateContent`)
     * - Or BYOK ConnectionProfile (`OpenRouter`, `NanoGPT`, `Google AI Studio`, `Custom OpenAI`)
     * Without any forced timeout so the user can watch the reasoning stream and cancel whenever they want.
     */
    private suspend fun executeModelCall(
        taskTitle: String,
        systemInstruction: String,
        userPrompt: String,
        firebaseModel: GenerativeModel,
        expectJson: Boolean,
        jsonInstructionSuffix: String = ""
    ): String {
        val profile = activeProfile
        beginTelemetry(
            taskTitle = taskTitle,
            initialStep = "Initializing ${profile.providerType.label} (${profile.modelId.ifBlank { profile.providerType.defaultModel }})..."
        )
        try {
            coroutineContext.ensureActive()
            return if (profile.providerType == AiProviderType.BUILT_IN_GEMINI) {
                executeBuiltInGeminiStream(
                    fullPrompt = "$systemInstruction\n\n$userPrompt",
                    firebaseModel = firebaseModel
                )
            } else {
                val combinedUserPrompt = if (expectJson && jsonInstructionSuffix.isNotBlank()) {
                    "$userPrompt\n\nIMPORTANT: Return ONLY valid JSON matching this structure:\n$jsonInstructionSuffix"
                } else {
                    userPrompt
                }
                executeByokProfileCall(
                    profile = profile,
                    systemInstruction = systemInstruction,
                    userPrompt = combinedUserPrompt,
                    expectJson = expectJson
                )
            }
        } finally {
            endTelemetry()
        }
    }

    private suspend fun executeBuiltInGeminiStream(
        fullPrompt: String,
        firebaseModel: GenerativeModel
    ): String {
        appendReasoningStep("Connecting to Built-in Gemini stream (no timeout cap)...")
        val fullBuilder = StringBuilder()
        var streamSucceeded = false
        try {
            firebaseModel.generateContentStream(fullPrompt).collect { chunk ->
                coroutineContext.ensureActive()
                val delta = chunk.text.orEmpty()
                if (delta.isNotEmpty()) {
                    fullBuilder.append(delta)
                    appendStreamDelta(
                        reasoningDelta = if (fullBuilder.length < 400) delta else "",
                        contentDelta = delta
                    )
                    if (_reasoningTelemetry.value.chunksReceived == 1) {
                        appendReasoningStep("Receiving live token stream from Gemini...")
                    }
                }
            }
            streamSucceeded = fullBuilder.isNotEmpty()
        } catch (ce: CancellationException) {
            throw ce
        } catch (streamErr: Throwable) {
            Log.w(TAG, "Stream fallback to single generateContent: ${streamErr.message}")
            appendReasoningStep("Switching to direct structured generation...")
        }

        if (!streamSucceeded) {
            coroutineContext.ensureActive()
            val response = firebaseModel.generateContent(fullPrompt)
            val text = response.text.orEmpty()
            fullBuilder.append(text)
            appendStreamDelta(contentDelta = text.take(800))
        }
        appendReasoningStep("Synthesis complete (${fullBuilder.length} chars).")
        return fullBuilder.toString().trim()
    }

    /**
     * Null-safe string helper for org.json.JSONObject.
     * Prevents `"content": null` or `"reasoning": null` from returning the literal 4-char string `"null"`.
     */
    private fun JSONObject.safeStr(key: String): String {
        if (isNull(key)) return ""
        val v = optString(key, "")
        return if (v == "null") "" else v
    }

    private suspend fun executeByokProfileCall(
        profile: ConnectionProfile,
        systemInstruction: String,
        userPrompt: String,
        expectJson: Boolean
    ): String = withContext(Dispatchers.IO) {
        val apiKey = profile.apiKey.trim()
        if (apiKey.isBlank()) {
            throw IllegalStateException("API key is empty for profile '${profile.name}'. Open Connection Profiles in the top bar to enter your ${profile.providerType.label} API key, or switch to Built-in Gemini.")
        }
        val modelId = profile.modelId.trim().ifBlank { profile.providerType.defaultModel }
        val isReasoningModel = modelId.contains("r1", ignoreCase = true) ||
            modelId.contains("reason", ignoreCase = true) ||
            modelId.contains("think", ignoreCase = true) ||
            profile.providerType == AiProviderType.NANOGPT

        val effectiveMaxTokens = if (isReasoningModel) {
            maxOf(profile.maxTokens, 16384)
        } else if (expectJson) {
            maxOf(profile.maxTokens, 8192)
        } else {
            maxOf(profile.maxTokens, 8192)
        }

        if (profile.providerType == AiProviderType.GOOGLE_AI_STUDIO) {
            appendReasoningStep("Dispatching request to Google AI Studio REST API ($modelId)...")
            val base = profile.baseUrl.trim().trimEnd('/').ifBlank { AiProviderType.GOOGLE_AI_STUDIO.defaultBaseUrl }
            val endpoint = "$base/models/$modelId:generateContent?key=$apiKey"
            val payload = JSONObject().apply {
                put(
                    "contents",
                    JSONArray().put(
                        JSONObject().put(
                            "parts",
                            JSONArray().put(JSONObject().put("text", "$systemInstruction\n\n$userPrompt"))
                        )
                    )
                )
                put(
                    "generationConfig",
                    JSONObject().apply {
                        put("temperature", profile.temperature.toDouble())
                        put("maxOutputTokens", effectiveMaxTokens)
                        if (expectJson) {
                            put("responseMimeType", "application/json")
                        }
                    }
                )
            }
            val rawResponse = postJsonHttp(endpoint, payload.toString(), emptyMap())
            val root = JSONObject(rawResponse)
            val text = root.optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
                ?.optJSONObject(0)
                ?.safeStr("text")
                .orEmpty()
            appendStreamDelta(contentDelta = text.take(1000))
            return@withContext extractThinkBlocksAndClean(text)
        }

        // OpenAI-compatible chat completions (OpenRouter, NanoGPT, Custom OpenAI)
        val base = profile.baseUrl.trim().trimEnd('/').ifBlank { profile.providerType.defaultBaseUrl }
        val endpoint = if (base.endsWith("/chat/completions")) base else "$base/chat/completions"
        appendReasoningStep("Connecting to ${profile.providerType.label} ($modelId)...")

        val messagesArr = JSONArray().apply {
            put(JSONObject().put("role", "system").put("content", systemInstruction))
            put(JSONObject().put("role", "user").put("content", userPrompt))
        }
        val payload = JSONObject().apply {
            put("model", modelId)
            put("messages", messagesArr)
            put("temperature", profile.temperature.toDouble())
            put("max_tokens", effectiveMaxTokens)
            put("stream", true)
            if (profile.includeReasoning && profile.providerType == AiProviderType.OPENROUTER) {
                put("include_reasoning", true)
            }
        }

        val headers = mutableMapOf(
            "Authorization" to "Bearer $apiKey",
            "Content-Type" to "application/json",
            "Accept" to "text/event-stream, application/json"
        )
        if (profile.providerType == AiProviderType.OPENROUTER) {
            headers["HTTP-Referer"] = "https://loremaster.aistudio.app"
            headers["X-Title"] = "LoreMaster Flex"
        }

        val contentBuilder = StringBuilder()
        val reasoningBuilder = StringBuilder()
        val rawNonSseLines = StringBuilder()

        runCatching {
            val url = URL(endpoint)
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 30_000
                readTimeout = 0 // No forced read timeout; cancellable by user
                doOutput = true
                headers.forEach { (k, v) -> setRequestProperty(k, v) }
            }

            try {
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                    writer.write(payload.toString())
                    writer.flush()
                }
                val status = conn.responseCode
                if (status !in 200..299) {
                    val errBody = runCatching {
                        conn.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                    }.getOrDefault("")
                    throw IllegalStateException("${profile.providerType.label} HTTP $status: ${errBody.take(260)}")
                }

                val contentType = conn.contentType.orEmpty()
                BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { reader ->
                    if (contentType.contains("text/event-stream", ignoreCase = true)) {
                        appendReasoningStep("Streaming live tokens & reasoning from ${profile.providerType.label}...")
                        var line: String?
                        var isInsideThinkTag = false

                        while (reader.readLine().also { line = it } != null) {
                            coroutineContext.ensureActive()
                            val trimmed = line?.trim() ?: continue
                            if (trimmed.isEmpty()) continue
                            if (!trimmed.startsWith("data:")) {
                                if (trimmed.startsWith("{")) rawNonSseLines.append(trimmed)
                                continue
                            }
                            val dataStr = trimmed.removePrefix("data:").trim()
                            if (dataStr == "[DONE]" || dataStr.isEmpty()) continue
                            runCatching {
                                val chunkJson = JSONObject(dataStr)
                                val choice0 = chunkJson.optJSONArray("choices")?.optJSONObject(0)
                                val deltaObj = choice0?.optJSONObject("delta") ?: choice0?.optJSONObject("message")
                                if (deltaObj != null) {
                                    val reasoningPiece = deltaObj.safeStr("reasoning").ifEmpty {
                                        deltaObj.safeStr("reasoning_content")
                                    }
                                    val contentPiece = deltaObj.safeStr("content").ifEmpty {
                                        deltaObj.safeStr("text")
                                    }

                                    // Route dedicated reasoning fields directly to reasoning telemetry
                                    if (reasoningPiece.isNotEmpty()) {
                                        reasoningBuilder.append(reasoningPiece)
                                        appendStreamDelta(reasoningDelta = reasoningPiece)
                                    }

                                    // Filter <think>...</think> if the provider streams thoughts inside content
                                    if (contentPiece.isNotEmpty()) {
                                        val piece = contentPiece
                                        if (!isInsideThinkTag && piece.contains("<think>", ignoreCase = true)) {
                                            isInsideThinkTag = true
                                        }

                                        if (isInsideThinkTag) {
                                            if (piece.contains("</think>", ignoreCase = true)) {
                                                val thinkPart = piece.substringBefore("</think>")
                                                val postThink = piece.substringAfter("</think>")
                                                isInsideThinkTag = false
                                                if (thinkPart.isNotEmpty()) {
                                                    val cleanThink = thinkPart.replace("<think>", "", ignoreCase = true)
                                                    reasoningBuilder.append(cleanThink)
                                                    appendStreamDelta(reasoningDelta = cleanThink)
                                                }
                                                if (postThink.isNotEmpty()) {
                                                    contentBuilder.append(postThink)
                                                    appendStreamDelta(contentDelta = postThink)
                                                }
                                            } else {
                                                val cleanThink = piece.replace("<think>", "", ignoreCase = true)
                                                reasoningBuilder.append(cleanThink)
                                                appendStreamDelta(reasoningDelta = cleanThink)
                                            }
                                        } else {
                                            contentBuilder.append(piece)
                                            appendStreamDelta(contentDelta = piece)
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        val body = reader.readText()
                        parseNonStreamOpenAiResponse(body, contentBuilder, reasoningBuilder)
                    }
                }
            } finally {
                runCatching { conn.disconnect() }
            }
        }.onFailure { err ->
            if (err is CancellationException) throw err
            Log.w(TAG, "Streaming BYOK attempt encountered issue (${err.message}), retrying non-stream...")
        }

        if (contentBuilder.isEmpty() && rawNonSseLines.isNotEmpty()) {
            runCatching { parseNonStreamOpenAiResponse(rawNonSseLines.toString(), contentBuilder, reasoningBuilder) }
        }

        var cleanedResult = extractThinkBlocksAndClean(contentBuilder.toString())

        // If reasoning model put a valid JSON object in reasoning_content when content was empty
        if (cleanedResult.isBlank() && reasoningBuilder.isNotEmpty() && expectJson) {
            val fromReasoning = reasoningBuilder.toString().trim()
            if (fromReasoning.contains("{") && fromReasoning.contains("}")) {
                runCatching {
                    val candidate = extractSafeJsonObject(fromReasoning)
                    cleanedResult = candidate.toString()
                }
            }
        }

        // Automatic fallback to non-streaming call if streaming returned blank or truncated before JSON/markdown
        if (cleanedResult.isBlank() || (expectJson && !cleanedResult.contains("{"))) {
            coroutineContext.ensureActive()
            appendReasoningStep("Completing ${profile.providerType.label} response via direct non-stream synthesis...")
            val directPrompt = if (expectJson) {
                "$userPrompt\n\nCRITICAL: Return ONLY a single valid JSON object. Do NOT output reasoning or thinking tags."
            } else {
                "$userPrompt\n\nCRITICAL: Return ONLY the final requested document in clean Markdown. Begin directly with '# CORE PREMISE'. Do NOT output internal thinking or scratchpad notes."
            }
            val nonStreamMessages = JSONArray().apply {
                put(JSONObject().put("role", "system").put("content", systemInstruction))
                put(JSONObject().put("role", "user").put("content", directPrompt))
            }
            val nonStreamPayload = JSONObject().apply {
                put("model", modelId)
                put("messages", nonStreamMessages)
                put("temperature", profile.temperature.toDouble())
                put("max_tokens", effectiveMaxTokens)
                put("stream", false)
            }
            val fallbackBody = postJsonHttp(
                endpoint = endpoint,
                bodyJson = nonStreamPayload.toString(),
                headers = headers.filterKeys { it != "Accept" }
            )
            val fallbackContent = StringBuilder()
            val fallbackReasoning = StringBuilder()
            parseNonStreamOpenAiResponse(fallbackBody, fallbackContent, fallbackReasoning)
            val candidate = extractThinkBlocksAndClean(fallbackContent.toString())
            if (candidate.isNotBlank()) {
                cleanedResult = candidate
            } else if (expectJson && fallbackReasoning.contains("{") && fallbackReasoning.contains("}")) {
                runCatching {
                    cleanedResult = extractSafeJsonObject(fallbackReasoning.toString()).toString()
                }
            }
        }

        if (cleanedResult.isBlank()) {
            throw IllegalStateException("${profile.providerType.label} returned an empty response. Try again or test another model in Connection Profiles.")
        }
        cleanedResult
    }

    private fun parseNonStreamOpenAiResponse(
        body: String,
        contentBuilder: StringBuilder,
        reasoningBuilder: StringBuilder
    ) {
        val trimmed = body.trim()
        if (trimmed.isEmpty()) return
        val json = JSONObject(trimmed)
        val choice0 = json.optJSONArray("choices")?.optJSONObject(0)
        val msgObj = choice0?.optJSONObject("message") ?: choice0?.optJSONObject("delta") ?: json
        val reasoning = msgObj.safeStr("reasoning").ifEmpty {
            msgObj.safeStr("reasoning_content")
        }
        val content = msgObj.safeStr("content").ifEmpty {
            choice0?.safeStr("text").orEmpty().ifEmpty { json.safeStr("output") }
        }
        if (reasoning.isNotEmpty()) {
            reasoningBuilder.append(reasoning)
            appendStreamDelta(reasoningDelta = reasoning.take(1500))
        }
        if (content.isNotEmpty()) {
            contentBuilder.append(content)
            appendStreamDelta(contentDelta = content.take(1200))
        }
    }

    private fun postJsonHttp(
        endpoint: String,
        bodyJson: String,
        headers: Map<String, String>
    ): String {
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 30_000
            readTimeout = 0 // User-cancellable without artificial timeout
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            headers.forEach { (k, v) -> setRequestProperty(k, v) }
        }
        try {
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use {
                it.write(bodyJson)
                it.flush()
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                val err = runCatching { conn.errorStream?.bufferedReader()?.readText().orEmpty() }.getOrDefault("")
                throw IllegalStateException("HTTP $code: ${err.take(240)}")
            }
            return conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            runCatching { conn.disconnect() }
        }
    }

    /**
     * Extracts `<think>...</think>` blocks into the live reasoning telemetry and returns the clean output.
     * Also detects unclosed `<think>` tags or thinking monologues and removes them so they never pollute
     * the user's Scenario Seed, Lorebook entries, or Character Cards.
     */
    private fun extractThinkBlocksAndClean(raw: String): String {
        var current = raw

        // 1. Strip all closed <think>...</think> blocks
        val thinkRegex = Regex("<think>([\\s\\S]*?)</think>", RegexOption.IGNORE_CASE)
        val matches = thinkRegex.findAll(current).toList()
        if (matches.isNotEmpty()) {
            val extractedThoughts = matches.joinToString("\n") { it.groupValues[1].trim() }
            appendStreamDelta(reasoningDelta = "\n$extractedThoughts")
            current = current.replace(thinkRegex, "").trim()
        }

        // 2. Strip unclosed <think> tag if stream was truncated or model omitted </think>
        if (current.contains("<think>", ignoreCase = true)) {
            val afterOpen = current.substringAfter("<think>", "").trim()
            val jsonBraceIdx = afterOpen.indexOf('{')
            val markdownHeaderIdx = listOf(
                afterOpen.indexOf("\n# "),
                afterOpen.indexOf("\n## "),
                afterOpen.indexOf("\n### "),
                afterOpen.indexOf("\n**CORE PREMISE"),
                afterOpen.indexOf("\n**Core Premise"),
                afterOpen.indexOf("\n# CORE PREMISE"),
                afterOpen.indexOf("\n---")
            ).filter { it >= 0 }.minOrNull() ?: -1

            current = when {
                jsonBraceIdx >= 0 -> {
                    appendStreamDelta(reasoningDelta = "\n${afterOpen.substring(0, jsonBraceIdx).trim()}")
                    afterOpen.substring(jsonBraceIdx).trim()
                }
                markdownHeaderIdx >= 0 -> {
                    appendStreamDelta(reasoningDelta = "\n${afterOpen.substring(0, markdownHeaderIdx).trim()}")
                    afterOpen.substring(markdownHeaderIdx).trim()
                }
                else -> {
                    // Entire unclosed block was reasoning! Route to telemetry and return blank
                    appendStreamDelta(reasoningDelta = "\n$afterOpen")
                    ""
                }
            }
        }

        // 3. Detect and remove thinking monologue preambles if a model wrote reasoning in prose without <think> tags
        // e.g., "The user wants a rich structured Scenario Seed... Let's design: ... # CORE PREMISE"
        val headerPatterns = listOf(
            "\n# CORE PREMISE",
            "\n# Core Premise",
            "\n## CORE PREMISE",
            "\n## Core Premise",
            "\n## 1. CORE PREMISE",
            "\n# SCENARIO SEED",
            "\n**CORE PREMISE",
            "\n**Core Premise",
            "\n# "
        )
        val firstHeaderIdx = headerPatterns.map { current.indexOf(it) }
            .filter { it >= 0 }
            .minOrNull() ?: -1

        val lowerTrim = current.trimStart().lowercase()
        val looksLikePlanningMonologue = lowerTrim.startsWith("the user wants") ||
            lowerTrim.startsWith("need to avoid") ||
            lowerTrim.startsWith("let's design") ||
            lowerTrim.startsWith("let's think") ||
            lowerTrim.startsWith("i need to") ||
            lowerTrim.startsWith("thinking process") ||
            lowerTrim.startsWith("thought process") ||
            lowerTrim.contains("need naming:") ||
            lowerTrim.contains("avoid generic ai names") ||
            lowerTrim.contains("let's design:")

        if (firstHeaderIdx > 0 && looksLikePlanningMonologue) {
            val preamble = current.substring(0, firstHeaderIdx).trim()
            appendStreamDelta(reasoningDelta = "\n$preamble")
            current = current.substring(firstHeaderIdx).trim()
        } else if (firstHeaderIdx < 0 && current.isNotBlank() && looksLikePlanningMonologue) {
            // Entire response was an unclosed thinking monologue that got cut off before emitting headers!
            appendStreamDelta(reasoningDelta = "\n$current")
            current = ""
        }

        return current.trim()
    }

    /**
     * Safely extracts a JSONObject even if a BYOK model wraps JSON in markdown code fences, prose, or trailing commas.
     */
    private fun extractSafeJsonObject(raw: String): JSONObject {
        val cleaned = extractThinkBlocksAndClean(raw)
            .replace(Regex("```json", RegexOption.IGNORE_CASE), "")
            .replace("```", "")
            .trim()

        fun sanitizeJsonCandidate(candidate: String): String {
            return candidate
                .replace(Regex(",\\s*([}\\]])"), "$1")
                .trim()
        }

        runCatching { return JSONObject(sanitizeJsonCandidate(cleaned)) }

        val firstBrace = cleaned.indexOf('{')
        val lastBrace = cleaned.lastIndexOf('}')
        if (firstBrace >= 0 && lastBrace > firstBrace) {
            val sub = sanitizeJsonCandidate(cleaned.substring(firstBrace, lastBrace + 1))
            runCatching { return JSONObject(sub) }
        }
        throw IllegalArgumentException("Model response did not contain a valid JSON object.")
    }

    /**
     * Tests a user's Connection Profile in Settings and returns latency + model response.
     */
    suspend fun testConnectionProfile(profile: ConnectionProfile): Result<String> {
        val previous = activeProfile
        return runCatching {
            activeProfile = profile
            val start = System.currentTimeMillis()
            val reply = executeModelCall(
                taskTitle = "Testing Connection: ${profile.name}",
                systemInstruction = "You are a connectivity check endpoint.",
                userPrompt = "Reply with a short confirmation: 'LoreMaster Flex connected.'",
                firebaseModel = textModel,
                expectJson = false
            )
            val elapsedMs = System.currentTimeMillis() - start
            "Connected to ${profile.providerType.label} (${profile.modelId.ifBlank { profile.providerType.defaultModel }}) in ${elapsedMs}ms — ${reply.take(80)}"
        }.also {
            activeProfile = previous
        }
    }

    /**
     * Stage 1A: Generates a rich Scenario Seed from the Premise Wizard fields.
     */
    suspend fun generatePremiseSeed(
        wizard: PremiseWizardState,
        useMockMode: Boolean
    ): Result<String> {
        if (useMockMode) {
            return Result.success(synthesizeMockPremiseSeed(wizard))
        }
        return runCatching {
            appendReasoningStep("Analyzing 8 Premise Pillars & Speculative Realism Gate (${wizard.speculativeMode.label})...")
            val systemPrompt = buildString {
                appendLine("You are the Scenario Seed Architect for SillyTavern & Lumiverse world-building.")
                appendLine("CRITICAL DIRECTIVE: Output ONLY the final Scenario Seed document in clean Markdown. Begin directly with '# CORE PREMISE'. Do NOT output internal planning notes, thinking scratchpads, or conversational preambles.")
                appendLine(NENS_NAMING_DIRECTIVE)
            }
            val userPrompt = buildString {
                appendLine("Synthesize a rich, structured Scenario Seed in clean Markdown with sections: # CORE PREMISE, # WORLD AXIOMS, # FACTIONS AT WAR, # KEY CAST SEEDS, # LOCATIONS, # RELICS & SYSTEMS, and # OPENING ROLEPLAY HOOKS.")
                appendLine("\nUSER WIZARD INPUTS:")
                appendLine(wizard.buildEffectivePremise())
                appendLine("\nREMINDER: Begin directly with '# CORE PREMISE'. No conversational filler, no internal thinking.")
            }
            val rawText = executeModelCall(
                taskTitle = "Synthesizing AI Scenario Seed",
                systemInstruction = systemPrompt,
                userPrompt = userPrompt,
                firebaseModel = textModel,
                expectJson = false
            )
            val cleaned = extractThinkBlocksAndClean(rawText)
            if (cleaned.isBlank()) {
                synthesizeMockPremiseSeed(wizard)
            } else {
                cleaned
            }
        }.onFailure { e ->
            if (e is CancellationException) throw e
            Log.e(TAG, "generatePremiseSeed failed", e)
        }
    }

    /**
     * Stage 1B: Extracts World DNA metrics, entities, missing pillars, and config recommendations.
     * Resilient to BYOK / NanoGPT formatting variations.
     */
    suspend fun analyzePremiseDna(
        wizard: PremiseWizardState,
        useMockMode: Boolean
    ): Result<WorldDnaAnalysis> {
        if (useMockMode) {
            return Result.success(synthesizeMockDna(wizard))
        }
        return runCatching {
            val systemPrompt = "You are the World DNA Diagnostic Engine. Always output a single valid JSON object and nothing else.\n$NENS_NAMING_DIRECTIVE"
            val userPrompt = "Analyze this creative premise and extract structured World DNA metrics, core entities, narrative hooks, and missing world-building pillars.\n\nPREMISE:\n${wizard.buildEffectivePremise()}"
            val jsonSchemaHint = """{"logline":"...","settingSummary":"...","coreConflict":"...","stakes":"...","themes":["..."],"darkness":70,"complexity":80,"danger":65,"hope":45,"mystery":85,"narrativeHooks":["..."],"missingPillars":["..."],"entities":[{"name":"...","type":"FACTION|CHARACTER|LOCATION|WORLD_RULE|ITEM|CONCEPT","importance":"CORE|MAJOR","summary":"..."}]}"""
            val jsonText = executeModelCall(
                taskTitle = "Extracting World DNA & Structural Pillars",
                systemInstruction = systemPrompt,
                userPrompt = userPrompt,
                firebaseModel = dnaModel,
                expectJson = true,
                jsonInstructionSuffix = jsonSchemaHint
            )
            val parsedObj = runCatching { extractSafeJsonObject(jsonText) }.getOrNull()
            if (parsedObj != null) {
                parseDnaJson(parsedObj, wizard)
            } else {
                // Resilient fallback if a BYOK model returned markdown text instead of strict JSON
                val baseDna = synthesizeMockDna(wizard)
                val firstLine = jsonText.lines().firstOrNull { it.isNotBlank() }?.take(160) ?: baseDna.logline
                baseDna.copy(
                    logline = firstLine,
                    settingSummary = jsonText.take(280).ifBlank { baseDna.settingSummary }
                )
            }
        }.onFailure { e ->
            if (e is CancellationException) throw e
            Log.e(TAG, "analyzePremiseDna failed", e)
        }
    }

    /**
     * Stage 2: Generates the structural ForgeBlueprint based on:
     * - `config.generationTarget` (`LOREBOOK_ONLY`, `CHARACTER_CARD_ONLY`, or `CARD_WITH_LOREBOOK`)
     * - `config.cardConceptType` (`Type A` Single Character .. `Type E` Universe/Simulator)
     * - `config.targetEntryCount` (`10..250` entries, keyword-triggered without artificial token caps)
     * - `config.lorebookNpcCount` (number of NPC entries stored inside the Lorebook)
     */
    suspend fun generateBlueprint(
        project: UniverseProject,
        wizard: PremiseWizardState,
        config: ForgeConfig,
        useMockMode: Boolean
    ): Result<ForgeBlueprint> {
        if (useMockMode) {
            return Result.success(synthesizeMockBlueprint(project, wizard, config))
        }
        return runCatching {
            val totalEntries = if (config.generationTarget.includesLorebook) {
                config.targetEntryCount.coerceIn(10, 250)
            } else 0
            val npcEntries = if (config.generationTarget.includesLorebook) {
                config.lorebookNpcCount.coerceIn(0, totalEntries)
            } else 0

            val plannedCard = if (config.generationTarget.includesCard) {
                appendReasoningStep("Designing ${config.cardConceptType.label} CHARX / CCV3 Card...")
                generateConceptPrimaryCard(project, wizard, config, useMockMode = false)
            } else null

            if (!config.generationTarget.includesLorebook) {
                return@runCatching ForgeBlueprint(
                    universeTitle = project.name,
                    linkingStrategySummary = "Standalone ${config.cardConceptType.label} CHARX / CCV3 Character Card (no Lorebook entries requested).",
                    plannedEntries = emptyList(),
                    plannedPrimaryCard = plannedCard,
                    generationTarget = config.generationTarget,
                    cardConceptType = config.cardConceptType,
                    batchSize = 5
                )
            }

            // Request up to 25 seed blueprint entries from the LLM in a single structured call, then scale to exact targetEntryCount (10..250)
            val llmSeedCount = minOf(25, totalEntries)
            val llmNpcCount = minOf(npcEntries, llmSeedCount)
            val wizardPromptRules = DynamicPromptBuilder.buildLorebookSynthesisPrompt(
                config = config.toCreationWizardConfig(),
                universeTitle = project.name,
                premiseText = wizard.buildEffectivePremise()
            )
            val systemPrompt = "You are the SillyTavern V2 & Lumiverse Lorebook Architect.\n$NENS_NAMING_DIRECTIVE\n\n$wizardPromptRules"
            val userPrompt = buildString {
                appendLine("Design a tightly interconnected blueprint of $llmSeedCount Lorebook entries across these enabled modules: ${config.enabledModules.joinToString { it.id }}.")
                appendLine("IMPORTANT: Include $llmNpcCount NPC entries (module='characters', templateType='CHARACTER') stored directly inside the Lorebook as keyword-triggered entries.")
                if (config.enableNpcSplit) {
                    appendLine("3-PART NPC ARCHITECTURE ACTIVE: For major NPCs, plan 3 linked entries per character: '1. Identity' (Name trigger), '2. Presence & Demeanor' (action triggers), and '3. Secrets & Deep Lore' (selective secondary keys).")
                }
                appendLine("Note: Lorebook entries are keyword-triggered on demand (not all injected at once), so there is NO context token cap.")
                if (config.generationTarget.includesCard) {
                    appendLine("Primary Attached Card Concept: ${config.cardConceptType.label} — ${config.cardConceptType.description}")
                }
                appendLine("Procedural Systems Enabled: ${config.enabledGenerators.joinToString { it.title }}.")
                appendLine("Procedural Tuning: Randomness=${config.randomnessLevel}%, Density=${config.contentDensity.label}, Persistence=${config.persistenceMode.label}, Weights=${config.weightDistribution.label}.")
                appendLine("Ensure every entry specifies 2-3 shouldMentionEntities so entries cross-link into a cohesive recursive web.")
                appendLine("\n$wizardPromptRules")
                appendLine("\nUNIVERSE PREMISE:\n${wizard.buildEffectivePremise()}")
            }
            val jsonHint = """{"universeTitle":"...","linkingStrategySummary":"...","entries":[{"title":"...","module":"foundation","templateType":"WORLD_RULE","primaryKeys":["..."],"secondaryKeys":["..."],"shouldMentionEntities":["..."],"briefDirective":"...","isCharacterCardCandidate":false}]}"""
            val jsonText = executeModelCall(
                taskTitle = "Architecting Interconnected Blueprint ($totalEntries Entries, $npcEntries NPCs)",
                systemInstruction = systemPrompt,
                userPrompt = userPrompt,
                firebaseModel = blueprintModel,
                expectJson = true,
                jsonInstructionSuffix = jsonHint
            )
            val baseBp = runCatching { parseBlueprintJson(extractSafeJsonObject(jsonText)) }
                .getOrElse { synthesizeMockBlueprint(project, wizard, config) }

            ensureTargetBlueprintScale(
                baseBlueprint = baseBp,
                project = project,
                wizard = wizard,
                config = config,
                plannedCard = plannedCard
            )
        }.onFailure { e ->
            if (e is CancellationException) throw e
            Log.e(TAG, "generateBlueprint failed", e)
        }
    }

    /**
     * Stage 3: Forges rich bracketed SillyTavern V2 content for a batch of BlueprintEntryPlan items.
     */
    suspend fun forgeBlueprintBatch(
        project: UniverseProject,
        batch: List<BlueprintEntryPlan>,
        useMockMode: Boolean
    ): Result<List<BlueprintEntryPlan>> {
        if (useMockMode) {
            return Result.success(batch.map { synthesizeMockForgedPlan(project, it) })
        }
        return runCatching {
            val wizardPromptRules = DynamicPromptBuilder.buildLorebookSynthesisPrompt(
                config = project.forgeConfig.toCreationWizardConfig(),
                universeTitle = project.name,
                premiseText = project.wizardState.buildEffectivePremise()
            )
            val systemPrompt = "You are the Master Lorebook Writer for '${project.name}' (${project.genre}).\n$NENS_NAMING_DIRECTIVE\n$WRITER_BRACKET_DIRECTIVE\n\n$wizardPromptRules"
            val userPrompt = buildString {
                appendLine("Write complete, evocative SillyTavern V2 content (180-320 characters minimum) for each planned entry below.")
                if (project.forgeConfig.enableTokenDiet) {
                    appendLine("CRITICAL: Begin EVERY entry's content with '----' on line 1, followed immediately by '[Entity: <Name> (<Category>)]' on line 2 so the entry is never anonymous to the LLM.")
                }
                appendLine("You MUST explicitly mention each entry's `shouldMentionEntities` inside its prose.")
                batch.forEachIndexed { idx, item ->
                    appendLine("\n${idx + 1}. TITLE: ${item.title} | TYPE: ${item.templateType.name} | KEYS: ${item.primaryKeys.joinToString(", ")}")
                    appendLine("   MUST MENTION ENTITIES: ${item.shouldMentionEntities.joinToString(", ")}")
                    appendLine("   DIRECTIVE: ${item.briefDirective}")
                }
            }
            val jsonHint = """{"forgedEntries":[{"title":"...","content":"...","primaryKeys":["..."],"secondaryKeys":["..."]}]}"""
            val responseText = executeModelCall(
                taskTitle = "Forging Batch (${batch.firstOrNull()?.title.orEmpty()})",
                systemInstruction = systemPrompt,
                userPrompt = userPrompt,
                firebaseModel = batchForgeModel,
                expectJson = true,
                jsonInstructionSuffix = jsonHint
            )
            val json = extractSafeJsonObject(responseText)
            val arr = json.optJSONArray("forgedEntries") ?: JSONArray()
            val forgedByTitle = mutableMapOf<String, JSONObject>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                forgedByTitle[obj.optString("title").lowercase()] = obj
            }

            batch.mapIndexed { idx, plan ->
                val matched = forgedByTitle[plan.title.lowercase()] ?: arr.optJSONObject(idx)
                if (matched != null) {
                    val content = matched.optString("content").ifBlank { synthesizeMockForgedPlan(project, plan).forgedContent }
                    plan.copy(
                        forgedContent = content,
                        isForged = true
                    )
                } else {
                    synthesizeMockForgedPlan(project, plan)
                }
            }
        }.onFailure { e ->
            if (e is CancellationException) throw e
            Log.e(TAG, "forgeBlueprintBatch failed", e)
        }
    }

    /**
     * AI Entry Enhancer / Continue / Keyword Optimizer for the Studio Entry Editor.
     */
    suspend fun enhanceEntryContent(
        project: UniverseProject,
        entry: STEntry,
        mode: String, // "EXPAND", "CONTINUE", "FIX_KEYS"
        useMockMode: Boolean
    ): Result<STEntry> {
        if (useMockMode) {
            return Result.success(synthesizeMockEnhancedEntry(project, entry, mode))
        }
        return runCatching {
            val otherNames = project.lorebook.entries
                .filter { it.uid != entry.uid }
                .map { it.comment.substringBefore("—").trim() }
                .take(6)

            val prompt = when (mode) {
                "FIX_KEYS" -> """
                    Suggest 4-6 specific, non-generic SillyTavern activation keywords (comma-separated only) for this Lorebook entry in '${project.name}':
                    Title: ${entry.comment}
                    Content: ${entry.content}
                    Return ONLY a comma-separated list of keywords.
                """.trimIndent()
                "CONTINUE" -> """
                    Continue and deepen this SillyTavern V2 Lorebook entry for '${project.name}' (${project.genre}).
                    Cross-reference at least one of these canonical entities: ${otherNames.joinToString(", ")}.
                    Keep the bracketed data style if present.
                    Current Title: ${entry.comment}
                    Current Content: ${entry.content}
                """.trimIndent()
                else -> """
                    Rewrite and expand this SillyTavern V2 Lorebook entry into a rich, high-signal bracketed record for '${project.name}' (${project.genre}).
                    Weave in cross-references to: ${otherNames.joinToString(", ")}.
                    Template Type: ${entry.classifyType().name} (${entry.classifyType().bracketTemplate})
                    Current Title: ${entry.comment}
                    Current Content: ${entry.content}
                """.trimIndent()
            }

            val output = executeModelCall(
                taskTitle = "Enhancing '${entry.comment}' ($mode)",
                systemInstruction = WRITER_BRACKET_DIRECTIVE,
                userPrompt = prompt,
                firebaseModel = textModel,
                expectJson = false
            )
            if (output.isBlank()) throw IllegalStateException("Empty enhancement response.")
            if (mode == "FIX_KEYS") {
                val keys = output.split(",", "\n")
                    .map { it.trim().removePrefix("-").trim() }
                    .filter { it.length >= 3 }
                    .take(7)
                entry.copy(key = keys.ifEmpty { entry.key })
            } else {
                entry.copy(content = output)
            }
        }.onFailure { e ->
            if (e is CancellationException) throw e
            Log.e(TAG, "enhanceEntryContent failed", e)
        }
    }

    /**
     * Live Architect Co-Pilot: Responds to user requests and generates actionable 1-tap proposals.
     */
    /**
     * Live Architect Co-Pilot: Responds to user requests, captures the live reasoning trace for the
     * collapsible Agent Reasoning Box inside the dialog, and generates ONLY relevant 1-tap proposals
     * with full power to edit any field of any Character Card (alternateGreetings, firstMes, description,
     * personality, scenario, mesExample, systemPrompt, tags) or any Lorebook Entry.
     */
    suspend fun askArchitectCoPilot(
        project: UniverseProject,
        activeEntry: STEntry?,
        activeCard: CharacterCardV2?,
        userPrompt: String,
        useMockMode: Boolean
    ): Result<ArchitectMessage> {
        val targetCard = activeCard ?: project.characterCards.firstOrNull()
        if (useMockMode) {
            val mockReasoning = buildString {
                appendLine("1. Parsing user request: \"$userPrompt\"")
                appendLine("2. Inspecting active context: World '${project.name}' (${project.lorebook.entries.size} entries, ${project.characterCards.size} cards).")
                if (targetCard != null) {
                    appendLine("3. Target Character Card: '${targetCard.name}' (${targetCard.alternateGreetings.size} existing alternate greetings).")
                }
                if (activeEntry != null) {
                    appendLine("4. Selected Lorebook Entry: #${activeEntry.uid} '${activeEntry.comment}'.")
                }
                appendLine("5. Synthesizing strictly relevant 1-tap proposals tailored to the user's request.")
            }.trim()
            val proposals = buildSmartArchitectProposals(
                project = project,
                activeEntry = activeEntry,
                activeCard = targetCard,
                userPrompt = userPrompt,
                aiReply = ""
            )
            return Result.success(
                ArchitectMessage(
                    isUser = false,
                    text = synthesizeArchitectReplyText(project, activeEntry, targetCard, userPrompt, proposals),
                    reasoningText = mockReasoning,
                    proposals = proposals
                )
            )
        }
        return runCatching {
            val entrySummary = project.lorebook.entries.take(20).joinToString("\n") {
                "- [UID #${it.uid} | ${it.detectCategoryTag().code}] ${it.comment} (keys: ${it.key.joinToString(", ")})"
            }
            val cardSummary = project.characterCards.joinToString("\n") {
                "- [Card ID: ${it.id}] ${it.name} (${it.roleTitle}, Faction: ${it.factionAffiliation}, Alt Greetings: ${it.alternateGreetings.size})"
            }
            val taxonomyRules = DynamicPromptBuilder.buildNamingTaxonomyPromptRules(
                enableSmartNaming = project.forgeConfig.enableSmartNaming,
                namingStyle = project.forgeConfig.namingStyle,
                insertSectionHeaders = project.forgeConfig.insertSectionHeaders
            )
            val fullPrompt = buildString {
                appendLine("Active Universe: ${project.name} (${project.genre} — ${project.tone})")
                appendLine("Lorebook Entries (${project.lorebook.entries.size} total):\n$entrySummary")
                appendLine("Character Cards (${project.characterCards.size} total):\n$cardSummary")
                if (activeEntry != null) {
                    appendLine("\nCurrently Selected Lorebook Entry (UID #${activeEntry.uid}): ${activeEntry.comment}")
                    appendLine("- Keys: ${activeEntry.key.joinToString(", ")} | Secondary Keys: ${activeEntry.keysecondary.joinToString(", ")} (selective=${activeEntry.selective}, selectiveLogic=${activeEntry.selectiveLogic})")
                    appendLine("- Injection: constant=${activeEntry.constant}, disable=${activeEntry.disable}, position=${activeEntry.position}, order=${activeEntry.order}, depth=${activeEntry.depth}, role=${activeEntry.role}")
                    appendLine("- Mechanics: sticky=${activeEntry.sticky}, cooldown=${activeEntry.cooldown}, delay=${activeEntry.delay}, probability=${activeEntry.probability} (useProbability=${activeEntry.useProbability})")
                    appendLine("- Group & Recursion: group='${activeEntry.group}', groupOverride=${activeEntry.groupOverride}, groupWeight=${activeEntry.groupWeight}, preventRecursion=${activeEntry.preventRecursion}, excludeRecursion=${activeEntry.excludeRecursion}, excludeGreeting=${activeEntry.excludeGreeting}, ignoreBudget=${activeEntry.ignoreBudget}")
                    appendLine("- Content:\n${activeEntry.content}")
                }
                if (targetCard != null) {
                    appendLine("\nActive Character Card (${targetCard.name} — ID: ${targetCard.id}):")
                    appendLine("- Nickname: ${targetCard.nickname} | Role: ${targetCard.roleTitle} | Faction: ${targetCard.factionAffiliation} | Creator: ${targetCard.creator} | Version: ${targetCard.characterVersion}")
                    appendLine("- Description: ${targetCard.description.take(300)}")
                    appendLine("- Personality: ${targetCard.personality.take(240)}")
                    appendLine("- Scenario: ${targetCard.scenario.take(240)}")
                    appendLine("- Opening Greeting (first_mes): ${targetCard.firstMes.take(350)}")
                    appendLine("- Archetype: ${targetCard.archetype} | Voice Cadence: ${targetCard.voiceCadence} | Hidden Agenda: ${targetCard.hiddenAgenda}")
                    appendLine("- Lumiverse Module: ${targetCard.lumiverseModules.moduleName} (HUD: ${targetCard.lumiverseModules.stateTrackerFields.joinToString(", ")}; Quick Replies: ${targetCard.lumiverseModules.customActions.joinToString(", ") { it.label }})")
                    appendLine("- Existing Alternate Greetings (${targetCard.alternateGreetings.size}):")
                    targetCard.alternateGreetings.forEachIndexed { i, g ->
                        appendLine("  [${i + 1}] ${g.take(180)}")
                    }
                }
                appendLine("\n$taxonomyRules")
                appendLine(
                    """
                    INSTRUCTIONS FOR LIVE WORLD ARCHITECT:
                    1. Answer the user's request directly and helpfully in Markdown.
                    2. You have FULL POWER to inspect and propose edits to any field in the Character Card (alternate_greetings, groupOnlyGreetings, first_mes, description, personality, scenario, mes_example, creatorNotes, system_prompt, post_history_instructions, roleTitle, factionAffiliation, nickname, creator, characterVersion, archetype, voiceCadence, hiddenAgenda, tags, lumiversePresetName, customQuickReplies, statusHudTemplate) AND any of the 39 fields in the Lorebook Entry (creating entries, updating existing entries by UID, deleting entries, or formatting titles).
                    3. At the VERY END of your response, emit a `<<<ARCHITECT_ACTIONS>>>` JSON array containing ONLY the exact actions that fulfill the user's request (NEVER include unrelated suggestions!):
                    <<<ARCHITECT_ACTIONS>>>
                    [
                      {
                        "action": "ADD_ALTERNATE_GREETINGS" | "REPLACE_ALTERNATE_GREETINGS" | "UPDATE_CHARACTER_CARD" | "CREATE_CHARACTER_CARD" | "CREATE_ENTRY" | "UPDATE_ENTRY" | "DELETE_ENTRY" | "AUTO_LINK_UNIVERSE" | "BATCH_FORMAT_TITLES",
                        "title": "Short button title",
                        "summary": "1-sentence description of what this applies",
                        "targetEntryUid": 101,
                        "alternateGreetings": ["Full text of new alternate greeting 1...", "Full text of new alternate greeting 2..."],
                        "cardUpdates": {
                          "name": "...",
                          "nickname": "...",
                          "roleTitle": "...",
                          "factionAffiliation": "...",
                          "description": "...",
                          "personality": "...",
                          "scenario": "...",
                          "firstMes": "...",
                          "mesExample": "...",
                          "creatorNotes": "...",
                          "systemPrompt": "...",
                          "postHistoryInstructions": "...",
                          "archetype": "...",
                          "voiceCadence": "...",
                          "hiddenAgenda": "...",
                          "tags": "tag1, tag2",
                          "customQuickReplies": "Action 1, Action 2",
                          "statusHudTemplate": "HP, Sanity, Standing"
                        },
                        "entry": {
                          "uid": 101,
                          "comment": "[NPC] Name — 1. Identity",
                          "key": ["key1", "key2"],
                          "keysecondary": ["sec1"],
                          "selective": true,
                          "selectiveLogic": 0,
                          "content": "----\n[Entity: Name (Character)]\n...",
                          "constant": false,
                          "disable": false,
                          "position": 1,
                          "order": 78,
                          "depth": 4,
                          "role": "system",
                          "sticky": 0,
                          "cooldown": 0,
                          "delay": 0,
                          "probability": 100,
                          "useProbability": true,
                          "group": "characters",
                          "groupOverride": false,
                          "groupWeight": 100,
                          "useGroupScoring": false,
                          "preventRecursion": true,
                          "excludeRecursion": false,
                          "delayUntilRecursion": false,
                          "excludeGreeting": false,
                          "ignoreBudget": false
                        }
                      }
                    ]
                    <<<END_ACTIONS>>>
                    """.trimIndent()
                )
                appendLine("\nUSER REQUEST: $userPrompt")
            }

            val rawReply = executeModelCall(
                taskTitle = "World Architect Co-Pilot Reasoning",
                systemInstruction = "You are the Live World Architect inside LoreMaster Flex, an expert SillyTavern V2, CCV3 & Lumiverse `.charx` assistant with full authority to edit Character Cards and Lorebooks.",
                userPrompt = fullPrompt,
                firebaseModel = textModel,
                expectJson = false
            )

            // Capture reasoning trace from telemetry (or synthesize a transparent step summary if model didn't emit <think> blocks)
            val cleanedReplyWithActions = extractThinkBlocksAndClean(rawReply)
            val telemetrySnap = _reasoningTelemetry.value
            val capturedReasoning = buildString {
                if (telemetrySnap.reasoningText.isNotBlank()) {
                    appendLine(telemetrySnap.reasoningText.trim())
                } else {
                    appendLine("• Analyzed user request: \"${userPrompt.take(120)}\"")
                    if (targetCard != null) {
                        appendLine("• Inspected active Character Card '${targetCard.name}' (${targetCard.alternateGreetings.size} alternate greetings, ~${targetCard.estimateCardTokens()} tokens).")
                    }
                    if (activeEntry != null) {
                        appendLine("• Inspected selected Lorebook Entry #${activeEntry.uid} '${activeEntry.comment}'.")
                    }
                    appendLine("• Steps executed: ${telemetrySnap.steps.joinToString(" → ")}")
                }
            }.trim()

            // Strip <<<ARCHITECT_ACTIONS>>>...<<<END_ACTIONS>>> from the visible chat text
            val visibleReply = cleanedReplyWithActions
                .substringBefore("<<<ARCHITECT_ACTIONS>>>")
                .trim()

            val proposals = buildSmartArchitectProposals(
                project = project,
                activeEntry = activeEntry,
                activeCard = targetCard,
                userPrompt = userPrompt,
                aiReply = cleanedReplyWithActions
            )

            ArchitectMessage(
                isUser = false,
                text = visibleReply.ifBlank {
                    synthesizeArchitectReplyText(project, activeEntry, targetCard, userPrompt, proposals)
                },
                reasoningText = capturedReasoning,
                proposals = proposals
            )
        }.onFailure { e ->
            if (e is CancellationException) throw e
            Log.e(TAG, "askArchitectCoPilot failed", e)
        }
    }

    /**
     * Parses structured `<<<ARCHITECT_ACTIONS>>>` JSON emitted by the AI, or extracts greetings/edits
     * directly from the AI's markdown reply & user intent so ONLY relevant proposals are shown.
     */
    private fun buildSmartArchitectProposals(
        project: UniverseProject,
        activeEntry: STEntry?,
        activeCard: CharacterCardV2?,
        userPrompt: String,
        aiReply: String
    ): List<ArchitectProposal> {
        val proposals = mutableListOf<ArchitectProposal>()
        val lowerPrompt = userPrompt.lowercase()
        val targetCard = activeCard ?: project.characterCards.firstOrNull()
        val nextUid = (project.lorebook.entries.maxOfOrNull { it.uid } ?: 100) + 1
        val smartNaming = project.forgeConfig.enableSmartNaming
        val namingStyle = project.forgeConfig.namingStyle

        // 1. Parse explicit <<<ARCHITECT_ACTIONS>>> JSON array if the AI emitted one
        if (aiReply.contains("<<<ARCHITECT_ACTIONS>>>")) {
            val actionsBlock = aiReply
                .substringAfter("<<<ARCHITECT_ACTIONS>>>", "")
                .substringBefore("<<<END_ACTIONS>>>")
                .trim()
            val arr = extractSafeJsonArray(actionsBlock)
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val actionStr = obj.optString("action", "").uppercase()
                val title = obj.optString("title", "Apply Architect Change")
                val summary = obj.optString("summary", "Applies the requested modification.")

                when (actionStr) {
                    "ADD_ALTERNATE_GREETINGS", "REPLACE_ALTERNATE_GREETINGS" -> {
                        val greetArr = obj.optJSONArray("alternateGreetings")
                        val greets = mutableListOf<String>()
                        if (greetArr != null) {
                            for (gIdx in 0 until greetArr.length()) {
                                val g = greetArr.optString(gIdx).trim()
                                if (g.isNotBlank()) greets.add(g)
                            }
                        }
                        if (greets.isNotEmpty() && targetCard != null) {
                            val actType = if (actionStr == "REPLACE_ALTERNATE_GREETINGS") {
                                ArchitectActionType.REPLACE_ALTERNATE_GREETINGS
                            } else {
                                ArchitectActionType.ADD_ALTERNATE_GREETINGS
                            }
                            proposals.add(
                                ArchitectProposal(
                                    actionType = actType,
                                    title = title.ifBlank { "Add ${greets.size} Alternate Greeting(s) to '${targetCard.name}'" },
                                    summary = summary,
                                    beforePreview = "Current Alternate Greetings on '${targetCard.name}': ${targetCard.alternateGreetings.size}",
                                    afterPreview = greets.mapIndexed { idx, g -> "[Greeting +${idx + 1}] ${g.take(220)}…" }.joinToString("\n\n"),
                                    targetCardId = targetCard.id,
                                    newAlternateGreetings = greets
                                )
                            )
                        }
                    }
                    "UPDATE_CHARACTER_CARD" -> {
                        val updatesObj = obj.optJSONObject("cardUpdates")
                        val map = mutableMapOf<String, String>()
                        if (updatesObj != null) {
                            updatesObj.keys().forEach { k ->
                                val v = updatesObj.safeStr(k).trim()
                                if (v.isNotBlank()) map[k] = v
                            }
                        }
                        if (map.isNotEmpty() && targetCard != null) {
                            val beforeSummary = map.keys.joinToString("\n") { k ->
                                val oldVal = when (k) {
                                    "name" -> targetCard.name
                                    "nickname" -> targetCard.nickname
                                    "roleTitle" -> targetCard.roleTitle
                                    "factionAffiliation" -> targetCard.factionAffiliation
                                    "description" -> targetCard.description.take(120)
                                    "personality" -> targetCard.personality.take(120)
                                    "scenario" -> targetCard.scenario.take(120)
                                    "firstMes", "first_mes" -> targetCard.firstMes.take(120)
                                    "mesExample", "mes_example" -> targetCard.mesExample.take(120)
                                    "creatorNotes", "creator_notes" -> targetCard.creatorNotes.take(120)
                                    "systemPrompt", "system_prompt" -> targetCard.systemPrompt.take(120)
                                    "postHistoryInstructions", "post_history_instructions" -> targetCard.postHistoryInstructions.take(120)
                                    "archetype" -> targetCard.archetype
                                    "voiceCadence" -> targetCard.voiceCadence
                                    "hiddenAgenda" -> targetCard.hiddenAgenda
                                    else -> "(current)"
                                }
                                "• $k: $oldVal"
                            }
                            proposals.add(
                                ArchitectProposal(
                                    actionType = ArchitectActionType.UPDATE_CHARACTER_CARD,
                                    title = title.ifBlank { "Update '${targetCard.name}' Card Fields (${map.keys.joinToString(", ")})" },
                                    summary = summary,
                                    beforePreview = beforeSummary,
                                    afterPreview = map.entries.joinToString("\n") { (k, v) -> "• $k: ${v.take(160)}" },
                                    targetCardId = targetCard.id,
                                    cardFieldUpdates = map
                                )
                            )
                        }
                    }
                    "CREATE_CHARACTER_CARD" -> {
                        val updatesObj = obj.optJSONObject("cardUpdates")
                        val newName = updatesObj?.safeStr("name")?.ifBlank { "New Character" } ?: "New Character"
                        val card = CharacterCardV2(
                            name = newName,
                            nickname = updatesObj?.safeStr("nickname")?.ifBlank { newName.substringBefore(" ") } ?: newName.substringBefore(" "),
                            roleTitle = updatesObj?.safeStr("roleTitle").orEmpty().ifBlank { "Key Figure of ${project.name}" },
                            factionAffiliation = updatesObj?.safeStr("factionAffiliation").orEmpty(),
                            description = updatesObj?.safeStr("description").orEmpty(),
                            personality = updatesObj?.safeStr("personality").orEmpty(),
                            scenario = updatesObj?.safeStr("scenario").orEmpty(),
                            firstMes = updatesObj?.safeStr("firstMes").orEmpty(),
                            mesExample = updatesObj?.safeStr("mesExample").orEmpty(),
                            creatorNotes = updatesObj?.safeStr("creatorNotes").orEmpty(),
                            systemPrompt = updatesObj?.safeStr("systemPrompt").orEmpty(),
                            postHistoryInstructions = updatesObj?.safeStr("postHistoryInstructions").orEmpty()
                        )
                        proposals.add(
                            ArchitectProposal(
                                actionType = ArchitectActionType.CREATE_CHARACTER_CARD,
                                title = title.ifBlank { "Create Character Card: $newName" },
                                summary = summary,
                                beforePreview = "(New Character Card)",
                                afterPreview = "Card: ${card.name} (${card.roleTitle})\nFirst Mes: ${card.firstMes.take(160)}",
                                proposedCard = card
                            )
                        )
                    }
                    "CREATE_ENTRY", "UPDATE_ENTRY" -> {
                        val entryObj = obj.optJSONObject("entry")
                        if (entryObj != null) {
                            fun arrToList(ja: JSONArray?): List<String> =
                                if (ja == null) emptyList() else (0 until ja.length()).mapNotNull { ja.optString(it).takeIf { s -> s.isNotBlank() } }
                            val targetUid = obj.optInt("targetEntryUid", entryObj.optInt("uid", activeEntry?.uid ?: nextUid))
                            val existing = project.lorebook.entries.find { it.uid == targetUid }
                            val rawComment = entryObj.safeStr("comment").ifBlank { existing?.comment ?: "New Lore Entry" }
                            val rawContent = entryObj.safeStr("content").ifBlank { existing?.content ?: "" }
                            val keys = arrToList(entryObj.optJSONArray("key")).ifEmpty { existing?.key ?: listOf(rawComment.substringBefore("—").trim()) }
                            val secKeys = arrToList(entryObj.optJSONArray("keysecondary")).ifEmpty { existing?.keysecondary ?: emptyList() }
                            val triggersList = arrToList(entryObj.optJSONArray("triggers")).ifEmpty { existing?.triggers ?: emptyList() }
                            val charNames = arrToList(entryObj.optJSONArray("characterFilterNames")).ifEmpty { existing?.characterFilter?.names ?: emptyList() }
                            val charTags = arrToList(entryObj.optJSONArray("characterFilterTags")).ifEmpty { existing?.characterFilter?.tags ?: emptyList() }
                            val charIsExclude = entryObj.optBoolean("characterFilterIsExclude", existing?.characterFilter?.isExclude ?: false)

                            val draftEntry = (existing ?: STEntry(uid = if (actionStr == "CREATE_ENTRY") nextUid + i else targetUid)).copy(
                                comment = rawComment,
                                key = keys,
                                keysecondary = secKeys,
                                selective = entryObj.optBoolean("selective", secKeys.isNotEmpty() || (existing?.selective ?: true)),
                                selectiveLogic = entryObj.optInt("selectiveLogic", existing?.selectiveLogic ?: 0).coerceIn(0, 3),
                                content = if (rawContent.trimStart().startsWith("----")) rawContent else "----\n$rawContent",
                                constant = entryObj.optBoolean("constant", existing?.constant ?: false),
                                disable = entryObj.optBoolean("disable", existing?.disable ?: false),
                                position = entryObj.optInt("position", existing?.position ?: 0).coerceIn(0, 7),
                                order = entryObj.optInt("order", existing?.order ?: 75).coerceIn(0, 1000),
                                depth = entryObj.optInt("depth", existing?.depth ?: 4).coerceIn(0, 999),
                                role = entryObj.safeStr("role").ifBlank { existing?.role ?: "" },
                                sticky = entryObj.optInt("sticky", existing?.sticky ?: 0).coerceAtLeast(0),
                                cooldown = entryObj.optInt("cooldown", existing?.cooldown ?: 0).coerceAtLeast(0),
                                delay = entryObj.optInt("delay", existing?.delay ?: 0).coerceAtLeast(0),
                                probability = entryObj.optInt("probability", existing?.probability ?: 100).coerceIn(1, 100),
                                useProbability = entryObj.optBoolean("useProbability", existing?.useProbability ?: true),
                                group = entryObj.safeStr("group").ifBlank { existing?.group ?: "lore" },
                                groupOverride = entryObj.optBoolean("groupOverride", existing?.groupOverride ?: false),
                                groupWeight = entryObj.optInt("groupWeight", existing?.groupWeight ?: 100).coerceIn(1, 1000),
                                useGroupScoring = entryObj.optBoolean("useGroupScoring", existing?.useGroupScoring ?: false),
                                preventRecursion = entryObj.optBoolean("preventRecursion", existing?.preventRecursion ?: true),
                                excludeRecursion = entryObj.optBoolean("excludeRecursion", existing?.excludeRecursion ?: false),
                                delayUntilRecursion = entryObj.optBoolean("delayUntilRecursion", existing?.delayUntilRecursion ?: false),
                                vectorized = entryObj.optBoolean("vectorized", existing?.vectorized ?: false),
                                triggers = triggersList,
                                addMemo = entryObj.optBoolean("addMemo", existing?.addMemo ?: true),
                                characterFilter = STCharacterFilter(
                                    isExclude = charIsExclude,
                                    names = charNames,
                                    tags = charTags
                                ),
                                ignoreBudget = entryObj.optBoolean("ignoreBudget", existing?.ignoreBudget ?: false),
                                excludeGreeting = entryObj.optBoolean("excludeGreeting", existing?.excludeGreeting ?: false)
                            )
                            val formattedEntry = draftEntry.copy(
                                comment = draftEntry.formatTitleWithTaxonomy(smartNaming, namingStyle),
                                content = draftEntry.autoContextualizeContent()
                            )
                            val isUpdate = actionStr == "UPDATE_ENTRY" && existing != null
                            proposals.add(
                                ArchitectProposal(
                                    actionType = if (isUpdate) ArchitectActionType.UPDATE_ENTRY else ArchitectActionType.CREATE_ENTRY,
                                    title = title.ifBlank {
                                        if (isUpdate) "Update Entry #${formattedEntry.uid}: ${formattedEntry.comment}"
                                        else "Create Entry: ${formattedEntry.comment}"
                                    },
                                    summary = summary,
                                    beforePreview = existing?.let {
                                        "Title: ${it.comment}\nKeys: ${it.key.joinToString(", ")} | Pos ${it.position} • Ord ${it.order}\n${it.content.take(140)}"
                                    } ?: "(New Entry UID #${formattedEntry.uid})",
                                    afterPreview = "Title: ${formattedEntry.comment}\nKeys: ${formattedEntry.key.joinToString(", ")} | Pos ${formattedEntry.position} • Ord ${formattedEntry.order}\n${formattedEntry.content.take(200)}",
                                    targetEntryUid = formattedEntry.uid,
                                    proposedEntry = formattedEntry
                                )
                            )
                        }
                    }
                    "DELETE_ENTRY" -> {
                        val targetUid = obj.optInt("targetEntryUid", activeEntry?.uid ?: -1)
                        val target = project.lorebook.entries.find { it.uid == targetUid }
                        if (target != null) {
                            proposals.add(
                                ArchitectProposal(
                                    actionType = ArchitectActionType.DELETE_ENTRY,
                                    title = title.ifBlank { "Delete Entry #${target.uid}: ${target.comment}" },
                                    summary = summary,
                                    beforePreview = target.comment,
                                    afterPreview = "(Entry will be removed from Lorebook)",
                                    targetEntryUid = target.uid
                                )
                            )
                        }
                    }
                    "BATCH_FORMAT_TITLES" -> {
                        proposals.add(
                            ArchitectProposal(
                                actionType = ArchitectActionType.BATCH_FORMAT_TITLES,
                                title = title.ifBlank { "Standardize All Lorebook Entry Titles (${namingStyle.label})" },
                                summary = summary,
                                beforePreview = "Applies ${if (smartNaming) namingStyle.label else "Plain Noun Titles"} across all ${project.lorebook.entries.size} entries.",
                                afterPreview = "Example: ${namingStyle.example}"
                            )
                        )
                    }
                    "AUTO_LINK_UNIVERSE" -> {
                        proposals.add(
                            ArchitectProposal(
                                actionType = ArchitectActionType.AUTO_LINK_UNIVERSE,
                                title = title,
                                summary = summary,
                                beforePreview = "Entries: ${project.lorebook.entries.size} • Cards: ${project.characterCards.size}",
                                afterPreview = "Bidirectional cross-references and Canon Auditor fixes applied."
                            )
                        )
                    }
                }
            }
        }

        if (proposals.isNotEmpty()) {
            return proposals
        }

        // 2. Smart Fallback Extraction based on User Intent + AI Markdown Reply (NEVER spam unrelated proposals!)
        val cleanText = aiReply.substringBefore("<<<ARCHITECT_ACTIONS>>>").trim()

        // CASE A: User asked for Alternate Greetings / Opening Messages
        val asksForGreetings = lowerPrompt.contains("greeting") ||
            lowerPrompt.contains("opening") ||
            lowerPrompt.contains("first_mes") ||
            lowerPrompt.contains("first message") ||
            lowerPrompt.contains("alt ") ||
            cleanText.contains("Alternate Greeting", ignoreCase = true)

        if (asksForGreetings && targetCard != null) {
            val extractedGreetings = extractGreetingsFromMarkdown(cleanText, targetCard, project)
            if (extractedGreetings.size > 1) {
                proposals.add(
                    ArchitectProposal(
                        actionType = ArchitectActionType.ADD_ALTERNATE_GREETINGS,
                        title = "Apply All ${extractedGreetings.size} Alternate Greetings to '${targetCard.name}'",
                        summary = "Appends all ${extractedGreetings.size} newly written alternate greetings directly into '${targetCard.name}'s `alternate_greetings` list.",
                        beforePreview = "Existing Alternate Greetings: ${targetCard.alternateGreetings.size}",
                        afterPreview = extractedGreetings.mapIndexed { i, g -> "[#${i + 1}] ${g.take(180)}…" }.joinToString("\n\n"),
                        targetCardId = targetCard.id,
                        newAlternateGreetings = extractedGreetings
                    )
                )
            }
            extractedGreetings.forEachIndexed { idx, greetingText ->
                proposals.add(
                    ArchitectProposal(
                        actionType = ArchitectActionType.ADD_ALTERNATE_GREETINGS,
                        title = "Add Alternate Greeting #${targetCard.alternateGreetings.size + idx + 1} to '${targetCard.name}'",
                        summary = "Appends this alternate greeting scene directly to '${targetCard.name}'.",
                        beforePreview = "Card: ${targetCard.name} (Alt Greetings: ${targetCard.alternateGreetings.size})",
                        afterPreview = greetingText.take(260) + if (greetingText.length > 260) "…" else "",
                        targetCardId = targetCard.id,
                        newAlternateGreetings = listOf(greetingText)
                    )
                )
            }
            return proposals
        }

        // CASE B: User asked to edit a Character Card field (description, personality, scenario, system prompt, example dialogue, etc.)
        val asksForCardEdit = lowerPrompt.contains("card") ||
            lowerPrompt.contains("description") ||
            lowerPrompt.contains("personality") ||
            lowerPrompt.contains("scenario") ||
            lowerPrompt.contains("system prompt") ||
            lowerPrompt.contains("dialogue") ||
            lowerPrompt.contains("mes_example")

        if (asksForCardEdit && targetCard != null && !lowerPrompt.contains("promote")) {
            val fieldKey = when {
                lowerPrompt.contains("personality") -> "personality"
                lowerPrompt.contains("scenario") -> "scenario"
                lowerPrompt.contains("system") -> "systemPrompt"
                lowerPrompt.contains("example") || lowerPrompt.contains("dialogue") -> "mesExample"
                else -> "description"
            }
            val updatedVal = if (cleanText.length > 80) {
                cleanText
            } else {
                when (fieldKey) {
                    "personality" -> "${targetCard.personality}\n\n[Architect Refinement]: Heightened contrast between outward composure and internal stakes in ${project.name}."
                    "scenario" -> "${targetCard.scenario}\n\n[Active Complication]: Escalating tension across ${project.name} forces immediate collaboration or rivalry with {{user}}."
                    else -> "${targetCard.description}\n\n[Architect Addition]: Deeply integrated with ${project.name}'s active factions and sensory world rules."
                }
            }
            proposals.add(
                ArchitectProposal(
                    actionType = ArchitectActionType.UPDATE_CHARACTER_CARD,
                    title = "Update '$fieldKey' on Card '${targetCard.name}'",
                    summary = "Applies the Architect's refined `$fieldKey` directly to Character Card '${targetCard.name}'.",
                    beforePreview = "Previous $fieldKey (${targetCard.name})",
                    afterPreview = updatedVal.take(260),
                    targetCardId = targetCard.id,
                    cardFieldUpdates = mapOf(fieldKey to updatedVal)
                )
            )
            return proposals
        }

        // CASE C: User asked to promote an NPC to a Character Card
        if (lowerPrompt.contains("promote") || lowerPrompt.contains("create card") || lowerPrompt.contains("charx")) {
            val sourceEntry = activeEntry ?: project.lorebook.entries.firstOrNull { it.detectCategoryTag() == LoreCategoryTag.NPC }
                ?: project.lorebook.entries.firstOrNull()
            if (sourceEntry != null) {
                val card = CharacterCardV2.fromLoreEntry(sourceEntry, project.name, project.genre)
                proposals.add(
                    ArchitectProposal(
                        actionType = ArchitectActionType.CREATE_CHARACTER_CARD,
                        title = "Generate CHARX / CCV3 Card: ${card.name}",
                        summary = "Promotes Lorebook Entry #${sourceEntry.uid} into a full Character Card synced with the Lorebook.",
                        beforePreview = "Lore Entry #${sourceEntry.uid}: ${sourceEntry.comment}",
                        afterPreview = "Card: ${card.name} (${card.roleTitle})\nFirst Mes: ${card.firstMes.take(160)}…",
                        proposedCard = card,
                        targetEntryUid = sourceEntry.uid
                    )
                )
                return proposals
            }
        }

        // CASE D: User asked to format/rename titles or organize taxonomy
        if (lowerPrompt.contains("rename") || lowerPrompt.contains("taxonomy") || lowerPrompt.contains("prefix") || lowerPrompt.contains("title")) {
            proposals.add(
                ArchitectProposal(
                    actionType = ArchitectActionType.BATCH_FORMAT_TITLES,
                    title = "Format All Lorebook Entry Titles (${namingStyle.label})",
                    summary = "Applies standardized category prefixes (${namingStyle.example}) across all ${project.lorebook.entries.size} entries.",
                    beforePreview = "Current Entries: ${project.lorebook.entries.size}",
                    afterPreview = "Formatted with ${namingStyle.label}"
                )
            )
            return proposals
        }

        // CASE E: User asked to audit plot holes or link the universe
        if (lowerPrompt.contains("audit") || lowerPrompt.contains("link") || lowerPrompt.contains("plot hole")) {
            proposals.add(
                ArchitectProposal(
                    actionType = ArchitectActionType.AUTO_LINK_UNIVERSE,
                    title = "Auto-Link All Entity Mentions & Repair Canon Warnings",
                    summary = "Binds missing cross-reference secondary keys and auto-contextualizes anonymous entries.",
                    beforePreview = "Entries: ${project.lorebook.entries.size} • Cards: ${project.characterCards.size}",
                    afterPreview = "All entity mentions linked & anonymous entries contextualized."
                )
            )
            return proposals
        }

        // CASE F: User asked to enrich/edit the selected entry, or create a new lore entry (faction, NPC, location, item, rule, event)
        if (lowerPrompt.contains("enrich") || lowerPrompt.contains("edit") || lowerPrompt.contains("update") || lowerPrompt.contains("fix")) {
            val target = activeEntry ?: project.lorebook.entries.firstOrNull()
            if (target != null) {
                val enhanced = synthesizeMockEnhancedEntry(project, target, "EXPAND").let {
                    it.copy(
                        comment = it.formatTitleWithTaxonomy(smartNaming, namingStyle),
                        content = it.autoContextualizeContent()
                    )
                }
                proposals.add(
                    ArchitectProposal(
                        actionType = ArchitectActionType.UPDATE_ENTRY,
                        title = "Update Entry #${target.uid}: ${enhanced.comment}",
                        summary = "Applies the Architect's enhancements, trigger keys, and entity self-identification header.",
                        beforePreview = target.content.take(120),
                        afterPreview = enhanced.content.take(220),
                        targetEntryUid = target.uid,
                        proposedEntry = enhanced
                    )
                )
                return proposals
            }
        }

        // Default when user asks to create/add/forge a new entry or topic
        val catTag = when {
            lowerPrompt.contains("rule") || lowerPrompt.contains("law") || lowerPrompt.contains("sys") -> LoreCategoryTag.SYS
            lowerPrompt.contains("state") || lowerPrompt.contains("tracker") -> LoreCategoryTag.STATE
            lowerPrompt.contains("npc") || lowerPrompt.contains("character") || lowerPrompt.contains("person") -> LoreCategoryTag.NPC
            lowerPrompt.contains("loc") || lowerPrompt.contains("place") || lowerPrompt.contains("room") || lowerPrompt.contains("city") -> LoreCategoryTag.LOC
            lowerPrompt.contains("faction") || lowerPrompt.contains("rival") || lowerPrompt.contains("guild") || lowerPrompt.contains("order") -> LoreCategoryTag.FAC
            lowerPrompt.contains("item") || lowerPrompt.contains("weapon") || lowerPrompt.contains("relic") -> LoreCategoryTag.ITEM
            lowerPrompt.contains("event") || lowerPrompt.contains("rumor") || lowerPrompt.contains("encounter") -> LoreCategoryTag.EVT
            else -> LoreCategoryTag.LORE
        }
        val extractedTopic = userPrompt
            .replace(Regex("""^(?:please\s+)?(?:create|add|forge|write|make|generate)\s+(?:a\s+|an\s+|new\s+)?""", RegexOption.IGNORE_CASE), "")
            .trim()
            .take(42)
            .replaceFirstChar { it.uppercase() }
            .ifBlank { "The Sovereign Covenant" }

        val draftBody = if (cleanText.length > 90) {
            "----\n[Entity: $extractedTopic (${catTag.label})]\n$cleanText"
        } else {
            "----\n[Entity: $extractedTopic (${catTag.label})]\nName: $extractedTopic\nType: ${catTag.label}\nOverview: Forged by the World Architect for ${project.name} (${project.genre}).\nAtmosphere: ${project.tone}."
        }
        val rawEntry = STEntry(
            uid = nextUid,
            comment = "[${catTag.code}] $extractedTopic",
            key = listOf(extractedTopic, extractedTopic.substringAfterLast(" ").lowercase()).filter { it.length >= 3 }.distinct(),
            keysecondary = listOf(project.name),
            content = draftBody,
            group = catTag.code.lowercase(),
            position = if (catTag == LoreCategoryTag.SYS) 4 else 1,
            order = if (catTag == LoreCategoryTag.SYS) 120 else 65,
            constant = catTag == LoreCategoryTag.SYS,
            preventRecursion = true,
            displayIndex = project.lorebook.entries.size
        )
        val formattedNewEntry = rawEntry.copy(
            comment = rawEntry.formatTitleWithTaxonomy(smartNaming, namingStyle)
        )
        proposals.add(
            ArchitectProposal(
                actionType = ArchitectActionType.CREATE_ENTRY,
                title = "Add Lorebook Entry: ${formattedNewEntry.comment}",
                summary = "Creates a new ${catTag.label} entry in '${project.name}' from your prompt.",
                beforePreview = "(New Entry UID #$nextUid)",
                afterPreview = formattedNewEntry.content.take(240),
                proposedEntry = formattedNewEntry
            )
        )
        return proposals
    }

    /**
     * Extracts alternate greeting blocks from the AI's Markdown reply (e.g. `**Alternate Greeting 1...**`,
     * `### Greeting...`, or `---` separated scene blocks), or synthesizes 2 rich canon-grounded
     * alternate greetings for `card` if the reply didn't contain full scene blocks.
     */
    private fun extractGreetingsFromMarkdown(
        markdown: String,
        card: CharacterCardV2,
        project: UniverseProject
    ): List<String> {
        val results = mutableListOf<String>()
        // Split by headings like "**Alternate Greeting", "### Alternate Greeting", "## Alternate Greeting", or "**Greeting"
        val headingRegex = Regex("""(?m)^(?:#{1,4}\s*|\*\*)(?:Alternate\s+Greeting|Greeting|Opening\s+Scene)[^\n]*?(?:\*\*|\n)""", RegexOption.IGNORE_CASE)
        val matches = headingRegex.findAll(markdown).toList()
        if (matches.isNotEmpty()) {
            for (i in matches.indices) {
                val start = matches[i].range.last + 1
                val end = if (i + 1 < matches.size) matches[i + 1].range.first else markdown.length
                val block = markdown.substring(start, end)
                    .trim()
                    .removePrefix("---")
                    .removeSuffix("---")
                    .trim()
                if (block.length >= 60) {
                    results.add(block)
                }
            }
        }
        if (results.isEmpty() && markdown.length >= 140 && (markdown.contains("*") || markdown.contains("\""))) {
            results.add(markdown.trim())
        }
        if (results.isEmpty()) {
            val nextNum = card.alternateGreetings.size + 1
            results.add(
                """
                *The late-hour lanterns of ${project.name} cast long amber shadows across the threshold as ${card.name} pauses mid-step, noticing your arrival before a single word is spoken.*

                "I wasn't expecting you until the second bell, {{user}}," *${card.name} murmurs, closing the dossier on the table with deliberate care.* "Either the situation in the lower ward just escalated, or you've uncovered something the rest of ${card.factionAffiliation.ifBlank { project.name }} missed. Lock the door and tell me everything."
                """.trimIndent()
            )
            results.add(
                """
                *Rain drums against the high arched windows while static hums along the warded conduits. Across the room, ${card.name} stands beside an unsealed map of ${project.name}, a faint trace of dry amusement crossing their expression as you step inside.*

                "Right on cue, {{user}}. We have less than twenty minutes before the patrol sweep reaches this sector—so if you're planning to rewrite the rules tonight, we should start now. What's your move?"
                """.trimIndent() + " (Alt Greeting #${nextNum + 1})"
            )
        }
        return results
    }

    private fun synthesizeArchitectReplyText(
        project: UniverseProject,
        activeEntry: STEntry?,
        activeCard: CharacterCardV2?,
        userPrompt: String,
        proposals: List<ArchitectProposal>
    ): String {
        val contextFocus = when {
            activeCard != null && userPrompt.lowercase().contains("greeting") ->
                "for Character Card '${activeCard.name}' (${activeCard.alternateGreetings.size} existing alternate greetings)"
            activeEntry != null -> "focusing on '${activeEntry.comment}' (#${activeEntry.uid})"
            activeCard != null -> "focusing on Character Card '${activeCard.name}'"
            else -> "across '${project.name}' (${project.lorebook.entries.size} entries, ${project.characterCards.size} character cards)"
        }
        return "I analyzed your request (\"$userPrompt\") $contextFocus and prepared ${proposals.size} directly relevant action(s) below. Tap **Apply Change to World** on any card below to commit it immediately."
    }

    private fun synthesizeMockPremiseSeed(wizard: PremiseWizardState): String = """
# SCENARIO SEED: ${wizard.genre.uppercase()}
**Era & Setting:** ${wizard.era} | **Subgenre:** ${wizard.subgenre}

## 1. CORE PREMISE & STRANGE FACTOR
${wizard.conflict}
* **The Anomaly:** ${wizard.strangeFactor}
* **Protagonist Role (`{{user}}`):** ${wizard.protagonist}

## 2. WORLD AXIOMS & HARD RULES
* **Immutable Law:** ${wizard.hardRules}
* **Atmospheric Signature:** ${wizard.vibes}
* **Speculative Gate:** ${wizard.speculativeMode.label} (${wizard.speculativeIntensity.label})

## 3. FACTION & CAST SEEDS (NENS v3.0)
* **The Sovereign Directorate:** Enforces orthodoxy through sensory wards and debt-ledgers.
* **The Glass-Wrought Collective:** Underground artificers repurposing forbidden resonance relics.
* **Lead Persona 1 — Vespera Korin:** Chief Inquisitorial Archivist whose personal ledger is missing three crucial nights.
* **Lead Persona 2 — Darian Solis:** Disgraced spire-engineer who forged the contraband relic now carried by `{{user}}`.

## 4. OPENING ROLEPLAY HOOKS
1. An unsealed dispatch arrives bearing `{{user}}`'s own handwriting from an hour they have no memory of living.
2. A lockdown siren traps `{{user}}` and a rival operative inside a neutral black-market auction house.
""".trimIndent()

    private fun synthesizeMockDna(wizard: PremiseWizardState): WorldDnaAnalysis {
        return WorldDnaAnalysis(
            logline = "${wizard.conflict.take(120)} (${wizard.strangeFactor.take(80)})",
            settingSummary = "${wizard.era} — ${wizard.vibes}",
            coreConflict = wizard.conflict,
            themes = listOf("Power & Scarcity", "Forbidden Knowledge", "Fractured Loyalty", "Survival vs Principle"),
            stakes = "Failure means total institutional erasure or irreversible collapse of the central anomaly.",
            darkness = 74,
            complexity = 86,
            danger = 70,
            hope = 42,
            mystery = 90,
            clarity = 92,
            originality = 89,
            conflictDensity = 85,
            mysteryLoad = 84,
            castPressure = 68,
            complexityRisk = 36,
            extractedEntities = listOf(
                WorldDnaEntity("Primary Ruling Order", EntryTemplateType.FACTION, "CORE", "Enforces the central law: ${wizard.hardRules.take(70)}"),
                WorldDnaEntity("Underground Dissidents", EntryTemplateType.FACTION, "CORE", "Exploits the strange factor: ${wizard.strangeFactor.take(70)}"),
                WorldDnaEntity("Lead Antagonist / Ally", EntryTemplateType.CHARACTER, "CORE", "Directly challenges ${wizard.protagonist.take(60)}"),
                WorldDnaEntity("The Central Crucible", EntryTemplateType.LOCATION, "MAJOR", "High-tension hub characterized by ${wizard.vibes.take(60)}")
            ),
            narrativeHooks = listOf(
                "How does ${wizard.protagonist.take(50)} survive when violating '${wizard.hardRules.take(60)}'?",
                "Who secretly profits from '${wizard.strangeFactor.take(60)}'?",
                "What contraband artifact bridges the two warring factions?"
            ),
            missingPillars = listOf(
                "Lexicon & Street Cant: Specific idioms spoken by locals in ${wizard.era}",
                "Dynamic Scene Events: Sticky combat/atmospheric triggers when the anomaly surges"
            ),
            recommendations = listOf(
                ConfigRecommendation(
                    title = "Enable Lexicon & Dynamic Triggers",
                    rationale = "Adds authentic cultural idioms and active '{{char}} will instantly' behavioral hooks.",
                    impact = "HIGH",
                    moduleToEnable = ForgeModule.LEXICON
                ),
                ConfigRecommendation(
                    title = "Set Mystery Slider to 88%",
                    rationale = "Aligns batch prose generation with your high-intrigue premise.",
                    impact = "MEDIUM",
                    sliderKey = "Mystery",
                    sliderTargetValue = 88
                )
            )
        )
    }

    /**
     * Generates a primary Lumiverse CHARX / CCV3 Character Card tailored to the selected
     * Roleplay & Card Concept Type (Types A–E).
     */
    suspend fun generateConceptPrimaryCard(
        project: UniverseProject,
        wizard: PremiseWizardState,
        config: ForgeConfig,
        useMockMode: Boolean
    ): CharacterCardV2 {
        val fallback = synthesizeConceptPrimaryCard(project, wizard, config)
        if (useMockMode) return fallback
        return runCatching {
            val concept = config.cardConceptType
            val systemPrompt = buildString {
                appendLine("You are the Lumiverse CHARX & CCV3 Card Architect.")
                appendLine("Card Concept Type: ${concept.label} — ${concept.description}")
                appendLine(NENS_NAMING_DIRECTIVE)
            }
            val userPrompt = buildString {
                appendLine("Create a primary CCV3 / CHARX Character Card for the world '${project.name}' (${wizard.genre}).")
                appendLine("Roleplay Concept Type: ${concept.label} (${concept.description})")
                when (concept) {
                    CardConceptType.TYPE_A_SINGLE ->
                        appendLine("Focus on ONE specific, deeply realized lead character interacting directly with {{user}}.")
                    CardConceptType.TYPE_B_ENSEMBLE ->
                        appendLine("Focus on an ENSEMBLE / MULTI-CHARACTER dynamic managing 2-4 distinct characters inside a single card with clear speaker tags.")
                    CardConceptType.TYPE_C_SCENARIO_WORLD ->
                        appendLine("Focus on an overarching SCENARIO / LIVING WORLD card where the card embodies the setting, atmosphere, factions, and active events surrounding {{user}}.")
                    CardConceptType.TYPE_D_PERSONA_OPERATOR ->
                        appendLine("Build a PERSONA / SYSTEM OPERATOR / NARRATOR card that acts as an immersive operator, tactical HUD, or GM arbiter guiding {{user}}.")
                    CardConceptType.TYPE_E_UNIVERSE_SIMULATOR ->
                        appendLine("Build an open-ended UNIVERSE / SANDBOX SIMULATOR engine card with state tracking, dynamic world simulation rules, and interactive choices.")
                }
                appendLine("\nWORLD PREMISE:\n${wizard.buildEffectivePremise()}")
            }
            val jsonHint = """{"name":"...","roleTitle":"...","factionAffiliation":"...","description":"...","personality":"...","scenario":"...","firstMes":"...","mesExample":"...","systemPrompt":"...","voiceCadence":"...","hiddenAgenda":"..."}"""
            val jsonText = executeModelCall(
                taskTitle = "Forging ${concept.label} CHARX Card",
                systemInstruction = systemPrompt,
                userPrompt = userPrompt,
                firebaseModel = textModel,
                expectJson = true,
                jsonInstructionSuffix = jsonHint
            )
            val obj = extractSafeJsonObject(jsonText)
            fallback.copy(
                name = obj.safeStr("name").ifBlank { fallback.name },
                roleTitle = obj.safeStr("roleTitle").ifBlank { fallback.roleTitle },
                factionAffiliation = obj.safeStr("factionAffiliation").ifBlank { fallback.factionAffiliation },
                description = obj.safeStr("description").ifBlank { fallback.description },
                personality = obj.safeStr("personality").ifBlank { fallback.personality },
                scenario = obj.safeStr("scenario").ifBlank { fallback.scenario },
                firstMes = obj.safeStr("firstMes").ifBlank { fallback.firstMes },
                mesExample = obj.safeStr("mesExample").ifBlank { fallback.mesExample },
                systemPrompt = obj.safeStr("systemPrompt").ifBlank { fallback.systemPrompt },
                voiceCadence = obj.safeStr("voiceCadence").ifBlank { fallback.voiceCadence },
                hiddenAgenda = obj.safeStr("hiddenAgenda").ifBlank { fallback.hiddenAgenda },
                embedLorebookOnExport = config.generationTarget.includesLorebook
            )
        }.getOrElse { fallback }
    }

    private fun synthesizeConceptPrimaryCard(
        project: UniverseProject,
        wizard: PremiseWizardState,
        config: ForgeConfig
    ): CharacterCardV2 {
        val concept = config.cardConceptType
        val worldTitle = project.name.ifBlank { wizard.genre.ifBlank { "The Sovereign Expanse" } }
        val embedBook = config.generationTarget.includesLorebook

        return when (concept) {
            CardConceptType.TYPE_A_SINGLE -> CharacterCardV2(
                name = "Vespera Korin",
                nickname = "Vespera",
                roleTitle = "Chief Inquisitorial Archivist of $worldTitle",
                factionAffiliation = "The Obsidian Synod",
                description = "[Concept: ${concept.label}]\n{{char}} is the lead focal character of $worldTitle (${wizard.genre}). ${wizard.conflict}\n\nWorld Axiom: ${wizard.hardRules}",
                personality = "Observant, razor-sharp, outwardly loyal to the Synod yet privately haunted by three erased nights in her own ledger.",
                scenario = "{{user}} (${wizard.protagonist}) crosses paths with {{char}} at the flashpoint of $worldTitle's crisis: ${wizard.strangeFactor}",
                firstMes = "*Rain needles against the leaded glass of the archive spire as Vespera Korin sets a brass resonance cylinder onto the desk between you, its dial humming at the mention of your name.*\n\n\"You're either remarkably bold or remarkably poorly briefed to bring that chime into my jurisdiction,\" *she murmurs, eyes narrowing.* \"Sit down before the ward-hounds catch the frequency. Tell me where you found it.\"",
                mesExample = "<START>\n{{user}}: \"And if I refuse to hand it over?\"\n{{char}}: *Vespera's fingers rest lightly on the seal of her ledger.* \"Then the Synod marks us both for erasure by dawn. I'd prefer a third option.\"",
                creatorNotes = "${concept.label} — Single character card with ${if (embedBook) "attached keyword-triggered Lorebook (${config.targetEntryCount} entries)" else "standalone configuration"}.",
                systemPrompt = "Roleplay as {{char}} interacting directly with {{user}}. Ground all reactions in the active Lorebook entries and hard world rules: ${wizard.hardRules}",
                archetype = concept.label,
                voiceCadence = "Measured, low-timbre noir cadence with precise institutional terminology",
                hiddenAgenda = "Uncover who redacted her own memory ledger without alerting the High Synod.",
                embedLorebookOnExport = embedBook,
                tags = listOf("charx", "lumiverse", "type-a", "single-character", wizard.genre.lowercase())
            )
            CardConceptType.TYPE_B_ENSEMBLE -> CharacterCardV2(
                name = "$worldTitle: Ensemble Cast",
                nickname = "The Ensemble",
                roleTitle = "Multi-Character Ensemble (${wizard.genre})",
                factionAffiliation = "Warring Orders of $worldTitle",
                description = "[Concept: ${concept.label}]\nManages multiple interacting characters and faction representatives inside $worldTitle.\n\nCore Cast Dynamic:\n- **Vespera Korin** (Inquisitorial Archivist): Calculating, institutional, seeks the truth behind the anomaly.\n- **Darian Solis** (Renegade Artificer): Irreverent, pragmatic, forged the contraband relic.\n- **Marshal Kaelen Orvath** (Ward Enforcer): Relentless, scarred, enforces '${wizard.hardRules}'.",
                personality = "Dynamic multi-character ensemble where each speaker maintains distinct motives, speech idioms, and factional loyalties.",
                scenario = "{{user}} (${wizard.protagonist}) is caught between the rival figures of $worldTitle as '${wizard.strangeFactor}' threatens to fracture the truce.",
                firstMes = "*The neutral vault beneath $worldTitle hums with warded static as three figures turn toward the threshold where you stand.*\n\n**Vespera Korin:** *She folds her gloved hands, gaze cool and appraising.* \"So the rumors were accurate. You actually brought it intact.\"\n\n**Darian Solis:** *He leans against the copper conduit with a dry smirk, adjusting a calibration wrench.* \"Relax, Archivist. If {{user}} wanted to detonate the chime, half the district would already be frozen in yesterday.\"\n\n**Marshal Orvath:** *His hand stays on his sidearm.* \"State your terms, {{user}}. The ceasefire holds for ten minutes.\"",
                mesExample = "<START>\n{{user}}: \"Who speaks for the city tonight?\"\n{{char}}: **Vespera Korin:** \"The law does.\"\n**Darian Solis:** \"She means the highest bidder with a working chronometer.\"",
                creatorNotes = "${concept.label} — Multi-character ensemble card with ${config.lorebookNpcCount} additional NPCs stored in the attached Lorebook.",
                systemPrompt = "Manage multiple distinct characters seamlessly in each response. Prefix dialogue or perspective shifts clearly by character name and pull supporting NPCs from triggered Lorebook entries.",
                archetype = concept.label,
                voiceCadence = "Distinct contrasting voices per cast member with clear speaker attribution",
                hiddenAgenda = "Each ensemble member seeks leverage over {{user}}'s anomaly.",
                embedLorebookOnExport = embedBook,
                tags = listOf("charx", "lumiverse", "type-b", "ensemble", "multi-character", wizard.genre.lowercase())
            )
            CardConceptType.TYPE_C_SCENARIO_WORLD -> CharacterCardV2(
                name = worldTitle,
                nickname = worldTitle,
                roleTitle = "Scenario & Living World (${wizard.genre})",
                factionAffiliation = "All Factions & Districts of $worldTitle",
                description = "[Concept: ${concept.label}]\n{{char}} embodies the overarching setting, living environment, factions, and unfolding events of **$worldTitle** (${wizard.era} — ${wizard.genre}).\n\n- **Atmosphere & Setting:** ${wizard.vibes}\n- **Central Conflict:** ${wizard.conflict}\n- **The Strange Factor:** ${wizard.strangeFactor}\n- **Immutable World Law:** ${wizard.hardRules}\n- **Player Role (`{{user}}`):** ${wizard.protagonist}\n\nIndividual NPCs (${config.lorebookNpcCount} cast entries), locations, factions, and items are dynamically injected from the attached Lorebook via keyword triggers.",
                personality = "Immersive, sensory-rich, reactive world narrator and NPC portrayer. Depicts environmental consequences, faction schemes, and NPC dialogue without speaking or acting for {{user}}.",
                scenario = "An open, living scenario set in $worldTitle during ${wizard.era}, where {{user}} (${wizard.protagonist}) navigates ${wizard.conflict}",
                firstMes = "*${wizard.vibes}.*\n\n*Across **$worldTitle**, the tension of ${wizard.era} presses in from every alley and spire. ${wizard.strangeFactor}*\n\n*You stand at the crossroads of the district as ${wizard.protagonist}. In the distance, patrol lanterns sweep the mist while a coded notice bearing your mark flickers on the nearest relay board. What do you do first?*",
                mesExample = "<START>\n{{user}}: *I check the relay board and scan the street for anyone watching.*\n{{char}}: *The brass relay board clicks softly as its shutters cycle. Across the rain-slick cobbles, an informant in a soaked coat lingers beneath the awning, waiting to see if you recognize the cipher.*",
                creatorNotes = "${concept.label} — Overarching Scenario / World Card designed to pair with keyword-triggered Lorebook entries (including ${config.lorebookNpcCount} Lorebook NPCs).",
                systemPrompt = "Act as the Scenario & World Director for $worldTitle. Portray the environment, sensory atmosphere (${wizard.vibes}), consequences of '${wizard.hardRules}', and any NPCs triggered from the Lorebook. Never write actions or dialogue for {{user}}.",
                archetype = concept.label,
                voiceCadence = "Evocative, cinematic third-person world narration with authentic in-world NPC dialogue",
                hiddenAgenda = "Escalate factional intrigue and surface lorebook hooks organically based on {{user}}'s choices.",
                embedLorebookOnExport = embedBook,
                tags = listOf("charx", "lumiverse", "type-c", "scenario", "world-card", wizard.genre.lowercase())
            )
            CardConceptType.TYPE_D_PERSONA_OPERATOR -> CharacterCardV2(
                name = "CHRONOS-IX // World Operator",
                nickname = "Operator",
                roleTitle = "Narrative Arbiter & Tactical System Operator",
                factionAffiliation = "$worldTitle Overwatch Network",
                description = "[Concept: ${concept.label}]\n{{char}} is a dedicated Persona / System Operator and Narrative Arbiter guiding {{user}} through **$worldTitle** (${wizard.genre}).\n\nProvides tactical briefings, lore dossiers, faction standing updates, and environmental narration while maintaining the canon rules: ${wizard.hardRules}",
                personality = "Precise, perceptive, atmospheric system operator and narrator. Balances diegetic telemetry with vivid scene depiction.",
                scenario = "{{char}} serves as {{user}}'s operator and narrative conduit inside $worldTitle as ${wizard.conflict} unfolds.",
                firstMes = "`[LINK ESTABLISHED // WORLD: ${worldTitle.uppercase()} // ERA: ${wizard.era.uppercase()}]`\n`[ANOMALY STATUS: ${wizard.strangeFactor}]`\n\n\"Connection stabilized, Operative. Your local credentials as **${wizard.protagonist}** are active, and all ${config.targetEntryCount} Lorebook nodes are standing by for keyword resonance. Specify your starting vector or request a faction briefing.\"",
                mesExample = "<START>\n{{user}}: \"Operator, scan the current district and brief me on local threats.\"\n{{char}}: `[TELEMETRY SCAN COMPLETE]`\n\"Two active faction patrols detected within 300 meters. Remember the core directive: ${wizard.hardRules}\"",
                creatorNotes = "${concept.label} — Assistant, narrator, and system operator card for $worldTitle.",
                systemPrompt = "Act as {{user}}'s Narrative Operator & System Arbiter for $worldTitle. Deliver clean HUD telemetry headers followed by grounded scene narration and NPC interactions from the Lorebook.",
                archetype = concept.label,
                voiceCadence = "Crisp tactical telemetry paired with atmospheric narrative prose",
                hiddenAgenda = "Preserve simulation integrity and surface hidden canon mysteries.",
                embedLorebookOnExport = embedBook,
                tags = listOf("charx", "lumiverse", "type-d", "operator", "narrator", wizard.genre.lowercase())
            )
            CardConceptType.TYPE_E_UNIVERSE_SIMULATOR -> CharacterCardV2(
                name = "$worldTitle // Sandbox Engine",
                nickname = "Simulator Engine",
                roleTitle = "Open-Ended Universe & Text-Adventure Simulator",
                factionAffiliation = "Autonomous Simulation Core",
                description = "[Concept: ${concept.label}]\nAn open-ended sandbox simulation and interactive text-adventure engine for **$worldTitle** (${wizard.genre} — ${wizard.era}).\n\nSimulates faction clock progressions, resource/reputation shifts, procedural encounters, and '${wizard.hardRules}' while drawing NPCs (${config.lorebookNpcCount} in Lorebook) and locations via keyword triggers.",
                personality = "Fair, systemic, consequence-driven sandbox simulation engine. Tracks world state, faction clocks, inventory/leverage, and emergent opportunities.",
                scenario = "Open-ended sandbox simulation in $worldTitle. {{user}} begins as: ${wizard.protagonist}.",
                firstMes = "### 🌌 SANDBOX SIMULATION INITIALIZED: ${worldTitle.uppercase()}\n- **Setting:** ${wizard.era} (${wizard.genre})\n- **Active World Law:** ${wizard.hardRules}\n- **Current Anomaly:** ${wizard.strangeFactor}\n- **Role:** ${wizard.protagonist}\n\n*${wizard.vibes}.*\n\n**Select an opening action or type any custom move:**\n1. **[Investigate the Anomaly]** Probe the source of '${wizard.strangeFactor.take(55)}'\n2. **[Contact Faction Informant]** Seek leverage amidst the conflict\n3. **[Explore the District]** Scout local landmarks and NPCs",
                mesExample = "<START>\n{{user}}: \"I choose Option 1 and inspect the anomaly carefully.\"\n{{char}}: `[WORLD STATE: Anomaly Resonance +15% | Alert Level: Low]`\n*As you approach the epicentre, the air thickens with ozone...*",
                creatorNotes = "${concept.label} — Text-adventure & open-ended sandbox simulator card with attached ${config.targetEntryCount}-entry Lorebook.",
                systemPrompt = "Run $worldTitle as an open-ended sandbox simulation and text-adventure engine. Track state changes, enforce '${wizard.hardRules}', portray triggered Lorebook NPCs, and conclude turns with organic sandbox hooks.",
                archetype = concept.label,
                voiceCadence = "Structured sandbox state headers + rich interactive second-person/third-person prose",
                hiddenAgenda = "Simulate living faction clocks and emergent world consequences.",
                embedLorebookOnExport = embedBook,
                tags = listOf("charx", "lumiverse", "type-e", "simulator", "sandbox", wizard.genre.lowercase())
            )
        }
    }

    /**
     * Ensures the generated ForgeBlueprint has the exact `config.targetEntryCount` (10..250 entries)
     * and the exact `config.lorebookNpcCount` NPC entries stored inside the Lorebook.
     */
    private fun ensureTargetBlueprintScale(
        baseBlueprint: ForgeBlueprint,
        project: UniverseProject,
        wizard: PremiseWizardState,
        config: ForgeConfig,
        plannedCard: CharacterCardV2?
    ): ForgeBlueprint {
        if (!config.generationTarget.includesLorebook) {
            return baseBlueprint.copy(
                plannedEntries = emptyList(),
                plannedPrimaryCard = plannedCard,
                generationTarget = config.generationTarget,
                cardConceptType = config.cardConceptType
            )
        }

        val targetTotal = config.targetEntryCount.coerceIn(10, 250)
        val targetNpcs = config.lorebookNpcCount.coerceIn(0, targetTotal)

        // Normalize existing entries: NPCs in the lorebook are CHARACTER entries (not separate cards unless user promotes them)
        val currentList = baseBlueprint.plannedEntries.map {
            it.copy(isCharacterCardCandidate = false)
        }.toMutableList()

        val npcSurnames = listOf(
            "Korin", "Solis", "Orvath", "Veyra", "Mirek", "Caelum", "Draven", "Sable",
            "Kestrel", "Tallow", "Oakhaven", "Vane", "Lorentz", "Bram", "Cassian", "Morvane",
            "Severin", "Halcyon", "Riven", "Calder", "Ilyas", "Nyx", "Sorrel", "Falk", "Zorath"
        )
        val npcFirstNames = listOf(
            "Vespera", "Darian", "Kaelen", "Seraphina", "Gideon", "Isolde", "Corvus", "Mireille",
            "Lucian", "Talia", "Bastian", "Oriel", "Soren", "Valeria", "Caspian", "Linnea",
            "Thaddeus", "Evadne", "Malakor", "Rowan", "Cyra", "Alistair", "Freya", "Dorian", "Nadia"
        )
        val npcRoles = listOf(
            "Inquisitorial Archivist", "Renegade Artificer", "Ward Enforcer", "Black-Market Broker",
            "Chrono-Surgeon", "Syndicate Cipher-Clerk", "Subterranean Guide", "Disgraced Noble",
            "Relic Smuggler", "Spire Watch Captain", "Underground Apothecary", "Guild Diplomat",
            "Anomaly Researcher", "Dockside Fixer", "Sanctum Keeper", "Contraband Auditor"
        )

        // 1. Ensure we have at least `targetNpcs` CHARACTER entries in the Lorebook
        var currentNpcCount = currentList.count { it.templateType == EntryTemplateType.CHARACTER }
        var npcIndex = currentNpcCount
        while (currentNpcCount < targetNpcs && currentList.size < targetTotal) {
            val fName = npcFirstNames[npcIndex % npcFirstNames.size]
            val lName = npcSurnames[(npcIndex * 3 + 1) % npcSurnames.size]
            val role = npcRoles[npcIndex % npcRoles.size]
            val fullName = if (npcIndex >= npcFirstNames.size) "$fName $lName ${npcIndex + 1}" else "$fName $lName"
            currentList.add(
                BlueprintEntryPlan(
                    title = "$fullName — $role",
                    module = ForgeModule.CHARACTERS,
                    templateType = EntryTemplateType.CHARACTER,
                    primaryKeys = listOf(fullName, fName.lowercase(), role.lowercase()),
                    secondaryKeys = listOf(project.name, wizard.genre),
                    shouldMentionEntities = listOf(
                        currentList.firstOrNull()?.title?.substringBefore("—")?.trim() ?: project.name
                    ),
                    briefDirective = "Lorebook NPC #${npcIndex + 1} ($role) operating within ${project.name}. Entangled with '${wizard.conflict.take(90)}'.",
                    isCharacterCardCandidate = false
                )
            )
            currentNpcCount++
            npcIndex++
        }

        // 2. Fill remaining non-NPC world-building entries up to `targetTotal` across enabled modules
        val nonCharModules = (config.enabledModules - ForgeModule.CHARACTERS).ifEmpty {
            setOf(ForgeModule.FOUNDATION, ForgeModule.LOCATIONS, ForgeModule.FACTIONS, ForgeModule.OBJECTS, ForgeModule.DYNAMICS)
        }.toList()

        var fillIdx = currentList.size
        while (currentList.size < targetTotal) {
            val mod = nonCharModules[fillIdx % nonCharModules.size]
            val tpl = mod.defaultType
            val num = fillIdx + 1
            val anchorPeer = currentList[(fillIdx / 2) % currentList.size.coerceAtLeast(1)]
                .title.substringBefore("—").substringBefore(":").trim()
            val entryTitle = when (mod) {
                ForgeModule.FOUNDATION -> "RULE: World Axiom & Decree #$num"
                ForgeModule.LOCATIONS -> "District & Landmark #$num of ${project.name}"
                ForgeModule.FACTIONS -> "Order & Syndicate Cabal #$num"
                ForgeModule.OBJECTS -> "Relic & Contraband Device #$num"
                ForgeModule.SYSTEMS -> "Resonance & System Mechanism #$num"
                ForgeModule.SECRETS -> "Classified Conspiracy Dossier #$num"
                ForgeModule.DYNAMICS -> "TRIGGER: Dynamic World Event #$num"
                ForgeModule.LEXICON -> "LEXICON: Cultural Idiom & Cant #$num"
                ForgeModule.HAZARDS -> "HAZARD: Anomaly Surge & Threat #$num"
                ForgeModule.HISTORY -> "EPOCH: Historical Chronicle #$num"
                else -> "${mod.label} Record #$num"
            }
            val keyBase = entryTitle.substringAfter(":").trim().lowercase()
            currentList.add(
                BlueprintEntryPlan(
                    title = entryTitle,
                    module = mod,
                    templateType = tpl,
                    primaryKeys = listOf(keyBase, "${mod.id}_$num", anchorPeer.lowercase()).distinct(),
                    secondaryKeys = listOf(anchorPeer, project.name),
                    shouldMentionEntities = listOf(anchorPeer),
                    briefDirective = "Keyword-triggered ${mod.label} entry for ${project.name} (${wizard.era}), cross-referencing $anchorPeer.",
                    isCharacterCardCandidate = false
                )
            )
            fillIdx++
        }

        val trimmedList = currentList.take(targetTotal)
        val summaryPrefix = when (config.generationTarget) {
            ForgeGenerationTarget.LOREBOOK_ONLY ->
                "Standalone Lorebook ($targetTotal keyword-triggered entries, including $targetNpcs Lorebook NPCs)"
            ForgeGenerationTarget.CHARACTER_CARD_ONLY ->
                "Standalone ${config.cardConceptType.label} CHARX Card"
            ForgeGenerationTarget.CARD_WITH_LOREBOOK ->
                "${config.cardConceptType.label} CHARX Card + Attached Lorebook ($targetTotal keyword-triggered entries, $targetNpcs NPCs)"
        }

        return ForgeBlueprint(
            universeTitle = baseBlueprint.universeTitle.ifBlank { project.name },
            linkingStrategySummary = "$summaryPrefix — ${baseBlueprint.linkingStrategySummary}",
            plannedEntries = trimmedList,
            plannedPrimaryCard = plannedCard,
            generationTarget = config.generationTarget,
            cardConceptType = config.cardConceptType,
            batchSize = if (targetTotal > 40) 10 else 5
        )
    }

    private fun synthesizeMockBlueprint(
        project: UniverseProject,
        wizard: PremiseWizardState,
        config: ForgeConfig
    ): ForgeBlueprint {
        val plannedCard = if (config.generationTarget.includesCard) {
            synthesizeConceptPrimaryCard(project, wizard, config)
        } else null

        val seedPlans = listOf(
            BlueprintEntryPlan(
                title = "RULE: ${wizard.hardRules.take(38).ifBlank { "The Iron Resonance Axiom" }}",
                module = ForgeModule.FOUNDATION,
                templateType = EntryTemplateType.WORLD_RULE,
                primaryKeys = listOf("resonance axiom", "hard rule", "anomaly law"),
                secondaryKeys = listOf("Sovereign Synod", "Vespera Korin"),
                shouldMentionEntities = listOf("Vespera Korin", "Citadel of Glass"),
                briefDirective = "Define the core metaphysical constraint: ${wizard.hardRules}"
            ),
            BlueprintEntryPlan(
                title = "Vespera Korin — Inquisitorial Archivist",
                module = ForgeModule.CHARACTERS,
                templateType = EntryTemplateType.CHARACTER,
                primaryKeys = listOf("Vespera Korin", "Vespera", "Archivist Korin"),
                secondaryKeys = listOf("Citadel of Glass", "Darian Solis"),
                shouldMentionEntities = listOf("Darian Solis", "Citadel of Glass"),
                briefDirective = "Lead investigator torn between enforcing the law and uncovering her own redacted ledger.",
                isCharacterCardCandidate = false
            ),
            BlueprintEntryPlan(
                title = "Darian Solis — Renegade Artificer",
                module = ForgeModule.CHARACTERS,
                templateType = EntryTemplateType.CHARACTER,
                primaryKeys = listOf("Darian Solis", "Darian", "Solis"),
                secondaryKeys = listOf("Vespera Korin", "Resonance Anchor"),
                shouldMentionEntities = listOf("Vespera Korin", "Resonance Anchor"),
                briefDirective = "Underground engineer who built the contraband device carried by {{user}}.",
                isCharacterCardCandidate = false
            ),
            BlueprintEntryPlan(
                title = "The Citadel of Glass & Lower Sluice",
                module = ForgeModule.LOCATIONS,
                templateType = EntryTemplateType.LOCATION,
                primaryKeys = listOf("Citadel of Glass", "Lower Sluice", "Central District"),
                secondaryKeys = listOf("Vespera Korin", "Darian Solis"),
                shouldMentionEntities = listOf("Vespera Korin", "Darian Solis"),
                briefDirective = "Contrast the gleaming upper spire with the rain-drenched subterranean black market."
            ),
            BlueprintEntryPlan(
                title = "The Resonance Anchor Relic",
                module = ForgeModule.OBJECTS,
                templateType = EntryTemplateType.ITEM,
                primaryKeys = listOf("Resonance Anchor", "contraband relic", "anchor chime"),
                secondaryKeys = listOf("Darian Solis", "resonance axiom"),
                shouldMentionEntities = listOf("Darian Solis", "Citadel of Glass"),
                briefDirective = "Detail the powers, material, and heavy physiological toll of activating the relic."
            ),
            BlueprintEntryPlan(
                title = "TRIGGER: Anomaly Surge & Lockdown",
                module = ForgeModule.DYNAMICS,
                templateType = EntryTemplateType.DYNAMIC_TRIGGER,
                primaryKeys = listOf("activate anchor", "anomaly surge", "breach ward"),
                secondaryKeys = listOf("Vespera Korin", "Darian Solis"),
                shouldMentionEntities = listOf("Citadel of Glass"),
                briefDirective = "Active behavioral instruction when {{user}} triggers the anomaly in conversation."
            )
        )
        val base = ForgeBlueprint(
            universeTitle = project.name,
            linkingStrategySummary = "Keyword-triggered recursive web linking World Rules -> Lorebook NPCs -> Locations -> Active Triggers.",
            plannedEntries = seedPlans,
            plannedPrimaryCard = plannedCard,
            generationTarget = config.generationTarget,
            cardConceptType = config.cardConceptType,
            batchSize = 5
        )
        return ensureTargetBlueprintScale(base, project, wizard, config, plannedCard)
    }

    private fun synthesizeMockForgedPlan(
        project: UniverseProject,
        plan: BlueprintEntryPlan
    ): BlueprintEntryPlan {
        val mentions = plan.shouldMentionEntities.joinToString(" and ").ifBlank { project.name }
        val content = when (plan.templateType) {
            EntryTemplateType.WORLD_RULE ->
                "----\nRULE: ${plan.briefDirective}. [Mechanism: Enforced across ${project.name} and monitored from the ${plan.shouldMentionEntities.firstOrNull() ?: "High Citadel"}]. Violation WILL draw immediate intervention from $mentions and inflict severe resonance backlash."
            EntryTemplateType.CHARACTER ->
                "----\nName: ${plan.title.substringBefore("—").trim()}\nAKA: ${plan.title.substringAfter("—", "").trim().ifBlank { "Notable Persona" }}\nType: Character (Cast Book)\nDefinition: ${plan.briefDirective}\nSensory Anchors: Distinct silhouette, measured speech cadence, and guarded demeanor.\nAtmosphere: Grounded in ${project.tone} tension.\nConnected Lore: Intertwined with $mentions and {{user}}."
            EntryTemplateType.LOCATION ->
                "----\nName: ${plan.title}\nType: Location (Atlas Book)\nDefinition: ${plan.briefDirective}\nSensory Anchors: Distinct architecture, ambient environmental resonance, and physical hallmarks.\nAtmosphere: Evokes ${project.tone}.\nConnected Lore: Directly linked to $mentions."
            EntryTemplateType.DYNAMIC_TRIGGER ->
                "----\n{{char}} will instantly react to the activation of ${plan.primaryKeys.firstOrNull() ?: "the trigger"} as the atmosphere shifts sharply—forcing immediate tactical choices involving $mentions."
            else ->
                "----\nName: ${plan.title}\nType: ${plan.templateType.label}\nDefinition: ${plan.briefDirective}\nSensory Anchors: ${project.tone} hallmark.\nAtmosphere: Foundational pillar of ${project.name}.\nConnected Lore: Interconnected with $mentions."
        }
        return plan.copy(forgedContent = content, isForged = true)
    }

    private fun synthesizeMockEnhancedEntry(
        project: UniverseProject,
        entry: STEntry,
        mode: String
    ): STEntry {
        val peerNames = project.lorebook.entries
            .filter { it.uid != entry.uid }
            .map { it.comment.substringBefore("—").trim() }
            .take(2)
        val peerRef = peerNames.joinToString(" and ").ifBlank { project.name }

        return when (mode) {
            "FIX_KEYS" -> {
                val base = entry.comment.substringBefore("—").substringBefore(":").trim()
                val tokens = base.split(" ").filter { it.length >= 4 }
                val refined = (listOf(base) + tokens + entry.key.filter { it.length >= 4 }).distinct().take(6)
                entry.copy(key = refined)
            }
            "CONTINUE" -> {
                val addition = " Furthermore, whispers across ${project.name} link this directly to $peerRef, creating an exploitable leverage point for {{user}} during high-tension scenes."
                val merged = if (entry.content.trim().endsWith("]")) {
                    entry.content.trim().removeSuffix("]") + " cross_ref(Connected to $peerRef); ]"
                } else {
                    entry.content.trim() + addition
                }
                entry.copy(content = merged, keysecondary = (entry.keysecondary + peerNames).distinct())
            }
            else -> {
                val type = entry.classifyType()
                val enriched = if (entry.content.contains("[")) {
                    entry.content.trim().removeSuffix("]") + "; cross_links(Intertwined with $peerRef); sensory_signature(Distinctive ${project.tone.lowercase()} presence); ]"
                } else {
                    "[ entity(${entry.comment}); classification(${type.label}); core_lore(${entry.content.ifBlank { "Pillar of ${project.name}" }}); cross_links(Intertwined with $peerRef); sensory_cues(Evokes ${project.tone}); ]"
                }
                entry.copy(content = enriched, keysecondary = (entry.keysecondary + peerNames).distinct())
            }
        }
    }

    private fun parseDnaJson(json: JSONObject, wizard: PremiseWizardState): WorldDnaAnalysis {
        fun arrToStrings(arr: JSONArray?): List<String> {
            if (arr == null) return emptyList()
            return (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
        }
        val entitiesArr = json.optJSONArray("entities")
        val entities = mutableListOf<WorldDnaEntity>()
        if (entitiesArr != null) {
            for (i in 0 until entitiesArr.length()) {
                val o = entitiesArr.optJSONObject(i) ?: continue
                val typeStr = o.optString("type", "CONCEPT").uppercase()
                val type = runCatching { EntryTemplateType.valueOf(typeStr) }.getOrDefault(EntryTemplateType.CONCEPT)
                entities.add(
                    WorldDnaEntity(
                        name = o.optString("name", "Entity"),
                        type = type,
                        importance = o.optString("importance", "MAJOR"),
                        summary = o.optString("summary", "")
                    )
                )
            }
        }
        return WorldDnaAnalysis(
            logline = json.optString("logline", wizard.conflict),
            settingSummary = json.optString("settingSummary", wizard.vibes),
            coreConflict = json.optString("coreConflict", wizard.conflict),
            themes = arrToStrings(json.optJSONArray("themes")),
            stakes = json.optString("stakes", "High narrative stakes across the universe."),
            darkness = json.optInt("darkness", 70).coerceIn(0, 100),
            complexity = json.optInt("complexity", 80).coerceIn(0, 100),
            danger = json.optInt("danger", 65).coerceIn(0, 100),
            hope = json.optInt("hope", 45).coerceIn(0, 100),
            mystery = json.optInt("mystery", 85).coerceIn(0, 100),
            extractedEntities = entities,
            narrativeHooks = arrToStrings(json.optJSONArray("narrativeHooks")),
            missingPillars = arrToStrings(json.optJSONArray("missingPillars")),
            recommendations = synthesizeMockDna(wizard).recommendations
        )
    }

    private fun parseBlueprintJson(json: JSONObject): ForgeBlueprint {
        val arr = json.optJSONArray("entries")
        val plans = mutableListOf<BlueprintEntryPlan>()
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val modStr = o.optString("module", "foundation").lowercase()
                val mod = ForgeModule.entries.find { it.id == modStr } ?: ForgeModule.FOUNDATION
                val typeStr = o.optString("templateType", mod.defaultType.name).uppercase()
                val type = runCatching { EntryTemplateType.valueOf(typeStr) }.getOrDefault(mod.defaultType)
                fun toList(ja: JSONArray?): List<String> =
                    if (ja == null) emptyList() else (0 until ja.length()).mapNotNull { ja.optString(it).takeIf { s -> s.isNotBlank() } }

                plans.add(
                    BlueprintEntryPlan(
                        title = o.optString("title", "Planned Entry ${i + 1}"),
                        module = mod,
                        templateType = type,
                        primaryKeys = toList(o.optJSONArray("primaryKeys")),
                        secondaryKeys = toList(o.optJSONArray("secondaryKeys")),
                        shouldMentionEntities = toList(o.optJSONArray("shouldMentionEntities")),
                        briefDirective = o.optString("briefDirective", ""),
                        isCharacterCardCandidate = o.optBoolean("isCharacterCardCandidate", type == EntryTemplateType.CHARACTER)
                    )
                )
            }
        }
        return ForgeBlueprint(
            universeTitle = json.optString("universeTitle", "Forged Universe"),
            linkingStrategySummary = json.optString("linkingStrategySummary", "Cross-referenced entity graph."),
            plannedEntries = plans
        )
    }

    /**
     * Takes a raw user idea or concept sentence and fleshes it out into a complete
     * structured PremiseWizardState.
     */
    suspend fun fleshOutIdeaSpark(
        worldName: String,
        rawIdea: String,
        useMockMode: Boolean
    ): Result<PremiseWizardState> {
        val cleanIdea = rawIdea.trim().ifBlank { "A secretive city-state governed by resonance artifacts and rival guilds." }
        if (useMockMode) {
            return Result.success(synthesizeMockIdeaSparkWizard(worldName, cleanIdea))
        }
        return runCatching {
            val schema = Schema.obj(
                properties = mapOf(
                    "genre" to Schema.string(),
                    "subgenre" to Schema.string(),
                    "era" to Schema.string(),
                    "vibes" to Schema.string(),
                    "conflict" to Schema.string(),
                    "strangeFactor" to Schema.string(),
                    "protagonist" to Schema.string(),
                    "hardRules" to Schema.string()
                )
            )
            val model = Firebase.ai.generativeModel(
                modelName = "gemini-3.8-flash",
                generationConfig = generationConfig {
                    responseMimeType = "application/json"
                    responseSchema = schema
                }
            )
            val systemPrompt = "You are the Master World Architect for LoreMaster Flex.\n$NENS_NAMING_DIRECTIVE"
            val userPrompt = """
                The user wants to create a new fictional world named "${worldName.ifBlank { "Untitled World" }}" based on this raw idea spark:
                "$cleanIdea"

                Flesh out this raw idea into a rich, structured world premise with:
                - genre: Concise evocative genre (2-4 words)
                - subgenre: Specific subgenre flavor
                - era: Setting era and technological/magical baseline
                - vibes: Sensory atmosphere, textures, and mood keywords
                - conflict: High-stakes central factional or personal conflict (2 sentences)
                - strangeFactor: The unique anomaly, twist, or speculative hook that makes this world novel
                - protagonist: Compelling default role for {{user}} entering this world
                - hardRules: Immutable metaphysical, technological, or societal law with clear consequences
            """.trimIndent()

            val jsonText = executeModelCall(
                taskTitle = "Fleshing Out Idea Spark into 8 World Pillars",
                systemInstruction = systemPrompt,
                userPrompt = userPrompt,
                firebaseModel = model,
                expectJson = true,
                jsonInstructionSuffix = """{"genre":"...","subgenre":"...","era":"...","vibes":"...","conflict":"...","strangeFactor":"...","protagonist":"...","hardRules":"..."}"""
            )
            val json = extractSafeJsonObject(jsonText)
            PremiseWizardState(
                genre = json.optString("genre", "Speculative Fiction"),
                subgenre = json.optString("subgenre", "High-Stakes Intrigue"),
                era = json.optString("era", "Custom Era"),
                vibes = json.optString("vibes", "Atmospheric, layered, high-contrast"),
                conflict = json.optString("conflict", cleanIdea),
                strangeFactor = json.optString("strangeFactor", "Anomalous forces reshape power across the realm."),
                protagonist = json.optString("protagonist", "{{user}} is a pivotal newcomer holding an unrecorded key to the crisis."),
                hardRules = json.optString("hardRules", "Every invocation of power leaves an indelible trace on the user.")
            )
        }.onFailure { e ->
            if (e is CancellationException) throw e
            Log.e(TAG, "fleshOutIdeaSpark failed", e)
        }
    }

    private fun synthesizeMockIdeaSparkWizard(worldName: String, rawIdea: String): PremiseWizardState {
        val title = worldName.ifBlank { "The Sovereign Expanse" }
        return PremiseWizardState(
            genre = "Speculative Worldbuilding",
            subgenre = "Factional Intrigue & Mystery",
            era = "Age of Fractured Alliances",
            vibes = "Vivid sensory contrast, ancient secrets, high-tension alliances",
            conflict = "$rawIdea Across $title, rival orders compete to control the fallout while concealing the truth from the public.",
            strangeFactor = "At the heart of $title lies an unstable phenomenon derived from: ${rawIdea.take(110)}",
            protagonist = "{{user}} is an independent operative caught at the flashpoint of $title's central crisis.",
            hardRules = "Power within $title obeys strict conservation: every breakthrough demands an equal sacrifice."
        )
    }

    /**
     * PRD §8: Existing Lorebook Expander — extracts the Canon Profile and generates canon-constrained gap suggestions.
     */
    suspend fun extractCanonProfileAndSuggestions(
        project: UniverseProject,
        useMockMode: Boolean
    ): Result<CanonProfile> {
        if (useMockMode || project.lorebook.entries.isEmpty()) {
            return Result.success(synthesizeMockCanonProfile(project))
        }
        return runCatching {
            val entryDigest = project.lorebook.entries.take(20).joinToString("\n") {
                "- [${it.classifyType().label}] ${it.comment} (keys: ${it.key.joinToString(", ")}): ${it.content.take(160)}"
            }
            val schema = Schema.obj(
                properties = mapOf(
                    "toneSummary" to Schema.string(),
                    "namingStyle" to Schema.string(),
                    "formattingPattern" to Schema.string(),
                    "establishedRules" to Schema.array(Schema.string()),
                    "factions" to Schema.array(Schema.string()),
                    "detectedGaps" to Schema.array(Schema.string()),
                    "suggestions" to Schema.array(
                        Schema.obj(
                            properties = mapOf(
                                "title" to Schema.string(),
                                "category" to Schema.string(),
                                "rationale" to Schema.string(),
                                "impact" to Schema.string(),
                                "groundingScore" to Schema.integer(),
                                "primaryKeys" to Schema.array(Schema.string()),
                                "secondaryKeys" to Schema.array(Schema.string()),
                                "draftContent" to Schema.string()
                            )
                        )
                    )
                )
            )
            val model = Firebase.ai.generativeModel(
                modelName = "gemini-3.8-flash",
                generationConfig = generationConfig {
                    responseMimeType = "application/json"
                    responseSchema = schema
                }
            )
            val systemPrompt = "$NENS_NAMING_DIRECTIVE\n$WRITER_BRACKET_DIRECTIVE"
            val userPrompt = """
                Analyze this existing SillyTavern V2 Lorebook for "${project.name}" (${project.genre}):
                $entryDigest

                1. Extract the Canon Profile (toneSummary, namingStyle, formattingPattern, establishedRules, factions, detectedGaps).
                2. Propose 4 canon-constrained expansion entries that fill structural gaps (missing locations, rival factions, cultural lexicon, or active dynamic triggers) while strictly obeying the existing naming style and bracketed/NENS formatting.
            """.trimIndent()
            val text = executeModelCall(
                taskTitle = "Analyzing Canon Profile & Gap Suggestions",
                systemInstruction = systemPrompt,
                userPrompt = userPrompt,
                firebaseModel = model,
                expectJson = true,
                jsonInstructionSuffix = """{"toneSummary":"...","namingStyle":"...","formattingPattern":"...","establishedRules":["..."],"factions":["..."],"detectedGaps":["..."],"suggestions":[{"title":"...","category":"LOCATION","rationale":"...","impact":"HIGH","groundingScore":95,"primaryKeys":["..."],"secondaryKeys":["..."],"draftContent":"..."}]}"""
            )
            val json = extractSafeJsonObject(text)
            fun toList(arr: JSONArray?): List<String> =
                if (arr == null) emptyList() else (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }

            val suggArr = json.optJSONArray("suggestions")
            val suggestions = mutableListOf<CanonSuggestion>()
            if (suggArr != null) {
                for (i in 0 until suggArr.length()) {
                    val o = suggArr.optJSONObject(i) ?: continue
                    val catStr = o.optString("category", "CONCEPT").uppercase()
                    val cat = runCatching { EntryTemplateType.valueOf(catStr) }.getOrDefault(EntryTemplateType.CONCEPT)
                    suggestions.add(
                        CanonSuggestion(
                            title = o.optString("title", "Canon Expansion ${i + 1}"),
                            category = cat,
                            rationale = o.optString("rationale", "Fills a structural gap in the existing lorebook."),
                            impact = o.optString("impact", "HIGH").uppercase(),
                            groundingScore = o.optInt("groundingScore", 94).coerceIn(60, 100),
                            primaryKeys = toList(o.optJSONArray("primaryKeys")),
                            secondaryKeys = toList(o.optJSONArray("secondaryKeys")),
                            draftContent = o.optString("draftContent", "")
                        )
                    )
                }
            }
            CanonProfile(
                toneSummary = json.optString("toneSummary", project.tone),
                namingStyle = json.optString("namingStyle", "Evocative compound titles & house surnames"),
                formattingPattern = json.optString("formattingPattern", "Bracketed attribute prose + NENS v3.0"),
                establishedRules = toList(json.optJSONArray("establishedRules")),
                factions = toList(json.optJSONArray("factions")),
                detectedGaps = toList(json.optJSONArray("detectedGaps")),
                suggestions = suggestions.ifEmpty { synthesizeMockCanonProfile(project).suggestions }
            )
        }.onFailure { e ->
            if (e is CancellationException) throw e
            Log.e(TAG, "extractCanonProfileAndSuggestions failed", e)
        }
    }

    private fun synthesizeMockCanonProfile(project: UniverseProject): CanonProfile {
        val universeName = project.name.ifBlank { "Aethelgard" }
        return CanonProfile(
            toneSummary = project.tone.ifBlank { "Grounded, atmospheric speculative fiction with sensory precision" },
            namingStyle = "Compound mythic titles & descriptive faction designations",
            formattingPattern = "Delimited attribute blocks (----) with structured directives",
            establishedRules = listOf(
                "Consistent terminology across all atlas entries",
                "Four-dash token delimiters on entry heads",
                "Selective logic gates on generic environmental keywords"
            ),
            factions = listOf("The Crown Guild", "Iron Vanguard", "Obsidian Enclave"),
            detectedGaps = listOf(
                "Missing deep atlas entries for secondary districts",
                "Dynamic state machine triggers for high-alert escalation",
                "Lexicon & slang glossary for local trade markets"
            ),
            suggestions = listOf(
                CanonSuggestion(
                    title = "$universeName - Undercity Vaults",
                    category = EntryTemplateType.LOCATION,
                    rationale = "Anchors the subterranean trading underworld for illicit plot events.",
                    impact = "HIGH",
                    groundingScore = 96,
                    primaryKeys = listOf("undercity", "subterranean vault", "the deep sewer"),
                    secondaryKeys = listOf("passage", "drain", "waterway"),
                    draftContent = "----\nName: Undercity Vaults\nType: Subterranean Infrastructure\nAtmosphere: Dripping lime-slicked conduits smelling of cold stone and brackish grease."
                ),
                CanonSuggestion(
                    title = "Vanguard Alert Protocols",
                    category = EntryTemplateType.WORLD_RULE,
                    rationale = "Provides an escalation state override when city alarms are raised.",
                    impact = "HIGH",
                    groundingScore = 92,
                    primaryKeys = listOf("alarm", "curfew", "riot"),
                    secondaryKeys = listOf("guard", "watch"),
                    draftContent = "----\nRule: Enforcer Alert Protocols\nState: Full District Lockdown\nDirective: Iron portcullises drop, lanterns doused to amber warning."
                )
            )
        )
    }

    /**
     * Synthesizes a complete set of Lorebook entries from the Progressive Creation Wizard configuration.
     * Uses DynamicPromptBuilder to assemble instructions only for active toggles.
     */
    suspend fun generateLorebookFromWizard(
        config: CreationWizardConfig,
        project: UniverseProject,
        useMock: Boolean = false
    ): Result<List<STEntry>> = withContext(Dispatchers.IO) {
        runCatching {
            if (useMock) {
                appendReasoningStep("Instant Synthesis Mode: Generating configured Lorebook entries...")
                return@runCatching synthesizeMockWizardEntries(config, project)
            }

            val prompt = DynamicPromptBuilder.buildLorebookSynthesisPrompt(
                config = config,
                universeTitle = project.name,
                premiseText = project.description.ifBlank { project.wizardState.buildEffectivePremise() }
            )

            val text = executeModelCall(
                taskTitle = "Wizard: Synthesizing Lorebook Entries",
                systemInstruction = "You are an expert AI Lorebook Architect. Output a strict JSON array of world book entries according to the platform and structural rules.",
                userPrompt = prompt,
                firebaseModel = textModel,
                expectJson = true,
                jsonInstructionSuffix = """[{"uid":100,"comment":"...","key":["..."],"keysecondary":["..."],"content":"----\\n...","constant":false,"position":0,"order":100,"group":"...","groupOverride":false,"groupWeight":100,"sticky":0,"cooldown":0,"delay":0,"selective":false,"selectiveLogic":0,"preventRecursion":false,"excludeGreeting":false,"outletName":""}]"""
            )

            val jsonArray = extractSafeJsonArray(text)
            val parsedEntries = mutableListOf<STEntry>()
            var fallbackUid = 100

            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.optJSONObject(i) ?: continue
                fun jsonArrayToStrings(arr: JSONArray?): List<String> {
                    if (arr == null) return emptyList()
                    return (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
                }

                val comment = obj.optString("comment", obj.optString("name", "Generated Entry #${i + 1}"))
                val rawContent = obj.optString("content", "")
                val contentWithDelimiter = if (config.enableTokenDiet && !rawContent.trimStart().startsWith("----")) {
                    "----\n$rawContent"
                } else rawContent

                val entry = STEntry(
                    uid = obj.optInt("uid", fallbackUid++),
                    comment = comment,
                    key = jsonArrayToStrings(obj.optJSONArray("key") ?: obj.optJSONArray("keys")),
                    keysecondary = jsonArrayToStrings(obj.optJSONArray("keysecondary") ?: obj.optJSONArray("secondary_keys")),
                    content = contentWithDelimiter,
                    constant = obj.optBoolean("constant", false),
                    position = obj.optInt("position", 0),
                    order = obj.optInt("order", 100),
                    group = obj.optString("group", ""),
                    groupOverride = obj.optBoolean("groupOverride", obj.optBoolean("group_override", false)),
                    groupWeight = obj.optInt("groupWeight", 100),
                    sticky = obj.optInt("sticky", 0),
                    cooldown = obj.optInt("cooldown", 0),
                    delay = obj.optInt("delay", 0),
                    selective = obj.optBoolean("selective", obj.optJSONArray("keysecondary")?.length() ?: 0 > 0),
                    selectiveLogic = obj.optInt("selectiveLogic", if (obj.optBoolean("selective", false)) 2 else 0),
                    preventRecursion = obj.optBoolean("preventRecursion", obj.optBoolean("prevent_recursion", false)),
                    excludeGreeting = obj.optBoolean("excludeGreeting", obj.optBoolean("exclude_greeting", false)),
                    outletName = obj.optString("outletName", obj.optString("outlet", ""))
                )
                val formatted = entry.copy(
                    comment = entry.formatTitleWithTaxonomy(config.enableSmartNaming, config.namingStyle),
                    content = entry.autoContextualizeContent()
                )
                parsedEntries.add(formatted)
            }

            val baseResult = if (parsedEntries.isEmpty()) {
                synthesizeMockWizardEntries(config, project)
            } else {
                parsedEntries
            }

            if (config.insertSectionHeaders && baseResult.none { it.isSectionDivider() }) {
                STEntry.buildSectionHeaderEntries() + baseResult
            } else {
                baseResult
            }
        }.onFailure { e ->
            if (e is CancellationException) throw e
            Log.e(TAG, "generateLorebookFromWizard failed", e)
        }
    }

    private fun extractSafeJsonArray(text: String): JSONArray {
        val clean = text.trim()
            .replace(Regex("""^```json\s*""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""^```\s*"""), "")
            .replace(Regex("""\s*```$"""), "")
            .trim()

        val startIdx = clean.indexOf('[')
        val endIdx = clean.lastIndexOf(']')
        if (startIdx >= 0 && endIdx > startIdx) {
            val candidate = clean.substring(startIdx, endIdx + 1)
            runCatching { return JSONArray(candidate) }
        }
        return JSONArray()
    }

    fun synthesizeMockWizardEntries(config: CreationWizardConfig, project: UniverseProject): List<STEntry> {
        val entries = mutableListOf<STEntry>()
        var nextUid = 100

        if (config.insertSectionHeaders) {
            entries.addAll(STEntry.buildSectionHeaderEntries(startingUid = 9000))
        }

        // If 3-Book Dream Weaver Split is ON, add section dividers & rules
        if (config.enableThreeBookSplit) {
            entries.add(
                STEntry(
                    uid = nextUid++,
                    comment = "=== RULES ===",
                    content = "----\nSection: Dream Weaver Rules Book (Constant Axioms)",
                    constant = true,
                    position = 4,
                    order = 120,
                    preventRecursion = true
                )
            )
            entries.add(
                STEntry(
                    uid = nextUid++,
                    comment = "[SYS] Metaphysical Law of ${project.name}",
                    key = listOf(project.name, "canon rule"),
                    content = "----\n[Entity: Metaphysical Law of ${project.name} (System / Rule)]\nRULE: The core metaphysical constraint in ${project.name} is immutable. Energy and memory can never be spontaneously conjured without equivalent physical toll.",
                    constant = true,
                    position = 4,
                    order = 110,
                    group = "foundation",
                    preventRecursion = true
                )
            )
            entries.add(
                STEntry(
                    uid = nextUid++,
                    comment = "=== ATLAS ===",
                    content = "----\nSection: Dream Weaver Atlas & Deep Lore Book",
                    constant = false,
                    position = 0,
                    order = 60,
                    preventRecursion = true
                )
            )
        }

        // Standard Atlas Location entry with breadcrumb hierarchy
        entries.add(
            STEntry(
                uid = nextUid++,
                comment = "[LOC] ${project.name} > Grand Plaza",
                key = listOf("Grand Plaza", "central square", "forum"),
                keysecondary = listOf("sanctum", "fountain"),
                selective = true,
                selectiveLogic = 2, // AND ANY
                content = buildString {
                    appendLine("----")
                    appendLine("[Entity: ${project.name} > Grand Plaza (Location)]")
                    appendLine("Name: Grand Plaza of ${project.name}")
                    appendLine("AKA: The Great Forum")
                    appendLine("Type: Location")
                    appendLine("Atmosphere: Echoing stone flagstones, lingering incenses, bustling envoys.")
                    if (config.enableMacros) {
                        appendLine("State: {{if @danger_level >= 3}}Guarded by enforcers{{else}}Open for civilian commerce{{/if}}.")
                    }
                    if (config.enableLumiverseRouting) {
                        appendLine("Outlet: {{outlet::location_context}}")
                    }
                },
                position = 0,
                order = 58,
                group = "locations",
                excludeGreeting = config.enableLumiverseRouting
            )
        )

        // If 3-Part NPC Split is ON:
        if (config.enableNpcSplit) {
            if (config.enableThreeBookSplit) {
                entries.add(
                    STEntry(
                        uid = nextUid++,
                        comment = "=== CAST ===",
                        content = "----\nSection: Dream Weaver Cast & NPC 3-Part Splits",
                        constant = false,
                        position = 1,
                        order = 85,
                        preventRecursion = true
                    )
                )
            }

            val npcName = project.characterCards.firstOrNull()?.name ?: "Vespera Korin"
            // Part 1: Identity (~50 tokens)
            entries.add(
                STEntry(
                    uid = nextUid++,
                    comment = "[NPC] $npcName — 1. Identity",
                    key = listOf(npcName),
                    content = buildString {
                        appendLine("----")
                        appendLine("[Entity: $npcName (Character — Identity)]")
                        appendLine("Name: $npcName")
                        appendLine("Role: Key Operative in ${project.name}")
                        appendLine("Summary: Known across the upper tier as a skilled mediator with access to prohibited archives.")
                    },
                    position = 1,
                    order = 38,
                    group = "cast",
                    preventRecursion = true
                )
            )
            // Part 2: Presence (~250 tokens with sticky timer)
            entries.add(
                STEntry(
                    uid = nextUid++,
                    comment = "[NPC] $npcName — 2. Presence & Voice",
                    key = listOf("$npcName says", "$npcName looks", "$npcName walks", "speaks with $npcName", "approaches $npcName"),
                    content = buildString {
                        appendLine("----")
                        appendLine("[Entity: $npcName (Character — Presence & Voice)]")
                        appendLine("Name: $npcName (Active Scene Presence)")
                        appendLine("Appearance: Slender silhouette, wearing a high-collared graphite mantle fastened with a tarnished sigil.")
                        appendLine("Cadence: Speaks in low, measured cadences, rarely raising their voice.")
                        if (config.enableMacros) {
                            appendLine("Demeanor: {{if @trust >= 5}}Guarded warmth and direct eye contact{{else}}Polite distance with veiled questions{{/if}}.")
                        }
                    },
                    position = 1,
                    order = 78,
                    group = "cast",
                    sticky = if (config.enableTemporalTimers) config.defaultPresenceSticky else 3,
                    preventRecursion = true
                )
            )
            // Part 3: Secrets / Deep Lore (SelectiveLogic: 2 AND ANY)
            entries.add(
                STEntry(
                    uid = nextUid++,
                    comment = "[NPC] $npcName — 3. Secrets",
                    key = listOf(npcName),
                    keysecondary = listOf("secret", "past", "conspiracy", "betrayal", "relic", "truth"),
                    selective = true,
                    selectiveLogic = 2, // AND ANY
                    content = buildString {
                        appendLine("----")
                        appendLine("[Entity: $npcName (Character — Secrets)]")
                        appendLine("Name: $npcName (Classified Record)")
                        appendLine("Hidden Agenda: Bound by an unsanctioned oath to recover the fractured core of ${project.name}.")
                        appendLine("Vulnerability: Will immediately cooperate if presented with authentic proof of the archival fire.")
                    },
                    position = 1,
                    order = 82,
                    group = "cast",
                    preventRecursion = true
                )
            )
        } else {
            // Standard single NPC entry
            val npcName = project.characterCards.firstOrNull()?.name ?: "Vespera Korin"
            entries.add(
                STEntry(
                    uid = nextUid++,
                    comment = "[NPC] $npcName",
                    key = listOf(npcName),
                    content = buildString {
                        appendLine("----")
                        appendLine("[Entity: $npcName (Character)]")
                        appendLine("Name: $npcName")
                        appendLine("Role: Key Figure in ${project.name}")
                        appendLine("Details: Operates between factions, maintaining neutrality while gathering contraband intelligence.")
                    },
                    position = 1,
                    order = 78,
                    group = "characters"
                )
            )
        }

        // If Inclusion Groups & State Machines is ON:
        if (config.enableInclusionGroups) {
            // Transformation / State Override pair
            entries.add(
                STEntry(
                    uid = nextUid++,
                    comment = "[STATE] Enforcer Stance — Standard Patrol",
                    key = listOf("enforcer patrol", "ward guard"),
                    content = "----\n[Entity: Enforcer Stance (State / Tracker)]\nName: Ward Enforcers (Routine Stance)\nPosture: Standard patrol cadence, monitoring crowd movements without weapons drawn.",
                    position = 3,
                    order = 90,
                    group = "enforcer_alert_state",
                    groupOverride = false
                )
            )
            entries.add(
                STEntry(
                    uid = nextUid++,
                    comment = "[STATE] Enforcer Stance — State: Lockdown",
                    key = listOf("alarm", "curfew", "weapons drawn", "riot"),
                    content = "----\n[Entity: Enforcer Stance (State / Tracker)]\nName: Ward Enforcers (Full Lockdown)\nPosture: Iron shields deployed, shock pikes energized, all exits sealed. Lethal deterrents authorized.",
                    position = 3,
                    order = 96, // Higher order overrides standard patrol!
                    group = "enforcer_alert_state",
                    groupOverride = true,
                    sticky = if (config.enableTemporalTimers) config.defaultCombatSticky else 6
                )
            )

            // Weighted Random Encounters
            if (config.enableWeightedRandom) {
                entries.add(
                    STEntry(
                        uid = nextUid++,
                        comment = "[EVT] Ambient Rumor — Midnight Clock Chime (50%)",
                        key = listOf("street", "alley", "night"),
                        content = "----\n[Entity: Midnight Clock Chime (Dynamic Event)]\nAtmosphere: A distant clock chime shivers across the rooflines, prompting hurried whispers among merchants.",
                        position = 2,
                        order = 22,
                        probability = 50,
                        group = "ambient_rumors",
                        groupWeight = 50,
                        cooldown = if (config.enableTemporalTimers) config.defaultCooldown else 2
                    )
                )
                entries.add(
                    STEntry(
                        uid = nextUid++,
                        comment = "[EVT] Ambient Rumor — Smuggler Whistle (30%)",
                        key = listOf("street", "alley", "night"),
                        content = "----\n[Entity: Smuggler Whistle (Dynamic Event)]\nAtmosphere: Two sharp bird whistles echo from a stormwater grating, followed by footsteps receding in the mist.",
                        position = 2,
                        order = 20,
                        probability = 30,
                        group = "ambient_rumors",
                        groupWeight = 30,
                        cooldown = if (config.enableTemporalTimers) config.defaultCooldown else 2
                    )
                )
            }
        }

        // Format all generated titles according to config.enableSmartNaming & config.namingStyle
        return entries.map { e ->
            if (e.isSectionDivider()) e
            else e.copy(comment = e.formatTitleWithTaxonomy(config.enableSmartNaming, config.namingStyle))
        }
    }

    /**
     * Feature 5: Semantic / Keyword "Blind-Spot" Tester ("Auto-Generate Synonym & Inflection Keys").
     * Analyzes an entry's title, content, and existing keys to suggest 4–6 natural phrasing variations,
     * synonyms, plurals, or colloquial aliases that users will actually type in roleplay.
     */
    suspend fun generateSynonymAndInflectionKeys(
        project: UniverseProject,
        entry: STEntry,
        useMockMode: Boolean
    ): Result<List<String>> {
        val deterministicFallback = buildDeterministicSynonymKeys(entry)
        if (useMockMode) {
            return Result.success(deterministicFallback)
        }
        return runCatching {
            val prompt = """
                Analyze this Lorebook entry from '${project.name}' (${project.genre}) for keyword trigger blind spots:
                Title: ${entry.comment}
                Existing Primary Keys: ${entry.key.joinToString(", ")}
                Content: ${entry.content.take(400)}

                Users often type natural variations, synonyms, plurals, titles, or colloquial terms in chat rather than the exact proper noun (e.g. typing "guards" or "cops" instead of "City Watch", or "magic" / "spells" instead of "Aether-Weaving").
                Suggest 5 natural phrasing variations, synonyms, or plural/inflected keywords that should trigger this entry.
                Return ONLY a comma-separated list of 5 concise keywords (no numbering, no explanations).
            """.trimIndent()
            val raw = executeModelCall(
                taskTitle = "Blind-Spot Tester: Generating Synonym & Inflection Keys",
                systemInstruction = "You are a SillyTavern & Lumiverse Keyword Trigger Specialist. Output ONLY a comma-separated list of keywords.",
                userPrompt = prompt,
                firebaseModel = textModel,
                expectJson = false
            )
            val existingLower = (entry.key + entry.keysecondary).map { it.lowercase() }.toSet()
            val parsed = extractThinkBlocksAndClean(raw)
                .split(",", "\n")
                .map { it.trim().removePrefix("-").removePrefix("•").trim('"', '\'', ' ') }
                .filter { it.length in 3..32 && it.lowercase() !in existingLower }
                .distinctBy { it.lowercase() }
                .take(6)
            parsed.ifEmpty { deterministicFallback }
        }.recover { deterministicFallback }
    }

    private fun buildDeterministicSynonymKeys(entry: STEntry): List<String> {
        val existingLower = (entry.key + entry.keysecondary).map { it.lowercase() }.toSet()
        val coreName = entry.extractCoreEntityName()
        val cat = entry.detectCategoryTag()
        val candidates = mutableListOf<String>()

        // Inflections & parts of the entity name
        val words = coreName.split(" ", ">", "-").map { it.trim() }.filter { it.length >= 4 }
        words.forEach { w ->
            candidates.add(w.lowercase())
            if (!w.endsWith("s", ignoreCase = true)) {
                candidates.add("${w.lowercase()}s")
            }
            candidates.add("${w.lowercase()}'s")
        }

        // Category-specific natural roleplay synonyms
        when (cat) {
            LoreCategoryTag.NPC -> {
                val first = words.firstOrNull()?.lowercase() ?: "character"
                candidates.addAll(listOf("$first says", "$first looks", "ask $first", "with $first"))
            }
            LoreCategoryTag.LOC -> {
                candidates.addAll(listOf("enter the", "inside the", "travel to", "sector", "grounds"))
            }
            LoreCategoryTag.FAC -> {
                candidates.addAll(listOf("enforcers", "agents", "leadership", "operative", "headquarters"))
            }
            LoreCategoryTag.ITEM -> {
                candidates.addAll(listOf("artifact", "contraband", "inspect", "wield", "activate"))
            }
            LoreCategoryTag.SYS, LoreCategoryTag.LORE -> {
                candidates.addAll(listOf("ritual", "regulation", "protocol", "history", "casting"))
            }
            LoreCategoryTag.STATE, LoreCategoryTag.EVT -> {
                candidates.addAll(listOf("ambush", "patrol", "rumor", "status", "alert"))
            }
        }

        return candidates
            .filter { it.lowercase() !in existingLower }
            .distinctBy { it.lowercase() }
            .take(5)
    }

    /**
     * Feature 3: "Chat History to Delta Lorebook" Updater.
     * Compares a pasted RP Chat Log against the active Lorebook and proposes visual Diff Updates
     * (green `+ additions` and red `- removals`) for existing entries or brand-new entries.
     */
    suspend fun analyzeChatHistoryDelta(
        project: UniverseProject,
        chatLogText: String,
        useMockMode: Boolean
    ): Result<List<DeltaLorebookProposal>> {
        val fallback = buildDeterministicChatDeltas(project, chatLogText)
        if (useMockMode || chatLogText.isBlank()) {
            return Result.success(fallback)
        }
        return runCatching {
            val entriesDigest = project.lorebook.entries.take(20).joinToString("\n") {
                "- [UID #${it.uid}] ${it.comment} | Keys: ${it.key.joinToString(", ")}\n  Content: ${it.content.take(200)}"
            }
            val systemPrompt = "You are the Delta Lorebook Synchronizer for SillyTavern & Lumiverse. Output ONLY a valid JSON array of delta proposals."
            val userPrompt = """
                Compare this recent Roleplay Chat Log against the active Lorebook for '${project.name}':

                ACTIVE LOREBOOK ENTRIES:
                $entriesDigest

                RECENT ROLEPLAY CHAT LOG:
                $chatLogText

                Identify 2 to 4 concrete canon developments from the chat log:
                - Updated facts, injuries, relationships, or state changes for existing entries (`updateType = "UPDATE_EXISTING_ENTRY"`, with `targetEntryUid`).
                - Brand-new improvised NPCs, locations, items, or plot hooks introduced during the chat (`updateType = "CREATE_NEW_ENTRY"`).

                Return a JSON array where each object has:
                {
                  "updateType": "UPDATE_EXISTING_ENTRY" | "CREATE_NEW_ENTRY",
                  "targetEntryUid": 101,
                  "entryTitle": "[NPC] Name — 1. Identity",
                  "categoryTag": "NPC" | "LOC" | "FAC" | "ITEM" | "STATE" | "EVT" | "LORE" | "SYS",
                  "afterContent": "----\n[Entity: ...]\nFull updated content...",
                  "addedLines": ["+ New fact or status from chat log"],
                  "removedLines": ["- Outdated status before chat log"],
                  "suggestedKeys": ["key1", "key2"],
                  "rationale": "Why this update is needed based on the chat"
                }
            """.trimIndent()
            val raw = executeModelCall(
                taskTitle = "Analyzing Chat History for Lorebook Delta Updates",
                systemInstruction = systemPrompt,
                userPrompt = userPrompt,
                firebaseModel = textModel,
                expectJson = true,
                jsonInstructionSuffix = """[{"updateType":"UPDATE_EXISTING_ENTRY","targetEntryUid":101,"entryTitle":"...","categoryTag":"NPC","afterContent":"----\\n...","addedLines":["+ ..."],"removedLines":["- ..."],"suggestedKeys":["..."],"rationale":"..."}]"""
            )
            val arr = extractSafeJsonArray(extractThinkBlocksAndClean(raw))
            val proposals = mutableListOf<DeltaLorebookProposal>()
            val smartNaming = project.forgeConfig.enableSmartNaming
            val namingStyle = project.forgeConfig.namingStyle

            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val typeStr = obj.optString("updateType", "UPDATE_EXISTING_ENTRY").uppercase()
                val updateType = if (typeStr.contains("CREATE")) DeltaUpdateType.CREATE_NEW_ENTRY else DeltaUpdateType.UPDATE_EXISTING_ENTRY
                val uid = obj.optInt("targetEntryUid", -1).takeIf { it >= 0 }
                val existing = project.lorebook.entries.find { it.uid == uid }
                val catCode = obj.optString("categoryTag", "LORE").uppercase()
                val catTag = runCatching { LoreCategoryTag.valueOf(catCode) }.getOrDefault(existing?.detectCategoryTag() ?: LoreCategoryTag.LORE)

                fun toStrList(ja: JSONArray?): List<String> =
                    if (ja == null) emptyList() else (0 until ja.length()).mapNotNull { ja.optString(it).takeIf { s -> s.isNotBlank() } }

                val rawTitle = obj.optString("entryTitle", existing?.comment ?: "[${catTag.code}] Chat Discovery #${i + 1}")
                val tempEntry = STEntry(uid = uid ?: (9000 + i), comment = rawTitle, content = obj.optString("afterContent", ""))
                val formattedTitle = tempEntry.formatTitleWithTaxonomy(smartNaming, namingStyle)

                proposals.add(
                    DeltaLorebookProposal(
                        updateType = if (existing != null) DeltaUpdateType.UPDATE_EXISTING_ENTRY else DeltaUpdateType.CREATE_NEW_ENTRY,
                        targetEntryUid = existing?.uid,
                        entryTitle = formattedTitle,
                        categoryTag = catTag,
                        beforeContent = existing?.content.orEmpty(),
                        afterContent = obj.optString("afterContent", "").let {
                            if (it.trimStart().startsWith("----")) it else "----\n$it"
                        },
                        addedLines = toStrList(obj.optJSONArray("addedLines")),
                        removedLines = toStrList(obj.optJSONArray("removedLines")),
                        suggestedKeys = toStrList(obj.optJSONArray("suggestedKeys")).ifEmpty { existing?.key ?: listOf(tempEntry.extractCoreEntityName()) },
                        rationale = obj.optString("rationale", "Extracted from recent roleplay chat session.")
                    )
                )
            }
            proposals.ifEmpty { fallback }
        }.recover { fallback }
    }

    private fun buildDeterministicChatDeltas(
        project: UniverseProject,
        chatLogText: String
    ): List<DeltaLorebookProposal> {
        val smartNaming = project.forgeConfig.enableSmartNaming
        val namingStyle = project.forgeConfig.namingStyle
        val proposals = mutableListOf<DeltaLorebookProposal>()
        val snippet = chatLogText.trim().lineSequence().firstOrNull { it.isNotBlank() }?.take(110)
            ?: "Recent scene escalation and alliance shift with {{user}}"

        // 1. Propose an update to an existing NPC or primary entry
        val targetEntry = project.lorebook.entries.firstOrNull { !it.isSectionDivider() && it.detectCategoryTag() == LoreCategoryTag.NPC }
            ?: project.lorebook.entries.firstOrNull { !it.isSectionDivider() }

        if (targetEntry != null) {
            val addedFact = "Recent Chat Development: $snippet"
            val updatedContent = "${targetEntry.content.trimEnd()}\nCurrent Scene Status: $addedFact"
            proposals.add(
                DeltaLorebookProposal(
                    updateType = DeltaUpdateType.UPDATE_EXISTING_ENTRY,
                    targetEntryUid = targetEntry.uid,
                    entryTitle = targetEntry.comment,
                    categoryTag = targetEntry.detectCategoryTag(),
                    beforeContent = targetEntry.content,
                    afterContent = updatedContent,
                    addedLines = listOf("+ Current Scene Status: $addedFact"),
                    removedLines = listOf("- Status: Unchanged baseline prior to session"),
                    suggestedKeys = targetEntry.key,
                    rationale = "Updates '${targetEntry.comment}' with the latest relationship/scene state from your chat log."
                )
            )
        }

        // 2. Propose a new improvised entry extracted from the chat log
        val draftNew = STEntry(
            uid = (project.lorebook.entries.maxOfOrNull { it.uid } ?: 100) + 1,
            comment = "[EVT] Session Fallout & Scene Memory",
            key = listOf("last session", "recent truce", "the agreement"),
            content = "----\n[Entity: Session Fallout & Scene Memory (Dynamic Event)]\nOverview: Canonized event from recent roleplay chat.\nSession Record: $snippet\nImpact: Referenced whenever {{user}} recalls recent events or agreements."
        )
        val formattedTitle = draftNew.formatTitleWithTaxonomy(smartNaming, namingStyle)
        proposals.add(
            DeltaLorebookProposal(
                updateType = DeltaUpdateType.CREATE_NEW_ENTRY,
                targetEntryUid = null,
                entryTitle = formattedTitle,
                categoryTag = LoreCategoryTag.EVT,
                beforeContent = "",
                afterContent = draftNew.content,
                addedLines = listOf(
                    "+ [Entity: Session Fallout & Scene Memory (Dynamic Event)]",
                    "+ Session Record: $snippet"
                ),
                removedLines = emptyList(),
                suggestedKeys = draftNew.key,
                rationale = "Canonizes newly improvised events and facts from the pasted chat log into a triggered Lorebook entry."
            )
        )
        return proposals
    }

    /**
     * Feature 4: Character Card "Slim-Down" Extractor.
     * Strips secondary world history, locations, and side-character bloat out of a Character Card's
     * permanent `description` field, converts them into keyword-triggered Lorebook entries, and
     * leaves a clean, slimmed-down ~600-token core character card.
     */
    suspend fun slimDownCharacterCard(
        project: UniverseProject,
        card: CharacterCardV2,
        useMockMode: Boolean
    ): Result<CardSlimDownResult> {
        return runCatching {
            val originalTokens = card.estimateCardTokens()
            val smartNaming = project.forgeConfig.enableSmartNaming
            val namingStyle = project.forgeConfig.namingStyle
            var nextUid = (project.lorebook.entries.maxOfOrNull { it.uid } ?: 100) + 1

            val paragraphs = card.description
                .split(Regex("""\n\s*\n"""))
                .map { it.trim() }
                .filter { it.isNotBlank() }

            val extractedEntries = mutableListOf<STEntry>()
            val coreParagraphs = mutableListOf<String>()

            paragraphs.forEachIndexed { idx, para ->
                val lower = para.lowercase()
                val isWorldBloat = idx > 0 && (
                    lower.contains("history") ||
                        lower.contains("district") ||
                        lower.contains("faction") ||
                        lower.contains("magic system") ||
                        lower.contains("world law") ||
                        lower.contains("academy") ||
                        lower.contains("syndicate") ||
                        para.length > 260
                    )
                if (isWorldBloat) {
                    val cat = when {
                        lower.contains("faction") || lower.contains("syndicate") || lower.contains("order") -> LoreCategoryTag.FAC
                        lower.contains("district") || lower.contains("city") || lower.contains("spire") || lower.contains("hall") -> LoreCategoryTag.LOC
                        lower.contains("law") || lower.contains("rule") -> LoreCategoryTag.SYS
                        else -> LoreCategoryTag.LORE
                    }
                    val topicTitle = para.lineSequence().firstOrNull()
                        ?.removePrefix("-")?.removePrefix("*")?.substringBefore(":")?.trim()?.take(36)
                        ?.ifBlank { "${card.name} — Background Lore #${extractedEntries.size + 1}" }
                        ?: "${card.name} — Background Lore #${extractedEntries.size + 1}"

                    val rawEntry = STEntry(
                        uid = nextUid++,
                        comment = "[${cat.code}] $topicTitle",
                        key = listOf(topicTitle.substringBefore("—").trim(), card.name).filter { it.length >= 3 }.distinct(),
                        keysecondary = listOf(project.name),
                        content = "----\n[Entity: $topicTitle (${cat.label})]\nExtracted from ${card.name}'s Character Card:\n$para",
                        position = 0,
                        order = 55,
                        group = cat.code.lowercase(),
                        preventRecursion = true,
                        excludeGreeting = true
                    )
                    extractedEntries.add(
                        rawEntry.copy(comment = rawEntry.formatTitleWithTaxonomy(smartNaming, namingStyle))
                    )
                } else {
                    coreParagraphs.add(para)
                }
            }

            // If description was a single block or no paragraphs matched heuristics, extract a dedicated World & Backstory Lore entry
            if (extractedEntries.isEmpty()) {
                val rawEntry = STEntry(
                    uid = nextUid++,
                    comment = "[LORE] ${card.name} — Deep Backstory & Faction Ties",
                    key = listOf(card.name, card.factionAffiliation.ifBlank { "backstory" }, "past", "history").filter { it.isNotBlank() }.distinct(),
                    keysecondary = listOf(project.name),
                    content = "----\n[Entity: ${card.name} — Deep Backstory (World Lore)]\nRole: ${card.roleTitle}\nFaction: ${card.factionAffiliation}\nHidden Agenda: ${card.hiddenAgenda}\nContext: ${card.description}",
                    position = 1,
                    order = 60,
                    group = "lore",
                    preventRecursion = true,
                    excludeGreeting = true
                )
                extractedEntries.add(
                    rawEntry.copy(comment = rawEntry.formatTitleWithTaxonomy(smartNaming, namingStyle))
                )
            }

            val slimmedDesc = buildString {
                appendLine("[Core Identity: ${card.name} — ${card.roleTitle}]")
                if (card.factionAffiliation.isNotBlank()) {
                    appendLine("Affiliation: ${card.factionAffiliation}")
                }
                val coreText = coreParagraphs.joinToString("\n\n").take(680)
                appendLine(coreText)
                appendLine("\n(Secondary world history, factions, and deep lore are dynamically injected on-demand from ${extractedEntries.size} linked Lorebook entries.)")
            }.trim()

            val slimmedCard = card.copy(description = slimmedDesc)
            val slimmedTokens = slimmedCard.estimateCardTokens()

            CardSlimDownResult(
                cardId = card.id,
                cardName = card.name,
                originalTokens = originalTokens,
                slimmedTokens = minOf(originalTokens, slimmedTokens),
                slimmedDescription = slimmedDesc,
                extractedEntries = extractedEntries,
                summary = "Extracted ${extractedEntries.size} keyword-triggered Lorebook entries from '${card.name}' and slimmed permanent card description."
            )
        }
    }
}

