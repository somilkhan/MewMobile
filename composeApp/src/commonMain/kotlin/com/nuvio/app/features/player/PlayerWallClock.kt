package com.nuvio.app.features.player

import androidx.compose.runtime.Composable

internal data class PlayerWallClockSnapshot(
    val currentTime: String,
    val endTime: String,
)

/**
 * Wall-clock times shown by the player (clock card, end time, quiet status bar).
 * [use24Hour] is the device 12/24-hour setting ([rememberPlayerUses24HourClock]);
 * null falls back to the locale's short time format.
 */
internal expect object PlayerWallClock {
    fun snapshotForRemaining(remainingMs: Long, use24Hour: Boolean? = null): PlayerWallClockSnapshot
}

/** The device's 12/24-hour preference, or null where the platform formatter already applies it. */
@Composable
internal expect fun rememberPlayerUses24HourClock(): Boolean?

/** Time pattern for an explicit device 12/24-hour setting. */
internal fun playerClockPattern(use24Hour: Boolean): String = if (use24Hour) "HH:mm" else "h:mm a"
