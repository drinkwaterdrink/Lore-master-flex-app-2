package com.example

import com.example.model.CanonTimelineEngine
import com.example.model.STEntry
import com.example.model.TimelineEventKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TimelineSuggestAndSampleTest {
    private val entries = listOf(
        STEntry(uid = 101, comment = "[RULE] Harbor Curfew", key = listOf("curfew"), content = "Curfew."),
        STEntry(uid = 102, comment = "[NPC] Captain Mireille", key = listOf("mireille"), content = "Captain.")
    )

    @Test
    fun extractDeterministicTimelineCandidatesClassifiesBeliefFactThreadAndLinksEntries() {
        val transcript = """
            - Mireille suspects a forged seal circulated near the wharf.
            - The watch reveals the curfew bell was sabotaged secretly.
            - Mireille promises to meet again before dawn?
            - The boat tied up at the pier.
        """.trimIndent()
        val results = CanonTimelineEngine.extractDeterministicTimelineCandidates(
            transcript = transcript,
            sourceTurnRef = "Turn 9",
            entries = entries,
            nextOrder = 4
        )
        assertEquals(4, results.size)
        assertEquals(TimelineEventKind.BELIEF, results[0].kind)
        assertEquals(TimelineEventKind.FACT, results[1].kind)
        assertEquals(TimelineEventKind.THREAD, results[2].kind)
        assertEquals(TimelineEventKind.EVENT, results[3].kind)
        assertTrue(results[0].involvedEntryUids.contains(102))
        assertTrue(results[1].involvedEntryUids.contains(101))
        assertEquals(4, results[0].sequenceOrder)
    }

    @Test
    fun parseTimelineSuggestionsJsonHandlesFencedJsonAndFiltersUnknownUids() {
        val raw = """
            ```json
            {"events":[{"title":"Bell Sabotage","summary":"Curfew bell cracked","kind":"FACT","storyTimeLabel":"Night 2","involvedEntryUids":[101,9999]}]}
            ```
        """.trimIndent()
        val parsed = CanonTimelineEngine.parseTimelineSuggestionsJson(raw, "Turn 12", entries, nextOrder = 1)
        assertEquals(1, parsed.size)
        assertEquals("Bell Sabotage", parsed.single().title)
        assertEquals(TimelineEventKind.FACT, parsed.single().kind)
        assertEquals(listOf(101), parsed.single().involvedEntryUids)
        assertEquals("Night 2", parsed.single().storyTimeLabel)
        assertTrue(parsed.single().isInferred)
    }
}
