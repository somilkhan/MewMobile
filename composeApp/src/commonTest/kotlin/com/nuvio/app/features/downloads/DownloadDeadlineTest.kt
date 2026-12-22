package com.nuvio.app.features.downloads

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DownloadDeadlineTest {
    @Test
    fun `remaining budget is clamped and never exceeds the budget`() {
        assertEquals(0L, RemainingBudget(0).remainingMs())
        val remaining = RemainingBudget(1_000).remainingMs()
        assertTrue(remaining in 0L..1_000L)
    }

    @Test
    fun `expired budget does not start the next step`() = runTest {
        var ran = false
        assertNull(
            RemainingBudget(0).withRemainingTimeout {
                ran = true
                "unreachable"
            },
        )
        assertFalse(ran)
    }
}
