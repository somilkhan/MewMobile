package com.nuvio.app.features.streams

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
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
        val deferred = async {
            runCatchingUnlessCallerCancelled {
                delay(10_000)
                Unit
            }
        }
        deferred.cancel()

        assertFailsWith<CancellationException> { deferred.await() }
    }
}
