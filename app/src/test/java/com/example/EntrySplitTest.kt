package com.example

import com.example.data.UniversalExporter
import com.example.domain.ActivationSimulatorEngine
import com.example.model.STEntry
import com.example.model.STLorebookRoot
import com.example.model.UniverseProject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EntrySplitTest {
    @Test
    fun singleParagraphMultiSentenceSplitsWithoutEmptySide() {
        val entry = STEntry(
            uid = 10,
            comment = "Guild Oath",
            key = listOf("guild oath"),
            content = "First rule binds all wardens. Second rule forbids secret pacts! Third rule guards the harbor? Fourth rule seals the vault."
        )
        val preview = UniversalExporter.previewEntrySplit(entry)
        assertNotNull(preview)
        assertEquals("sentences", preview!!.unitKind)
        assertEquals(4, preview.units.size)
        assertTrue(preview.part1Body.isNotBlank())
        assertTrue(preview.part2Body.isNotBlank())

        val split = UniversalExporter.autoSplitOversizedEntry(entry, nextAvailableUid = 11, splitIndex = 2)
        assertEquals(2, split.size)
        assertTrue(split[0].content.contains("First rule"))
        assertTrue(split[1].content.contains("Third rule"))
    }

    @Test
    fun multiParagraphSplitPreservesActivationRulesForBothHosts() {
        val entry = STEntry(
            uid = 20,
            comment = "Arcane Harbor",
            key = listOf("harbor"),
            keysecondary = listOf("dock"),
            selective = true,
            order = 75,
            depth = 3,
            excludeGreeting = true,
            preventRecursion = true,
            content = "Paragraph one describes the seawall.\n\nParagraph two details the lanterns.\n\nParagraph three explains curfew."
        )
        val split = UniversalExporter.autoSplitOversizedEntry(
            entry = entry,
            nextAvailableUid = 21,
            splitIndex = 1,
            part1Title = "Harbor Intro",
            part2Title = "Harbor Details",
            preserveActivationRules = true
        )
        assertEquals(2, split.size)
        assertEquals("Harbor Intro", split[0].comment)
        assertEquals("Harbor Details", split[1].comment)
        assertEquals(entry.key, split[1].key)
        assertEquals(entry.keysecondary, split[1].keysecondary)
        assertEquals(entry.selective, split[1].selective)
        assertEquals(entry.order, split[1].order)
        assertEquals(entry.depth, split[1].depth)
        assertEquals(entry.excludeGreeting, split[1].excludeGreeting)
        assertEquals(entry.preventRecursion, split[1].preventRecursion)

        val project = UniverseProject(lorebook = STLorebookRoot(entries = split))
        val sim = ActivationSimulatorEngine.simulateActivation(project, "Meet at the harbor dock.")
        assertEquals(2, sim.activatedSteps.size)
        val greetingSim = ActivationSimulatorEngine.simulateActivation(project, "Meet at the harbor dock.", isGreetingTurn = true)
        assertTrue(greetingSim.activatedSteps.isEmpty())
    }

    @Test
    fun atomicSingleSentenceReturnsNullAndLeavesEntryIntact() {
        val tiny = STEntry(uid = 30, comment = "One Liner", content = "Just one short sentence.")
        assertNull(UniversalExporter.previewEntrySplit(tiny))
        assertEquals(listOf(tiny), UniversalExporter.autoSplitOversizedEntry(tiny, nextAvailableUid = 31))
    }
}
