package com.nuvio.app.features.player

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MewMiniPlayerPlacementTest {
    @Test
    fun fullScreenPhaseAlwaysDocksToBottomBound() {
        assertEquals(900f, MewMiniPlayerPlacement.resolveY(120f, 100f, 900f, mini = false, userPlaced = true))
    }

    @Test
    fun minimisingAfterLandscapeDoesNotKeepTheTopOffset() {
        // Landscape full screen collapsed the bounds (maxY == minY); back in portrait the card must
        // re-dock to the bottom instead of staying over the page header.
        assertEquals(1500f, MewMiniPlayerPlacement.resolveY(140f, 140f, 1500f, mini = true, userPlaced = false))
    }

    @Test
    fun userDraggedPositionIsKeptButClampedOnRotation() {
        assertEquals(600f, MewMiniPlayerPlacement.resolveY(600f, 140f, 1500f, mini = true, userPlaced = true))
        assertEquals(500f, MewMiniPlayerPlacement.resolveY(1200f, 140f, 500f, mini = true, userPlaced = true))
        assertEquals(140f, MewMiniPlayerPlacement.resolveY(10f, 140f, 500f, mini = true, userPlaced = true))
    }

    @Test
    fun collapsedBoundsNeverInvert() {
        assertEquals(300f, MewMiniPlayerPlacement.resolveY(0f, 300f, 200f, mini = true, userPlaced = false))
    }

    @Test
    fun headerClearanceIsBelowStatusBarBand() {
        assertEquals(64f, MewMiniPlayerPlacement.HeaderClearance.value)
    }

    @Test
    fun failedOrSourcelessSessionsNeverHostTheMiniPlayer() {
        assertTrue(MewMiniPlayerEligibility.canHost(errorMessage = null, activeSourceUrl = "https://cdn/x.m3u8"))
        assertFalse(MewMiniPlayerEligibility.canHost(errorMessage = "All sources failed", activeSourceUrl = "https://cdn/x.m3u8"))
        assertFalse(MewMiniPlayerEligibility.canHost(errorMessage = null, activeSourceUrl = ""))
        assertFalse(MewMiniPlayerEligibility.canHost(errorMessage = null, activeSourceUrl = null))
    }
}
