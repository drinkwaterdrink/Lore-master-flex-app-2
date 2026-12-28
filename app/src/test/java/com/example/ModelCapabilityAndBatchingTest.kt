package com.example

import com.example.ai.AuditReview
import com.example.ai.ModelCapabilityRegistry
import com.example.data.AssetRepository
import com.example.data.UniversalExporter
import com.example.model.AiProviderType
import com.example.model.ConnectionProfile
import com.example.model.STEntry
import com.example.model.STLorebookRoot
import com.example.model.UniversalExportTarget
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class ModelCapabilityAndBatchingTest {

    @Test
    fun modern2026ModelsAreNotClampedToLegacyCaps() {
        val models = listOf(
            "moonshotai/kimi-k3.2-flash",
            "z-ai/glm-5.4",
            "deepseek/deepseek-v4.1-flash-1214",
            "google/gemini-helium",
            "meta/muse-glimmer-1.5",
            "amazon/ergo-1.0"
        )
        for (model in models) {
            val profile = ConnectionProfile(
                providerType = AiProviderType.OPENROUTER,
                modelId = model,
                maxTokens = 4096,
                useAutoMaxTokens = true
            )
            val effective = ModelCapabilityRegistry.effectiveMaxOutputTokens(profile)
            assertTrue("Expected >= 65536 for $model, got $effective", effective >= 65_536)
        }
        val manual = ConnectionProfile(
            providerType = AiProviderType.OPENROUTER,
            modelId = "z-ai/glm-5.4",
            maxTokens = 12_288,
            useAutoMaxTokens = false
        )
        assertEquals(12_288, ModelCapabilityRegistry.effectiveMaxOutputTokens(manual))
    }

    @Test
    fun googleNativeEndpointStripsOpenAiAndNeverLeaksKey() {
        val e1 = ModelCapabilityRegistry.buildGoogleNativeEndpoint(
            "https://generativelanguage.googleapis.com/v1beta/openai",
            "gemini-helium"
        )
        assertEquals("https://generativelanguage.googleapis.com/v1beta/models/gemini-helium:generateContent", e1)
        assertFalse(e1.contains("key="))

        val e2 = ModelCapabilityRegistry.buildGoogleNativeEndpoint(
            "https://generativelanguage.googleapis.com/v1beta/openai/",
            "models/gemini-2.5-flash"
        )
        assertEquals("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent", e2)
    }

    @Test
    fun batchesAdaptiveSplitsFortyKTokenBookIntoTwoOrThreeBatches() {
        // ~40,000 tokens across 40 entries (~1,000 tokens each = ~4,000 chars each)
        val entries = (1..40).map { id ->
            STEntry(
                uid = id,
                comment = "Entry $id",
                key = listOf("term$id"),
                content = "Lorem ipsum dolor sit amet consectetur adipiscing elit. ".repeat(74)
            )
        }
        val autoBatches = AuditReview.batchesAdaptive(entries, targetTokensPerBatch = 18_000, forcedBatchCount = 0)
        assertTrue("Expected 2..3 auto batches for ~40K tokens, got ${autoBatches.size}", autoBatches.size in 2..3)
        assertEquals(entries, autoBatches.flatten())

        val forcedThree = AuditReview.batchesAdaptive(entries, forcedBatchCount = 3)
        assertEquals(3, forcedThree.size)
        assertEquals(entries, forcedThree.flatten())

        val forcedOne = AuditReview.batchesAdaptive(entries, forcedBatchCount = 1)
        assertEquals(1, forcedOne.size)
        assertEquals(entries, forcedOne.single())

        val forgeSplit = AuditReview.splitIntoBalancedBatches(entries, autoChunkSize = 12, forcedBatchCount = 4)
        assertEquals(4, forgeSplit.size)
        assertTrue(forgeSplit.all { it.size == 10 })
    }

    @Test
    fun universalExporterPreservesUseGroupScoringFalseAndTrue() {
        val book = STLorebookRoot(
            name = "Scoring Test",
            entries = listOf(
                STEntry(uid = 1, comment = "Off", key = listOf("alpha"), content = "Body A", useGroupScoring = false),
                STEntry(uid = 2, comment = "On", key = listOf("beta"), content = "Body B", useGroupScoring = true)
            )
        )
        val result = UniversalExporter.export(book, UniversalExportTarget.LUMIVERSE_WORLDBOOK_DTO)
        val root = JSONObject(result.payloadString)
        val arr = root.getJSONArray("entries")
        assertFalse(arr.getJSONObject(0).getBoolean("use_group_scoring"))
        assertTrue(arr.getJSONObject(1).getBoolean("use_group_scoring"))
    }

    @Test
    fun assetRepositoryRejectsPathTraversalHashes() {
        assertFalse(AssetRepository.isValidContentHash("../../etc/passwd"))
        assertFalse(AssetRepository.isValidContentHash("../secret"))
        assertFalse(AssetRepository.isValidContentHash("not-a-sha256"))
        assertTrue(AssetRepository.isValidContentHash("a".repeat(64)))
    }
}
