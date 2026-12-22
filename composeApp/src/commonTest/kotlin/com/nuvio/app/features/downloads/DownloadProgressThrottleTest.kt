package com.nuvio.app.features.downloads

import kotlin.math.ceil
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DownloadProgressThrottleTest {

    @Test
    fun manyChunksPublishAtMostOncePerIntervalAndKeepTheFinalValues() {
        val throttle = DownloadProgressThrottle(minIntervalMs = 250L)
        // A 2 GB total keeps 1% far above what 250 ms of 64 KB chunks accumulates,
        // so this exercises the time throttle rather than the 1% bypass.
        val total = 2_000_000_000L
        val chunk = 64L * 1024L
        val chunkIntervalMs = 10L
        val chunks = 500
        var now = 1_000L
        var downloaded = 0L
        val published = mutableListOf<DownloadProgressSample>()

        repeat(chunks) {
            downloaded += chunk
            throttle.onProgress(downloaded, total, now)?.let(published::add)
            now += chunkIntervalMs
        }

        val elapsedMs = chunks * chunkIntervalMs
        val budget = ceil(elapsedMs.toDouble() / 250.0).toInt() + 1
        assertTrue(published.size <= budget, "published ${published.size}, budget $budget")
        assertTrue(published.zipWithNext().all { (a, b) -> b.downloadedBytes > a.downloadedBytes })

        val finalSample = throttle.flush(now)
        assertEquals(downloaded, finalSample?.downloadedBytes)
        assertEquals(total, finalSample?.totalBytes)
        assertNull(throttle.flush(now + 1_000L))
    }

    @Test
    fun onePercentAdvanceBypassesTheTimeThrottle() {
        val throttle = DownloadProgressThrottle(minIntervalMs = 250L)
        var now = 0L
        val published = mutableListOf<DownloadProgressSample>()
        listOf(10_000L, 20_000L, 30_000L).forEach { downloaded ->
            throttle.onProgress(downloaded, 100_000L, now)?.let(published::add)
            now += 10L
        }

        assertEquals(listOf(10_000L, 20_000L, 30_000L), published.map { it.downloadedBytes })
    }

    @Test
    fun tinyChangesAreCoalescedUntilTheIntervalElapses() {
        val throttle = DownloadProgressThrottle(minIntervalMs = 250L)
        val first = throttle.onProgress(100, 1_000_000L, nowMillis = 0L)
        val second = throttle.onProgress(200, 1_000_000L, nowMillis = 10L)
        val third = throttle.onProgress(300, 1_000_000L, nowMillis = 260L)

        assertEquals(100L, first?.downloadedBytes)
        assertNull(second)
        assertEquals(300L, third?.downloadedBytes)
    }

    @Test
    fun repeatedIdenticalSamplesAreNotPublishedTwice() {
        val throttle = DownloadProgressThrottle(minIntervalMs = 0L)
        val first = throttle.onProgress(500, 1_000L, nowMillis = 0L)
        val duplicate = throttle.onProgress(500, 1_000L, nowMillis = 500L)

        assertEquals(500L, first?.downloadedBytes)
        assertNull(duplicate)
        assertNull(throttle.flush(1_000L))
    }
}
