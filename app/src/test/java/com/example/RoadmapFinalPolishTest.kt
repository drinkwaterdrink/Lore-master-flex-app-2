package com.example

import com.example.data.LorebookAndCardCodec
import com.example.data.UniversalExporter
import com.example.model.CharacterCardV2
import com.example.model.STEntry
import com.example.model.STLorebookRoot
import com.example.model.UniversalExportTarget
import com.example.model.UniverseProject
import com.example.model.WorldCheckpoint
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RoadmapFinalPolishTest {
    @Test
    fun codecPreservesAlternateGreetingNamesAlignedWithIndices() {
        val card = CharacterCardV2(
            id = "c1",
            name = "Mireille",
            alternateGreetings = listOf("First alt", "Second alt", "Third alt"),
            alternateGreetingNames = listOf("Harbor Dusk", "", "Storm Watch")
        )
        val project = UniverseProject(id = "w1", name = "Test", characterCards = listOf(card))
        val restored = LorebookAndCardCodec.deserializeProject(LorebookAndCardCodec.serializeProject(project))
        assertEquals(listOf("Harbor Dusk", "", "Storm Watch"), restored.characterCards.single().alternateGreetingNames)
    }

    @Test
    fun portableBackupIncludesOrOmitsCheckpointsExplicitly() {
        val project = UniverseProject(id = "w1", name = "Backup World")
        val cp = WorldCheckpoint(
            id = "cp-1", worldId = "w1", label = "Before edit", revision = 2L,
            entryCount = 1, cardCount = 0, timelineCount = 0, snapshotJson = """{"id":"w1"}"""
        )

        val withoutCp = JSONObject(LorebookAndCardCodec.exportPortableBackupJson(project, listOf(cp), includeCheckpoints = false))
        assertFalse(withoutCp.getBoolean("includesCheckpoints"))
        assertFalse(withoutCp.has("checkpoints"))

        val withCp = JSONObject(LorebookAndCardCodec.exportPortableBackupJson(project, listOf(cp), includeCheckpoints = true))
        assertTrue(withCp.getBoolean("includesCheckpoints"))
        assertEquals(1, withCp.getJSONArray("checkpoints").length())
        assertEquals("Before edit", withCp.getJSONArray("checkpoints").getJSONObject(0).getString("label"))
    }

    @Test
    fun stagedBatchExportBuildsReadyItemsForMultipleTargets() {
        val book = STLorebookRoot(
            name = "Harbor",
            entries = listOf(STEntry(uid = 1, comment = "Wharf", key = listOf("wharf"), content = "Stone pier."))
        )
        val targets = listOf(
            UniversalExportTarget.LUMIVERSE_WORLDBOOK_DTO,
            UniversalExportTarget.SILLYTAVERN_V2_DICT,
            UniversalExportTarget.LUMIVERSE_DATABANK_MD
        )
        val results = targets.map { UniversalExporter.export(book, it) }
        assertEquals(3, results.size)
        assertTrue(results.all { it.payloadString.isNotBlank() && it.fileName.isNotBlank() })
    }
}
