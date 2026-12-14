package com.nuvio.app.core.logging

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class InAppLoggerTest {

    @Test
    fun appendPublishesEntriesLinesAndDump() {
        InAppLogger.clear()
        InAppLogger.info("App/Test", "first")
        InAppLogger.warn("App/Test", "second")

        val entries = InAppLogger.entries.value
        assertEquals(2, entries.size)
        assertEquals("first", entries[0].message)
        assertEquals(InAppLogLevel.Warn, entries[1].level)
        assertEquals(entries.map { it.line }, InAppLogger.lines.value)
        assertTrue(InAppLogger.dump().contains("first"))
        assertTrue(InAppLogger.dump().contains("second"))
    }

    @Test
    fun appendDropsOldestBeyondCapAndClearEmpties() {
        InAppLogger.clear()
        repeat(InAppLogger.maxRetainedEntries + 5) { index ->
            InAppLogger.debug("App/Test", "entry-$index")
        }

        val entries = InAppLogger.entries.value
        assertEquals(InAppLogger.maxRetainedEntries, entries.size)
        assertEquals("entry-5", entries.first().message)
        assertEquals("entry-${InAppLogger.maxRetainedEntries + 4}", entries.last().message)
        assertEquals(entries.size, InAppLogger.lines.value.size)

        InAppLogger.clear()
        assertTrue(InAppLogger.entries.value.isEmpty())
        assertTrue(InAppLogger.lines.value.isEmpty())
        assertEquals("", InAppLogger.dump())
    }
}
