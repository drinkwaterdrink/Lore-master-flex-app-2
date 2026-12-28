package com.example

import com.example.model.AiProviderType
import com.example.model.ArchitectContextBuilder
import com.example.model.ArchitectContextScope
import com.example.model.ArchitectPromptSettings
import com.example.model.CharacterCardV2
import com.example.model.ConnectionProfile
import com.example.model.STEntry
import com.example.model.STLorebookRoot
import com.example.model.UniverseProject
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ArchitectContextTest {
    private val entryA = STEntry(uid = 1, comment = "Harbor Law", key = listOf("harbor"), content = "No ship sails after dusk.")
    private val entryB = STEntry(uid = 2, comment = "Bell Tower", key = listOf("bell"), content = "The tower rings at midnight.")
    private val card = CharacterCardV2(id = "c1", name = "Mira", roleTitle = "Pilot", description = "Knows every reef.")
    private val world = UniverseProject(
        id = "w1",
        name = "Saltglass",
        genre = "Noir",
        lorebook = STLorebookRoot(entries = listOf(entryA, entryB)),
        characterCards = listOf(card)
    )
    private val secretKey = "sk-secret-do-not-leak-9999"
    private val profile = ConnectionProfile(
        providerType = AiProviderType.OPENROUTER,
        baseUrl = "https://user:pass@openrouter.ai/api/v1?token=hidden",
        apiKey = secretKey,
        modelId = "test-model"
    )

    @Test
    fun contextPreviewNeverLeaksApiKeyAndReflectsSelectedScope() {
        ArchitectContextScope.entries.forEach { scope ->
            val preview = ArchitectContextBuilder.buildPreview(
                project = world,
                scope = scope,
                activeEntry = entryA,
                activeCard = card,
                selectedEntryUids = setOf(2),
                profile = profile,
                useMockAiMode = false
            )
            val combined = buildString {
                append(preview.hostLabel)
                append(preview.includedItems.joinToString(" "))
                append(preview.omittedNote)
                append(preview.payloadSummary)
            }
            assertFalse("Secret leaked in $scope", combined.contains(secretKey))
            assertFalse("Query token leaked in $scope", preview.hostLabel.contains("token=hidden"))
            assertFalse("Userinfo leaked in $scope", preview.hostLabel.contains("user:pass"))
        }

        val entryPreview = ArchitectContextBuilder.buildPreview(
            world, ArchitectContextScope.CURRENT_ENTRY, entryA, card, emptySet(), profile, useMockAiMode = false
        )
        assertTrue(entryPreview.includedItems.any { it.contains("Harbor Law") })
        assertTrue(entryPreview.omittedNote.contains("1 other"))

        val selectedPreview = ArchitectContextBuilder.buildPreview(
            world, ArchitectContextScope.SELECTED_ENTRIES, entryA, card, setOf(2), profile, useMockAiMode = true
        )
        assertTrue(selectedPreview.isMockMode)
        assertTrue(selectedPreview.includedItems.any { it.contains("Bell Tower") })
    }

    @Test
    fun askWhyPromptRequestsQuotedEvidenceAndCompetingInterpretations() {
        val prompt = ArchitectContextBuilder.buildAskWhyPrompt("Why did Mira abandon the courier?", card, entryA)
        assertTrue(prompt.contains("Mira"))
        assertTrue(prompt.contains("Harbor Law"))
        assertTrue(prompt.contains("Quote verbatim"))
        assertTrue(prompt.contains("established canon"))
        assertTrue(prompt.contains("two competing plausible interpretations"))
    }

    @Test
    fun reasoningFontSizeMatchesAgentTextSizeByDefault() {
        val defaults = ArchitectPromptSettings()
        assertTrue(kotlin.math.abs(defaults.reasoningFontSizeScale - defaults.fontSizeScale) < 0.001f)
        assertTrue(defaults.startReasoningCollapsed)
        assertTrue(defaults.autoFollowReasoning)
        assertTrue(defaults.keepScreenAwakeDuringAi)
        assertTrue(defaults.customQuickPrompts.isEmpty())
    }

    @Test
    fun buildArchitectScopedContextRespectsScopeAndUsesEnabledGenerators() {
        val worldWithGen = world.copy(
            forgeConfig = world.forgeConfig.copy(
                enabledProcedural = setOf(com.example.model.ProceduralSystemType.WEATHER),
                enabledGenerators = setOf(com.example.model.ProceduralSystemType.RUMORS)
            )
        )
        val idxCtx = com.example.ai.GeminiLoreService.buildArchitectScopedContext(
            worldWithGen, entryA, card, ArchitectContextScope.WORLD_INDEX, listOf(entryB)
        )
        assertFalse(idxCtx.contains("No ship sails after dusk."))
        assertFalse(idxCtx.contains("Knows every reef."))
        assertTrue(idxCtx.contains("RUMORS"))
        assertFalse(idxCtx.contains("Procedural Systems: WEATHER"))

        val entryCtx = com.example.ai.GeminiLoreService.buildArchitectScopedContext(
            worldWithGen, entryA, card, ArchitectContextScope.CURRENT_ENTRY, listOf(entryB)
        )
        assertTrue(entryCtx.contains("No ship sails after dusk."))
        assertFalse(entryCtx.contains("Knows every reef."))

        val cardCtx = com.example.ai.GeminiLoreService.buildArchitectScopedContext(
            worldWithGen, entryA, card, ArchitectContextScope.CURRENT_CARD, listOf(entryB)
        )
        assertFalse(cardCtx.contains("No ship sails after dusk."))
        assertTrue(cardCtx.contains("Knows every reef."))

        val selCtx = com.example.ai.GeminiLoreService.buildArchitectScopedContext(
            worldWithGen, entryA, card, ArchitectContextScope.SELECTED_ENTRIES, listOf(entryB)
        )
        assertFalse(selCtx.contains("No ship sails after dusk."))
        assertTrue(selCtx.contains("The tower rings at midnight."))
    }

    @Test
    fun httpRetryHelpersClassifyTransientCodesAndParseRetryAfter() {
        assertTrue(com.example.ai.GeminiLoreService.shouldRetryHttpCode(429))
        assertTrue(com.example.ai.GeminiLoreService.shouldRetryHttpCode(502))
        assertTrue(com.example.ai.GeminiLoreService.shouldRetryHttpCode(503))
        assertTrue(com.example.ai.GeminiLoreService.shouldRetryHttpCode(504))
        assertFalse(com.example.ai.GeminiLoreService.shouldRetryHttpCode(400))
        assertFalse(com.example.ai.GeminiLoreService.shouldRetryHttpCode(401))
        assertFalse(com.example.ai.GeminiLoreService.shouldRetryHttpCode(404))
        assertTrue(com.example.ai.GeminiLoreService.parseRetryAfterMs("3") == 3_000L)
        assertTrue(com.example.ai.GeminiLoreService.parseRetryAfterMs("999") == 15_000L)
        assertTrue(com.example.ai.GeminiLoreService.parseRetryAfterMs("bad") == null)
    }
}
