package com.nuvio.app.features.streams

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class RunCatchingUnlessCallerCancelledTest {

    @Test
    fun successAndOrdinaryFailureAreWrapped() = runTest {
        assertEquals(1, runCatchingUnlessCallerCancelled { 1 }.getOrThrow())

        val failure = runCatchingUnlessCallerCancelled<Unit> { throw IllegalStateException("boom") }
        assertTrue(failure.isFailure)
        assertEquals("boom", failure.exceptionOrNull()?.message)
    }

    @Test
    fun internalTimeoutIsFailureNotCancellation() = runTest {
        val result = runCatchingUnlessCallerCancelled {
            withTimeout(50) {
                delay(10_000)
                Unit
            }
        }

        assertTrue(result.isFailure)
        assertIs<TimeoutCancellationException>(result.exceptionOrNull())
    }

    @Test
    fun callerCancellationPropagates() = runTest {
        // Discriminating check: a cancelled async still completes with CE
        // under bare runCatching, so await-throws cannot tell the helpers
        // apart. Record whether the helper RETURNED a Result instead:
        // under correct propagation no Result is recorded; if the helper
        // swallowed the cancellation into a failure, the flag would be set.
        var returnedResult = false
        val job = async {
            val result = runCatchingUnlessCallerCancelled {
                delay(10_000)
                Unit
            }
            returnedResult = true
            result
        }
        job.cancel()
        job.join()

        assertFalse(returnedResult)
        assertTrue(job.isCancelled)
    }

    @Test
    fun plainCancellationWhileCallerActiveIsFailure() = runTest {
        // Pins ensureActive() semantics (not just catching
        // TimeoutCancellationException): any CancellationException raised
        // while the caller is still active becomes an ordinary failure.
        val result = runCatchingUnlessCallerCancelled<Unit> {
            throw CancellationException("plain")
        }

        assertTrue(result.isFailure)
        val error = result.exceptionOrNull()
        assertIs<CancellationException>(error)
        assertFalse(error is TimeoutCancellationException)
        assertEquals("plain", error.message)
    }
}
