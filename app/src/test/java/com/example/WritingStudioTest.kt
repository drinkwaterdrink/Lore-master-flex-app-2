package com.example

import com.example.ai.GeminiLoreService
import com.example.model.WritingStudioEngine
import com.example.model.WritingStudioPass
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WritingStudioTest {
    @Test
    fun selectionEditAppliesOnlyWhenRangeAndOriginalTextStillMatch() {
        val original = "The harbor bell tolls at dusk for {{char}}."
        val edit = checkNotNull(
            WritingStudioEngine.buildEditProposal(
                worldId = "w1",
                baseRevision = 3L,
                entryUid = 10,
                pass = WritingStudioPass.SHORTEN,
                customInstruction = "",
                fullContent = original,
                rangeStart = 0,
                rangeEnd = original.length,
                proposedText = "The harbor bell tolls for {{char}} at dusk.",
                changeSummary = "Tightened phrasing"
            )
        )
        assertTrue(edit.preservedMacros)
        assertEquals(
            "The harbor bell tolls for {{char}} at dusk.",
            WritingStudioEngine.applySelectionIfUnchanged(original, edit)
        )
        // Modified content must be rejected rather than silently overwritten.
        assertNull(WritingStudioEngine.applySelectionIfUnchanged("Edited: $original", edit))
    }

    @Test
    fun macroProtectionDetectsDroppedMacrosAndPassesWhenPreserved() {
        val original = "When {{user}} meets {{char}}, hide <wi-exclude>secret note</wi-exclude>."
        val dropped = checkNotNull(
            WritingStudioEngine.buildEditProposal(
                worldId = "w1",
                baseRevision = 3L,
                entryUid = 11,
                pass = WritingStudioPass.CLARITY,
                customInstruction = "",
                fullContent = original,
                rangeStart = 0,
                rangeEnd = original.length,
                proposedText = "When {{user}} arrives, hide the secret note.",
                changeSummary = "Clarified sentence"
            )
        )
        assertFalse(dropped.preservedMacros)
        assertTrue("{{char}}" in dropped.missingMacros)
        assertTrue("<wi-exclude>" in dropped.missingMacros)
        assertTrue("</wi-exclude>" in dropped.missingMacros)
    }

    @Test
    fun parseWritingStudioJsonReadsRevisedTextAndSummary() {
        val (revised, summary) = GeminiLoreService.parseWritingStudioJson(
            JSONObject("""{"revisedText":"  Clean line.  ","summary":" Fixed comma. "}""")
        )
        assertEquals("Clean line.", revised)
        assertEquals("Fixed comma.", summary)
    }
}
