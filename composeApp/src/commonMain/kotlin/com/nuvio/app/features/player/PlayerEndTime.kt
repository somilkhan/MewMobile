package com.nuvio.app.features.player

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nuvio.app.core.ui.nuvioTypeScale
import kotlinx.coroutines.delay
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.compose_player_ends_at
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun PlayerEndTimeLabel(
    positionMs: Long,
    durationMs: Long,
    playbackSpeed: Float,
    isPlaying: Boolean,
    metrics: PlayerLayoutMetrics,
    modifier: Modifier = Modifier,
    /** The clock card already shows "Ends at"; the player must show the end time once. */
    shownByClockCard: Boolean = false,
) {
    val playerSettings by PlayerSettingsRepository.uiState.collectAsState()
    if (!playerSettings.showEndTime || durationMs <= 0L || shownByClockCard) return
    val use24Hour = rememberPlayerUses24HourClock()
    val pausedTick by produceState(0, isPlaying) {
        if (!isPlaying) {
            while (true) {
                delay(30_000)
                value += 1
            }
        }
    }
    val remainingMs = (durationMs - positionMs.coerceAtLeast(0L)).coerceAtLeast(0L)
    val speed = playbackSpeed.takeIf { it > 0f } ?: 1f
    // Read the clock on every recomposition (position ticks) and on the paused tick.
    val endTime = pausedTick.let {
        PlayerWallClock.snapshotForRemaining((remainingMs / speed).toLong(), use24Hour).endTime
    }
    Text(
        text = stringResource(Res.string.compose_player_ends_at, endTime),
        style = MaterialTheme.nuvioTypeScale.labelSm.copy(
            fontSize = metrics.metadataSize,
            fontWeight = FontWeight.Medium,
        ),
        color = Color.White.copy(alpha = 0.9f),
        maxLines = 1,
        modifier = modifier.padding(horizontal = PlayerTimelineContentInset, vertical = 2.dp),
    )
}
