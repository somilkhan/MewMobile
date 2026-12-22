package com.nuvio.app.features.home

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CloudStreamFabScrollTest {
    @Test
    fun staysVisibleAtTheTop() {
        // Even a stale "hidden" state cannot hide the pill at the very top.
        val next = nextCloudStreamFabScrollState(
            previousFirstIndex = 3,
            previousOffset = 120,
            firstIndex = 0,
            offset = 0,
            state = CloudStreamFabScrollState(visible = false, accumulatedDeltaPx = 40f),
        )

        assertTrue(next.visible)
        assertEquals(0f, next.accumulatedDeltaPx)
    }

    @Test
    fun onePixelDoesNotFlipThePill() {
        val first = nextCloudStreamFabScrollState(
            previousFirstIndex = 2,
            previousOffset = 100,
            firstIndex = 2,
            offset = 101,
            state = CloudStreamFabScrollState(visible = true),
        )
        assertTrue(first.visible)
        assertEquals(1f, first.accumulatedDeltaPx)

        // 11px total is still below the 12px threshold.
        val second = nextCloudStreamFabScrollState(
            previousFirstIndex = 2,
            previousOffset = 101,
            firstIndex = 2,
            offset = 111,
            state = first,
        )
        assertTrue(second.visible)
        assertEquals(11f, second.accumulatedDeltaPx)
    }

    @Test
    fun accumulatedScrollFlipsAfterTheThreshold() {
        val almost = CloudStreamFabScrollState(visible = true, accumulatedDeltaPx = 11f)
        val hidden = nextCloudStreamFabScrollState(
            previousFirstIndex = 2,
            previousOffset = 111,
            firstIndex = 2,
            offset = 112,
            state = almost,
        )
        assertFalse(hidden.visible)
        assertEquals(0f, hidden.accumulatedDeltaPx)

        val showing = CloudStreamFabScrollState(visible = false, accumulatedDeltaPx = -11f)
        val shown = nextCloudStreamFabScrollState(
            previousFirstIndex = 4,
            previousOffset = 300,
            firstIndex = 4,
            offset = 299,
            state = showing,
        )
        assertTrue(shown.visible)
        assertEquals(0f, shown.accumulatedDeltaPx)
    }

    @Test
    fun aDirectionChangeRestartsTheAccumulation() {
        val downTen = nextCloudStreamFabScrollState(
            previousFirstIndex = 2,
            previousOffset = 100,
            firstIndex = 2,
            offset = 110,
            state = CloudStreamFabScrollState(visible = true),
        )
        assertEquals(10f, downTen.accumulatedDeltaPx)

        val upOne = nextCloudStreamFabScrollState(
            previousFirstIndex = 2,
            previousOffset = 110,
            firstIndex = 2,
            offset = 109,
            state = downTen,
        )
        assertTrue(upOne.visible)
        assertEquals(-1f, upOne.accumulatedDeltaPx)
    }

    @Test
    fun crossingAnItemBoundaryFlipsImmediately() {
        assertFalse(
            nextCloudStreamFabScrollState(
                previousFirstIndex = 2,
                previousOffset = 500,
                firstIndex = 3,
                offset = 10,
                state = CloudStreamFabScrollState(visible = true),
            ).visible,
        )
        assertTrue(
            nextCloudStreamFabScrollState(
                previousFirstIndex = 3,
                previousOffset = 10,
                firstIndex = 2,
                offset = 500,
                state = CloudStreamFabScrollState(visible = false),
            ).visible,
        )
    }

    @Test
    fun noMovementKeepsTheState() {
        val state = CloudStreamFabScrollState(visible = false, accumulatedDeltaPx = 5f)
        assertEquals(
            state,
            nextCloudStreamFabScrollState(
                previousFirstIndex = 4,
                previousOffset = 90,
                firstIndex = 4,
                offset = 90,
                state = state,
            ),
        )
    }
}
