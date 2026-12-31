package com.nuvio.app.features.player

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import java.time.Duration
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

internal actual object PlayerWallClock {
    actual fun snapshotForRemaining(remainingMs: Long, use24Hour: Boolean?): PlayerWallClockSnapshot {
        // FormatStyle.SHORT follows the locale only; the device 12/24-hour switch is
        // honoured through use24Hour (DateFormat.is24HourFormat).
        val formatter = if (use24Hour == null) {
            DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
        } else {
            DateTimeFormatter.ofPattern(playerClockPattern(use24Hour))
        }.withLocale(Locale.getDefault())
        val now = LocalTime.now()
        return PlayerWallClockSnapshot(
            currentTime = now.format(formatter),
            endTime = now.plus(Duration.ofMillis(remainingMs.coerceAtLeast(0L))).format(formatter),
        )
    }
}

@Composable
internal actual fun rememberPlayerUses24HourClock(): Boolean? =
    DateFormat.is24HourFormat(LocalContext.current)
