package com.nuvio.app.features.player

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Mew: vertical placement of the floating mini player (hooked from `MiniPlayer.kt`).
 *
 * The frame is composed for the whole player session, so its offset survived the full-screen phase.
 * In landscape full-screen the bottom bound collapses to the top bound, and after minimising back
 * in portrait the coerced offset kept the card at the top, on top of the page header. The card now
 * re-docks to the bottom whenever it was not placed by the user while minimised, and can never be
 * dragged into the header band below the status bar.
 */
internal object MewMiniPlayerPlacement {
    /** Header band (top app bar / Home header) the card must not cover, below the status bar. */
    val HeaderClearance: Dp = 64.dp

    /**
     * Y offset for new bounds. [userPlaced] is true only after a drag while minimised; any other case
     * (first show, coming back from full screen, rotation before a drag) docks to the bottom bound.
     */
    fun resolveY(currentY: Float, minY: Float, maxY: Float, mini: Boolean, userPlaced: Boolean): Float {
        val upper = maxY.coerceAtLeast(minY)
        return if (mini && userPlaced) currentY.coerceIn(minY, upper) else upper
    }
}

/**
 * Mew: a session that ended on the "Playback error" screen (all sources dead, terminal failover) or has
 * no playable source must not hand off to the mini player: the card would only show black video.
 * Used by `canHandOffToMiniPlayer()` (no hand-off) and by the host (closes an already minimised card
 * when the session fails while small). Pure so it stays host-testable.
 */
internal object MewMiniPlayerEligibility {
    fun canHost(errorMessage: String?, activeSourceUrl: String?): Boolean =
        errorMessage == null && !activeSourceUrl.isNullOrBlank()
}

internal fun PlayerScreenRuntime.mewCanHostMiniPlayer(): Boolean =
    MewMiniPlayerEligibility.canHost(errorMessage, activeSourceUrl)

/** Closes the minimised card as soon as its session fails or loses its source (no black empty card). */
@androidx.compose.runtime.Composable
internal fun MewCloseFailedMiniPlayer(mini: Boolean) {
    val runtime = MiniPlayerController.hostedRuntime
    val canHost = runtime?.mewCanHostMiniPlayer() ?: true
    androidx.compose.runtime.LaunchedEffect(mini, canHost) {
        if (mini && !canHost) MiniPlayerController.close()
    }
}
