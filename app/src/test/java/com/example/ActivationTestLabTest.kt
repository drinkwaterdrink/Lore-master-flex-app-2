package com.example

import com.example.domain.ActivationSimulatorEngine
import com.example.model.STEntry
import com.example.model.STLorebookRoot
import com.example.model.SavedActivationTestCase
import com.example.model.UniverseProject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ActivationTestLabTest {

    @Test
    fun boundedDrawIsAlwaysNonNegativeAndWithinBounds() {
        val samples = listOf(Long.MIN_VALUE, Int.MIN_VALUE.toLong(), -1L, 0L, 1L, Long.MAX_VALUE)
        samples.forEach { raw ->
            val roll = ActivationSimulatorEngine.boundedDraw(raw, 100)
            assertTrue("Expected 0 <= $roll < 100 for raw=$raw", roll in 0 until 100)
        }
        assertEquals(0, ActivationSimulatorEngine.boundedDraw(-42L, 0))
    }

    @Test
    fun savedActivationTestCaseIsRepeatableAndExplainsBlockedAndMissingAssertions() {
        val scholarship = STEntry(
            uid = 100,
            comment = "Arrival / Scholarship",
            key = listOf("acceptance letter"),
            content = "Scholarship terms for newly admitted students."
        )
        val orientation = STEntry(
            uid = 102,
            comment = "Arrival / Orientation",
            key = listOf("orientation"),
            keysecondary = listOf("hall"),
            selective = true,
            selectiveLogic = 0, // AND_ALL
            content = "Orientation briefing inside the main hall."
        )
        val world = UniverseProject(
            id = "arrival-world",
            name = "Rokudo Fixture",
            lorebook = STLorebookRoot(entries = listOf(scholarship, orientation))
        )

        val coActivation = SavedActivationTestCase(
            id = "case-co",
            name = "Arrival co-activation",
            sampleInput = "She holds her acceptance letter inside the orientation hall.",
            seed = 42L,
            expectedActivatedUids = listOf(100, 102)
        )
        val coResult = coActivation.evaluate(world)
        assertTrue(coResult.passed)
        assertTrue(100 in coResult.trace.sections.map { it.uid })
        assertTrue(102 in coResult.trace.sections.map { it.uid })

        val nearMiss = SavedActivationTestCase(
            id = "case-miss",
            name = "Orientation near miss",
            sampleInput = "She reads her acceptance letter before orientation.",
            seed = 42L,
            expectedActivatedUids = listOf(100),
            expectedBlockedUids = listOf(102)
        )
        val missResult = nearMiss.evaluate(world)
        assertTrue(missResult.passed)
        assertTrue(missResult.trace.excluded.any { it.uid == 102 && it.reason.contains("AND_ALL") })

        val failingCase = SavedActivationTestCase(
            id = "case-fail",
            name = "Expects orientation without hall",
            sampleInput = "She reads her acceptance letter before orientation.",
            seed = 42L,
            expectedActivatedUids = listOf(100, 102)
        )
        val failResult = failingCase.evaluate(world)
        assertFalse(failResult.passed)
        assertEquals(listOf(102), failResult.missingExpectedUids)
        assertTrue(failResult.trace.excluded.any { it.uid == 102 && it.reason.contains("AND_ALL") })

        val roundTripped = SavedActivationTestCase.deserializeListFromJson(
            SavedActivationTestCase.serializeListToJson(listOf(coActivation, nearMiss))
        )
        assertEquals(listOf(coActivation, nearMiss), roundTripped)
    }
}
