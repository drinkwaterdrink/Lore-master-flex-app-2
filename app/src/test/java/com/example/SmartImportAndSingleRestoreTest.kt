package com.example

import com.example.model.CharacterCardV2
import com.example.model.ExportHistoryRecord
import com.example.model.ImportConflictStrategy
import com.example.model.STEntry
import com.example.model.STLorebookRoot
import com.example.model.SmartImportEngine
import com.example.model.UniverseProject
import com.example.model.WorldCheckpointDiff
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartImportAndSingleRestoreTest {
    @Test
    fun smartImportDetectsConflictsAndAppliesKeepBothReplaceAndSkip() {
        val target = UniverseProject(
            id = "w1",
            name = "Base",
            lorebook = STLorebookRoot(
                entries = listOf(
                    STEntry(uid = 1, comment = "Hero", content = "Old hero"),
                    STEntry(uid = 2, comment = "Villain", content = "Old villain"),
                    STEntry(uid = 3, comment = "City", content = "Old city")
                )
            ),
            characterCards = listOf(CharacterCardV2(id = "c1", name = "Iris"))
        )
        val importedBook = STLorebookRoot(
            entries = listOf(
                STEntry(uid = 10, comment = "Hero", content = "New hero"),
                STEntry(uid = 11, comment = "Villain", content = "New villain"),
                STEntry(uid = 12, comment = "City", content = "New city"),
                STEntry(uid = 13, comment = "Harbor", content = "Brand new harbor")
            )
        )
        val importedCard = CharacterCardV2(id = "c1", name = "Iris")

        val preview = SmartImportEngine.analyzeMergeConflicts(target, "pack.json", importedBook, importedCard)
        assertEquals(3, preview.entryConflicts.size)
        assertEquals(1, preview.cleanEntryCount)
        assertTrue(preview.cardConflict != null)

        val merged = SmartImportEngine.applyMerge(
            target = target,
            preview = preview,
            entryStrategies = mapOf(
                0 to ImportConflictStrategy.REPLACE_EXISTING,
                1 to ImportConflictStrategy.SKIP_IMPORTED,
                2 to ImportConflictStrategy.KEEP_BOTH
            ),
            cardStrategy = ImportConflictStrategy.KEEP_BOTH
        )
        assertEquals("New hero", merged.lorebook.entries.single { it.uid == 1 }.content)
        assertEquals("Old villain", merged.lorebook.entries.single { it.uid == 2 }.content)
        assertEquals(2, merged.lorebook.entries.count { it.comment == "City" })
        assertTrue(merged.lorebook.entries.any { it.comment == "Harbor" })
        assertEquals(2, merged.characterCards.size)
        assertEquals(2, merged.characterCards.map { it.id }.distinct().size)
    }

    @Test
    fun exportHistorySerializesAndDeserializesCleanly() {
        val records = listOf(
            ExportHistoryRecord(id = "e1", worldId = "w1", formatLabel = "Lumiverse DTO", fileName = "world.json", sourceRevision = 4L, byteSize = 4096, createdAt = 100L)
        )
        val json = ExportHistoryRecord.serializeListToJson(records)
        val decoded = ExportHistoryRecord.deserializeListFromJson(json)
        assertEquals(1, decoded.size)
        assertEquals("world.json", decoded.single().fileName)
        assertEquals(4L, decoded.single().sourceRevision)
        assertEquals(4096, decoded.single().byteSize)
    }

    @Test
    fun checkpointDiffExposesDeletedAndModifiedEntrySnapshots() {
        val snapshot = UniverseProject(
            lorebook = STLorebookRoot(
                entries = listOf(
                    STEntry(uid = 1, comment = "Kept", content = "Old"),
                    STEntry(uid = 2, comment = "Deleted", content = "Restore me")
                )
            )
        )
        val current = UniverseProject(
            lorebook = STLorebookRoot(
                entries = listOf(
                    STEntry(uid = 1, comment = "Kept", content = "New")
                )
            )
        )
        val diff = WorldCheckpointDiff.compare(current, snapshot)
        assertEquals(listOf(2), diff.removedEntries.map { it.uid })
        assertEquals(listOf(1), diff.modifiedSnapshots.map { it.uid })
        assertEquals("Old", diff.modifiedSnapshots.single().content)
    }
}
