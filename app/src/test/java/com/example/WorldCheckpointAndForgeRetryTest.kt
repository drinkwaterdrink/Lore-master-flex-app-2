package com.example

import com.example.data.LorebookAndCardCodec
import com.example.data.WorldCheckpointStore
import com.example.model.BlueprintEntryPlan
import com.example.model.CharacterCardV2
import com.example.model.EntryTemplateType
import com.example.model.ForgeBlueprint
import com.example.model.ForgeModule
import com.example.model.STEntry
import com.example.model.STLorebookRoot
import com.example.model.UniverseProject
import com.example.model.WorldCheckpoint
import com.example.model.WorldCheckpointDiff
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

class WorldCheckpointAndForgeRetryTest {
    @Test
    fun worldCheckpointDiffDetectsAddedRemovedAndModifiedEntries() {
        val snapEntries = listOf(
            STEntry(uid = 1, comment = "Alpha", content = "Old body"),
            STEntry(uid = 2, comment = "Beta", content = "Removed soon")
        )
        val curEntries = listOf(
            STEntry(uid = 1, comment = "Alpha", content = "Updated body"),
            STEntry(uid = 3, comment = "Gamma", content = "Brand new")
        )
        val snapshot = UniverseProject(
            id = "w1",
            name = "World",
            lorebook = STLorebookRoot(entries = snapEntries)
        )
        val current = UniverseProject(
            id = "w1",
            name = "World",
            lorebook = STLorebookRoot(entries = curEntries),
            characterCards = listOf(CharacterCardV2(id = "c1", name = "Iris"))
        )

        val diff = WorldCheckpointDiff.compare(current, snapshot)
        assertTrue(diff.hasChanges)
        assertEquals(listOf("#3 Gamma"), diff.addedEntryTitles)
        assertEquals(listOf("#2 Beta"), diff.removedEntryTitles)
        assertEquals(listOf("#1 Alpha"), diff.modifiedEntryTitles)
        assertEquals(1, diff.cardDelta)
        assertEquals(0, diff.timelineDelta)
    }

    @Test
    fun worldCheckpointStorePersistsPrunesAndIsolatesWorlds() {
        val dir = Files.createTempDirectory("lm_cp_test").toFile()
        try {
            val store = WorldCheckpointStore(dir)
            val cp1 = WorldCheckpoint(
                id = "cp1", worldId = "world-a", label = "First", revision = 1,
                entryCount = 2, cardCount = 0, timelineCount = 0, createdAt = 100L, snapshotJson = """{"id":"world-a"}"""
            )
            val cp2 = WorldCheckpoint(
                id = "cp2", worldId = "world-a", label = "Second", revision = 2,
                entryCount = 3, cardCount = 0, timelineCount = 0, createdAt = 200L, snapshotJson = """{"id":"world-a"}"""
            )
            val cp3 = WorldCheckpoint(
                id = "cp3", worldId = "world-a", label = "Third", revision = 3,
                entryCount = 4, cardCount = 0, timelineCount = 0, createdAt = 300L, snapshotJson = """{"id":"world-a"}"""
            )
            val cpOther = WorldCheckpoint(
                id = "cp-other", worldId = "world-b", label = "Other World", revision = 1,
                entryCount = 1, cardCount = 0, timelineCount = 0, createdAt = 150L, snapshotJson = """{"id":"world-b"}"""
            )

            store.saveCheckpoint(cp1, maxRetention = 2)
            store.saveCheckpoint(cp2, maxRetention = 2)
            store.saveCheckpoint(cp3, maxRetention = 2)
            store.saveCheckpoint(cpOther, maxRetention = 2)

            val worldA = store.listForWorld("world-a")
            assertEquals(listOf("cp3", "cp2"), worldA.map { it.id })
            assertEquals(listOf("cp-other"), store.listForWorld("world-b").map { it.id })

            store.deleteCheckpoint("world-a", "cp3")
            assertEquals(listOf("cp2"), store.listForWorld("world-a").map { it.id })

            store.deleteAllForWorld("world-a")
            assertTrue(store.listForWorld("world-a").isEmpty())
            assertEquals(1, store.listForWorld("world-b").size)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun codecPreservesBlueprintLastErrorAndDefaultsLegacyJson() {
        val plan = BlueprintEntryPlan(
            id = "p1",
            title = "Iron Dock",
            module = ForgeModule.LOCATIONS,
            templateType = EntryTemplateType.LOCATION,
            primaryKeys = listOf("iron dock"),
            secondaryKeys = emptyList(),
            shouldMentionEntities = emptyList(),
            briefDirective = "Dockyard rules.",
            forgedContent = "",
            isForged = false,
            lastError = "Timeout waiting for provider"
        )
        val project = UniverseProject(
            id = "forge-w",
            name = "Forge World",
            activeBlueprint = ForgeBlueprint(universeTitle = "Forge World", plannedEntries = listOf(plan))
        )

        val roundTripped = LorebookAndCardCodec.deserializeProject(LorebookAndCardCodec.serializeProject(project))
        val restoredPlan = roundTripped.activeBlueprint!!.plannedEntries.single()
        assertEquals("Timeout waiting for provider", restoredPlan.lastError)

        val cleanPlan = plan.copy(lastError = null, isForged = true, forgedContent = "Done")
        val cleanRoundTripped = LorebookAndCardCodec.deserializeProject(
            LorebookAndCardCodec.serializeProject(project.copy(activeBlueprint = project.activeBlueprint!!.copy(plannedEntries = listOf(cleanPlan))))
        )
        assertNull(cleanRoundTripped.activeBlueprint!!.plannedEntries.single().lastError)
    }
}
