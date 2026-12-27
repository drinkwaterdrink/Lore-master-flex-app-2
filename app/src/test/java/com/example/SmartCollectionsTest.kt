package com.example

import com.example.model.LorebookSortOption
import com.example.model.LorebookStatusFilter
import com.example.model.STEntry
import com.example.model.SavedCodexSearch
import com.example.model.SmartCollectionKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartCollectionsTest {
    @Test
    fun smartCollectionsMatchExpectedEntriesAndIgnoreDisabledAndDividers() {
        val noKeys = STEntry(uid = 1, comment = "No Keys", key = emptyList(), content = "Some content that is long enough to not be a stub.")
        val oversized = STEntry(uid = 2, comment = "Huge", key = listOf("huge"), content = "word ".repeat(600))
        val stub = STEntry(uid = 3, comment = "Stub", key = listOf("stub"), content = "Short", folder = "LORE")
        val disabled = STEntry(uid = 4, comment = "Disabled", key = emptyList(), content = "Hi", disable = true)
        val divider = STEntry(uid = 5, comment = "=== SECTION ===", key = emptyList(), content = "")
        val entries = listOf(noKeys, oversized, stub, disabled, divider)

        assertEquals(1, SmartCollectionKind.MISSING_TRIGGERS.countIn(entries))
        assertTrue(SmartCollectionKind.MISSING_TRIGGERS.matches(noKeys))
        assertFalse(SmartCollectionKind.MISSING_TRIGGERS.matches(disabled))
        assertFalse(SmartCollectionKind.MISSING_TRIGGERS.matches(divider))

        assertEquals(1, SmartCollectionKind.OVERSIZED.countIn(entries))
        assertEquals(1, SmartCollectionKind.THIN_STUBS.countIn(entries))
        assertEquals(1, SmartCollectionKind.HAS_AUDIT_ISSUES.countIn(entries, flaggedUids = setOf(2, 4)))
        assertEquals(2, SmartCollectionKind.UNFOLDERED.countIn(entries)) // noKeys + oversized
    }

    @Test
    fun savedCodexSearchJsonRoundTripsCleanly() {
        val original = listOf(
            SavedCodexSearch(
                id = "s1",
                name = "Needs Triggers",
                query = "arrival",
                statusFilter = LorebookStatusFilter.KEYWORD_ONLY,
                sortOption = LorebookSortOption.TITLE_ASC,
                smartCollection = SmartCollectionKind.MISSING_TRIGGERS
            ),
            SavedCodexSearch(
                id = "s2",
                name = "All Enabled",
                statusFilter = LorebookStatusFilter.ENABLED_ONLY
            )
        )
        val restored = SavedCodexSearch.deserializeListFromJson(SavedCodexSearch.serializeListToJson(original))
        assertEquals(original, restored)
    }
}
