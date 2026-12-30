package com.nuvio.app.features.search

import kotlin.test.Test
import kotlin.test.assertEquals

/** SR-00: rows already shown never move when a slower source arrives. */
class MewSearchStableOrderTest {
    private data class Row(val key: String, val items: Int = 1)

    /** Mirrors SearchRepository: every emission is sorted by source index. */
    private fun upstreamEmission(arrived: Set<Int>): List<Row> =
        (0..3).filter { it in arrived }.map { Row("source-$it") }

    @Test
    fun lateLowIndexSourceAppendsBelowShownRows() {
        val tracker = MewStableOrderTracker()
        // Sources 2 and 3 answer first, then 0, then 1.
        assertEquals(listOf("source-2", "source-3"), tracker.order(upstreamEmission(setOf(2, 3))) { it.key }.map { it.key })
        assertEquals(
            listOf("source-2", "source-3", "source-0"),
            tracker.order(upstreamEmission(setOf(0, 2, 3))) { it.key }.map { it.key },
        )
        assertEquals(
            listOf("source-2", "source-3", "source-0", "source-1"),
            tracker.order(upstreamEmission(setOf(0, 1, 2, 3))) { it.key }.map { it.key },
        )
    }

    @Test
    fun lateArrivalsInSameBatchKeepSourceOrder() {
        val tracker = MewStableOrderTracker()
        tracker.order(upstreamEmission(setOf(3))) { it.key }
        assertEquals(
            listOf("source-3", "source-0", "source-1", "source-2"),
            tracker.order(upstreamEmission(setOf(0, 1, 2, 3))) { it.key }.map { it.key },
        )
    }

    @Test
    fun updatedRowContentIsUsedInPlace() {
        val shown = listOf("a", "b")
        val result = mewStableOrder(shown, listOf(Row("b", 5), Row("a", 2))) { it.key }
        assertEquals(listOf(Row("a", 2), Row("b", 5)), result)
    }

    @Test
    fun removedRowsDropOut() {
        assertEquals(
            listOf("b", "c"),
            mewStableOrder(listOf("a", "b"), listOf(Row("b"), Row("c"))) { it.key }.map { it.key },
        )
    }

    @Test
    fun offReproducesUpstreamOrdering() {
        // With the option off the screen renders the repository list as-is (index order).
        val emission = upstreamEmission(setOf(0, 2, 3))
        assertEquals(listOf("source-0", "source-2", "source-3"), emission.map { it.key })
        assertEquals(emission, mewStableOrder(emptyList(), emission) { it.key })
    }

    @Test
    fun repeatedIdenticalInputIsIdempotent() {
        val tracker = MewStableOrderTracker()
        tracker.order(upstreamEmission(setOf(2))) { it.key }
        val once = tracker.order(upstreamEmission(setOf(0, 2))) { it.key }
        val twice = tracker.order(upstreamEmission(setOf(0, 2))) { it.key }
        assertEquals(once, twice)
    }
}
