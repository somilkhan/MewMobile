package com.nuvio.app.features.player

import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSDateFormatterNoStyle
import platform.Foundation.NSDateFormatterShortStyle

internal actual object PlayerWallClock {
    actual fun snapshotForRemaining(remainingMs: Long, use24Hour: Boolean?): PlayerWallClockSnapshot {
        val formatter = NSDateFormatter().apply {
            dateStyle = NSDateFormatterNoStyle
            timeStyle = NSDateFormatterShortStyle
            // The iOS short style already follows the device 24-Hour Time switch.
            if (use24Hour != null) dateFormat = playerClockPattern(use24Hour)
        }
        val now = NSDate()
        return PlayerWallClockSnapshot(
            currentTime = formatter.stringFromDate(now),
            endTime = formatter.stringFromDate(
                NSDate(
                    timeIntervalSinceReferenceDate = now.timeIntervalSinceReferenceDate +
                        remainingMs.coerceAtLeast(0L).toDouble() / 1000.0,
                ),
            ),
        )
    }
}

@androidx.compose.runtime.Composable
internal actual fun rememberPlayerUses24HourClock(): Boolean? = null
