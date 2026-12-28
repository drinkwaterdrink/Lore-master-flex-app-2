package com.example.ai

import com.example.model.AiProviderType
import com.example.model.ConnectionProfile

data class ModelCapability(
    val isAlwaysOnThinking: Boolean,
    val defaultMaxOutputTokens: Int,
    val knownContextWindow: Int,
    val recommendedAuditBatchTokens: Int,
    val recommendedForgeBatchSize: Int
)

/**
 * Capability registry for modern 2026 long-context / always-on thinking models
 * so LoreMaster Flex stops clamping 128K-384K output models to 4K/8K/16K caps.
 */
object ModelCapabilityRegistry {

    fun resolve(
        provider: AiProviderType,
        modelId: String,
        reasoningOverride: Boolean? = null
    ): ModelCapability {
        val m = modelId.trim().lowercase()
        val base = when {
            m.contains("kimi-k3.2") || m.contains("kimi-k3") || m.contains("kimi k3") -> ModelCapability(
                isAlwaysOnThinking = true,
                defaultMaxOutputTokens = 131_072,
                knownContextWindow = 1_048_576,
                recommendedAuditBatchTokens = 18_000,
                recommendedForgeBatchSize = 12
            )
            m.contains("glm-5.4") || m.contains("glm-5") || m.contains("glm 5") -> ModelCapability(
                isAlwaysOnThinking = true,
                defaultMaxOutputTokens = 131_072,
                knownContextWindow = 1_048_576,
                recommendedAuditBatchTokens = 18_000,
                recommendedForgeBatchSize = 12
            )
            m.contains("deepseek-v4.1") || m.contains("deepseek-v4") || m.contains("deepseek v4") -> ModelCapability(
                isAlwaysOnThinking = true,
                defaultMaxOutputTokens = 131_072,
                knownContextWindow = 1_048_576,
                recommendedAuditBatchTokens = 18_000,
                recommendedForgeBatchSize = 12
            )
            m.contains("gemini-helium") || m.contains("helium") -> ModelCapability(
                isAlwaysOnThinking = false,
                defaultMaxOutputTokens = 65_536,
                knownContextWindow = 1_048_576,
                recommendedAuditBatchTokens = 18_000,
                recommendedForgeBatchSize = 12
            )
            m.contains("muse-glimmer") || m.contains("glimmer") -> ModelCapability(
                isAlwaysOnThinking = false,
                defaultMaxOutputTokens = 65_536,
                knownContextWindow = 1_048_576,
                recommendedAuditBatchTokens = 18_000,
                recommendedForgeBatchSize = 12
            )
            m.contains("amazon-ergo") || m.contains("ergo-1") || m.contains("ergo 1") -> ModelCapability(
                isAlwaysOnThinking = true,
                defaultMaxOutputTokens = 131_072,
                knownContextWindow = 1_000_000,
                recommendedAuditBatchTokens = 18_000,
                recommendedForgeBatchSize = 12
            )
            m.contains("r1") || m.contains("reason") || m.contains("think") ||
                m.contains("qwq") || m.startsWith("o1") || m.startsWith("o3") || m.startsWith("o4") ||
                m.contains("/o1") || m.contains("/o3") || m.contains("/o4") ||
                provider == AiProviderType.NANOGPT -> ModelCapability(
                isAlwaysOnThinking = true,
                defaultMaxOutputTokens = 65_536,
                knownContextWindow = 128_000,
                recommendedAuditBatchTokens = 15_000,
                recommendedForgeBatchSize = 10
            )
            else -> ModelCapability(
                isAlwaysOnThinking = false,
                defaultMaxOutputTokens = 32_768,
                knownContextWindow = 128_000,
                recommendedAuditBatchTokens = 18_000,
                recommendedForgeBatchSize = 10
            )
        }
        return if (reasoningOverride != null) {
            base.copy(isAlwaysOnThinking = reasoningOverride)
        } else {
            base
        }
    }

    fun effectiveMaxOutputTokens(profile: ConnectionProfile): Int {
        return if (profile.useAutoMaxTokens) {
            val cap = resolve(profile.providerType, profile.modelId, profile.isReasoningOverride)
            maxOf(profile.maxTokens, cap.defaultMaxOutputTokens)
        } else {
            profile.maxTokens.coerceAtLeast(1024)
        }
    }

    /**
     * Normalizes Google AI Studio native REST endpoints by stripping any trailing `/openai`
     * suffix and omits `?key=` from the URL so credentials travel in `x-goog-api-key`.
     */
    fun buildGoogleNativeEndpoint(baseUrl: String, modelId: String): String {
        val raw = baseUrl.trim().trimEnd('/').ifBlank { "https://generativelanguage.googleapis.com/v1beta" }
        val normalized = if (raw.endsWith("/openai", ignoreCase = true)) {
            raw.dropLast("/openai".length).trimEnd('/')
        } else {
            raw
        }
        val cleanModel = modelId.trim().removePrefix("models/")
        return "$normalized/models/$cleanModel:generateContent"
    }
}
