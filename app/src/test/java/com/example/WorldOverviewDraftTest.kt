package com.example

import com.example.ai.GeminiLoreService
import com.example.model.STEntry
import com.example.model.STLorebookRoot
import com.example.model.UniverseProject
import com.example.model.WorldOverviewApproval
import com.example.model.WorldOverviewExtractor
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WorldOverviewDraftTest {
    private val sampleWorld = UniverseProject(
        id = "overview-world",
        name = "Tideglass Harbor",
        genre = "Maritime Noir",
        description = "",
        revision = 7L,
        lorebook = STLorebookRoot(
            entries = listOf(
                STEntry(
                    uid = 10,
                    comment = "[RULE] Salt Debt Law",
                    key = listOf("salt debt"),
                    content = "----\nEvery harbor contract requires blood-sealed salt."
                ),
                STEntry(
                    uid = 11,
                    comment = "[FACTION] Bellkeepers",
                    key = listOf("bellkeepers"),
                    content = "The Bellkeepers control the floodgates and harbor curfew."
                ),
                STEntry(
                    uid = 12,
                    comment = "Short stub",
                    key = emptyList(),
                    content = "Too short"
                )
            )
        )
    )

    @Test
    fun localExtractorBuildsCitedPillarsAndCoverage() {
        val draft = WorldOverviewExtractor.buildLocalOverview(sampleWorld)
        assertEquals(3, draft.reviewedEntryCount)
        assertEquals(3, draft.totalEntryCount)
        assertTrue(draft.pillars.isNotEmpty())
        assertTrue(draft.pillars.any { it.citations.any { c -> c.entryUid == 10 && c.quote.contains("blood-sealed salt") } })
        assertTrue(draft.unresolvedQuestions.any { it.contains("no trigger keys") })
        assertTrue(draft.unresolvedQuestions.any { it.contains("very short") })
    }

    @Test
    fun applyApprovedNeverTouchesLockedCanonOrEntriesAndIsIdempotent() {
        val worldWithLocked = sampleWorld.copy(
            wizardState = sampleWorld.wizardState.copy(
                lockedCanonEntities = listOf("Locked Name"),
                hardRules = "Keep existing rule"
            )
        )
        val draft = WorldOverviewExtractor.buildLocalOverview(worldWithLocked)
        val firstPillar = draft.pillars.first()
        val approval = WorldOverviewApproval(
            includePremise = true,
            includeTone = false,
            includeHardRules = false,
            approvedPillarIds = setOf(firstPillar.id)
        )

        val updated = checkNotNull(draft.applyApprovedTo(worldWithLocked, approval))
        assertEquals(listOf("Locked Name"), updated.wizardState.lockedCanonEntities)
        assertEquals("Keep existing rule", updated.wizardState.hardRules)
        assertEquals(worldWithLocked.lorebook.entries, updated.lorebook.entries)
        assertEquals(listOf(firstPillar.title), updated.wizardState.storyPillars.map { it.title })

        // Idempotent on retry
        assertNull(draft.applyApprovedTo(updated, approval))
    }

    @Test
    fun parseWorldOverviewAiJsonDropsHallucinatedSourceUids() {
        val local = WorldOverviewExtractor.buildLocalOverview(sampleWorld)
        val parsed = GeminiLoreService.parseWorldOverviewAiJson(
            project = sampleWorld,
            json = JSONObject(
                """
                {
                  "premise": "A harbor governed by salt contracts.",
                  "tone": "Foggy maritime noir",
                  "hardRules": "Salt debt binds every oath.",
                  "pillars": [
                    {
                      "title": "Salt Economy",
                      "content": "Contracts and curfew control trade.",
                      "module": "FOUNDATION",
                      "sourceUids": [10, 9999]
                    }
                  ],
                  "unresolvedQuestions": ["Who founded the Bellkeepers?"]
                }
                """.trimIndent()
            ),
            localFallback = local
        )
        assertEquals("AI-Reconciled Overview", parsed.sourceLabel)
        assertEquals("A harbor governed by salt contracts.", parsed.premise)
        val pillar = parsed.pillars.single()
        assertEquals(listOf(10), pillar.citations.map { it.entryUid })
        assertTrue(pillar.citations.single().quote.contains("blood-sealed salt"))
        assertTrue("Who founded the Bellkeepers?" in parsed.unresolvedQuestions)
    }
}
