package com.nuvio.app.features.streams

import kotlinx.coroutines.CancellationException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CloudStreamFailureRecordingTest {
    @Test
    fun `keeps the first meaningful failure`() {
        val rootCause = IllegalStateException("CloudStream provider adapter was not found: Dex failed")
        assertEquals(rootCause, recordCloudStreamFailure(null, rootCause))
        assertEquals(
            rootCause,
            recordCloudStreamFailure(rootCause, IllegalStateException("No links found")),
        )
    }

    @Test
    fun `a generic failure is replaced by a meaningful one`() {
        val generic = IllegalStateException("CloudStream episode not found")
        val meaningful = IllegalStateException("Network unavailable")

        assertEquals(meaningful, recordCloudStreamFailure(generic, meaningful))
    }

    @Test
    fun `cancellation-derived failures are never stored`() {
        val rootCause = IllegalStateException("Provider crashed")
        assertEquals(
            rootCause,
            recordCloudStreamFailure(rootCause, CancellationException("internal timeout")),
        )
        assertNull(
            recordCloudStreamFailure(null, CancellationException("internal timeout")),
        )
    }

    @Test
    fun `generic failures do not replace each other`() {
        val first = IllegalStateException("CloudStream episode not found")
        val second = IllegalStateException("No links found")

        assertEquals(first, recordCloudStreamFailure(first, second))
    }
}
