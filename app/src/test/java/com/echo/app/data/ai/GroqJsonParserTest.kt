package com.echo.app.data.ai

import com.echo.app.data.room.EchoSeedData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GroqJsonParserTest {

    private val categories = EchoSeedData.starterCategories(1_700_000_000_000L)
    private val nowMs = 1_700_000_000_000L

    @Test
    fun parsesCleanJsonAndMatchesCategory() {
        val raw = """{"category":"Work & study","importance":0.87,"reminderAt":"+60m"}"""
        val parsed = GroqJsonParser.parseMemoryAnalysis(raw, categories, nowMs)

        assertFalse(parsed.isFallback)
        assertEquals("Work & study", parsed.categoryName)
        assertEquals(0.87f, parsed.importance, 0.001f)
        assertEquals(nowMs + 60 * 60_000L, parsed.reminderAtMs)
    }

    @Test
    fun stripsCodeFencesAndLeadingProse() {
        val raw = """
            Here is your classification:
            ```json
            {"category":"Personal","importance":1.8,"reminderAt":null}
            ```
            Hope that helps!
        """.trimIndent()

        val parsed = GroqJsonParser.parseMemoryAnalysis(raw, categories, nowMs)
        assertFalse(parsed.isFallback)
        assertEquals("Personal", parsed.categoryName)
        // Clamped from 1.8 -> 1.0
        assertEquals(1.0f, parsed.importance, 0.001f)
        assertNull(parsed.reminderAtMs)
    }

    @Test
    fun clampsNegativeImportanceAndDropsPastReminder() {
        val pastIso = "2020-01-01T10:00:00Z"
        val raw = """{"category":"Events & tasks","importance":-0.5,"reminderAt":"$pastIso"}"""

        val parsed = GroqJsonParser.parseMemoryAnalysis(raw, categories, nowMs)
        assertEquals("Events & tasks", parsed.categoryName)
        assertEquals(0.0f, parsed.importance, 0.001f)
        assertNull(parsed.reminderAtMs)
    }

    @Test
    fun parsesFutureIsoTimestamp() {
        val raw = """{"category":"Events & tasks","importance":0.9,"reminderAt":"2030-05-01T10:00:00Z"}"""
        val parsed = GroqJsonParser.parseMemoryAnalysis(raw, categories, nowMs)
        assertNotNull(parsed.reminderAtMs)
        assertTrue(parsed.reminderAtMs!! > nowMs)
    }

    @Test
    fun malformedJsonFallsBackSafelyWithoutCrashing() {
        val parsedNull = GroqJsonParser.parseMemoryAnalysis(null, categories, nowMs)
        val parsedGarbage = GroqJsonParser.parseMemoryAnalysis("not json at all {{{", categories, nowMs)

        listOf(parsedNull, parsedGarbage).forEach { parsed ->
            assertTrue(parsed.isFallback)
            assertEquals("Ideas & thoughts", parsed.categoryName)
            assertEquals(0.5f, parsed.importance, 0.001f)
            assertNull(parsed.reminderAtMs)
        }
    }
}
