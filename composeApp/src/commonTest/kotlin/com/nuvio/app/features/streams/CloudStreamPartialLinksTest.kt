package com.nuvio.app.features.streams

import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CloudStreamPartialLinksTest {

    /**
     * Regression: CineStream emitted 21 links but loadLinks only returned at its 120s
     * stage timeout, holding auto-play on "Finding stream source". Links must be
     * published shortly after they arrive, long before the provider call returns.
     */
    @Test
    fun publishesCollectedLinksBeforeSlowLoadLinksReturns() = runTest {
        val published = mutableListOf<Pair<Long, List<String>>>()
        val result = loadWithPartialPublishing(
            graceMs = 3_000L,
            throttleMs = 2_000L,
            publish = { snapshot -> published += testScheduler.currentTime to snapshot },
        ) { onProgress ->
            delay(5_000L)
            onProgress(listOf("a"))
            delay(500L)
            onProgress(listOf("a", "b"))
            // The slowest extractor keeps the provider running until its stage timeout.
            delay(114_500L)
            listOf("a", "b", "c")
        }

        assertEquals(listOf("a", "b", "c"), result)
        assertTrue(published.isNotEmpty(), "partial links must be published before loadLinks returns")
        val (firstAt, firstSnapshot) = published.first()
        // First link at 5s plus the 3s grace window: both links of the first burst.
        assertEquals(8_000L, firstAt)
        assertEquals(listOf("a", "b"), firstSnapshot)
        assertTrue(published.all { (at, _) -> at < 120_000L })
    }

    @Test
    fun fastProviderPublishesNothingPartial() = runTest {
        val published = mutableListOf<List<String>>()
        val result = loadWithPartialPublishing(
            graceMs = 3_000L,
            throttleMs = 2_000L,
            publish = { snapshot -> published.add(snapshot) },
        ) { onProgress ->
            onProgress(listOf("a"))
            delay(1_000L)
            listOf("a", "b")
        }
        assertEquals(listOf("a", "b"), result)
        // The final result (published by the caller) supersedes partials inside the grace window.
        assertTrue(published.isEmpty())
    }

    @Test
    fun laterLinksArePublishedThrottledAndOnlyWhenGrown() = runTest {
        val published = mutableListOf<Pair<Long, Int>>()
        loadWithPartialPublishing(
            graceMs = 3_000L,
            throttleMs = 2_000L,
            publish = { snapshot -> published += testScheduler.currentTime to snapshot.size },
        ) { onProgress ->
            onProgress(listOf(1))
            delay(4_000L)
            onProgress(listOf(1, 2))
            onProgress(listOf(1, 2, 3))
            delay(10_000L)
            listOf(1, 2, 3)
        }
        assertEquals(listOf(3_000L to 1, 6_000L to 3), published)
    }

    @Test
    fun noLinksMeansNoPartialPublish() = runTest {
        var publishes = 0
        val result = loadWithPartialPublishing<String>(
            publish = { publishes++ },
        ) { _ ->
            delay(120_000L)
            emptyList()
        }
        assertTrue(result.isEmpty())
        assertEquals(0, publishes)
    }
}
