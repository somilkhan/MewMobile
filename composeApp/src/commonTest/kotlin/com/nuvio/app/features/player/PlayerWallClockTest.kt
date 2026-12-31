package com.nuvio.app.features.player

import kotlin.test.Test
import kotlin.test.assertEquals

class PlayerWallClockTest {
    @Test
    fun clockPatternFollowsDevice24HourSetting() {
        assertEquals("HH:mm", playerClockPattern(use24Hour = true))
        assertEquals("h:mm a", playerClockPattern(use24Hour = false))
    }
}
