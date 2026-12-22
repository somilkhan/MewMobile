package com.nuvio.app.features.home

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CloudStreamFabScrollTest {
    @Test
    fun staysVisibleAtTheTop() {
        // Even a stale "hidden" flag cannot hide the pill at the very top.
        assertTrue(
            shouldShowCloudStreamFab(
                previousFirstIndex = 3,
                previousOffset = 120,
                firstIndex = 0,
                offset = 0,
                currentVisible = false,
            ),
        )
    }

    @Test
    fun hidesWhenScrollingDown() {
        assertFalse(
            shouldShowCloudStreamFab(
                previousFirstIndex = 2,
                previousOffset = 40,
                firstIndex = 3,
                offset = 0,
                currentVisible = true,
            ),
        )
        // Same item, offset grows: content moves up, still a downward scroll.
        assertFalse(
            shouldShowCloudStreamFab(
                previousFirstIndex = 2,
                previousOffset = 40,
                firstIndex = 2,
                offset = 80,
                currentVisible = true,
            ),
        )
    }

    @Test
    fun showsWhenScrollingUp() {
        assertTrue(
            shouldShowCloudStreamFab(
                previousFirstIndex = 5,
                previousOffset = 0,
                firstIndex = 4,
                offset = 200,
                currentVisible = false,
            ),
        )
        // Same item, offset shrinks: content moves down, an upward scroll.
        assertTrue(
            shouldShowCloudStreamFab(
                previousFirstIndex = 5,
                previousOffset = 200,
                firstIndex = 5,
                offset = 120,
                currentVisible = false,
            ),
        )
    }

    @Test
    fun keepsCurrentVisibilityWithoutMovement() {
        assertTrue(
            shouldShowCloudStreamFab(
                previousFirstIndex = 4,
                previousOffset = 90,
                firstIndex = 4,
                offset = 90,
                currentVisible = true,
            ),
        )
        assertFalse(
            shouldShowCloudStreamFab(
                previousFirstIndex = 4,
                previousOffset = 90,
                firstIndex = 4,
                offset = 90,
                currentVisible = false,
            ),
        )
    }

    @Test
    fun indexWinsOverOppositeOffsetDelta() {
        // Next item but a smaller offset is still a downward scroll overall.
        assertFalse(
            shouldShowCloudStreamFab(
                previousFirstIndex = 2,
                previousOffset = 500,
                firstIndex = 3,
                offset = 10,
                currentVisible = true,
            ),
        )
        // Previous item but a larger offset is still an upward scroll overall.
        assertTrue(
            shouldShowCloudStreamFab(
                previousFirstIndex = 3,
                previousOffset = 10,
                firstIndex = 2,
                offset = 500,
                currentVisible = false,
            ),
        )
    }
}
