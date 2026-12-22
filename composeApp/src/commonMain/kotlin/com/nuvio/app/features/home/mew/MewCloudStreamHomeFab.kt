package com.nuvio.app.features.home

// Mew: visibility of the floating CS3 pill while Home scrolls. Kept next to the
// other Mew-owned CloudStream Home helpers (MewCloudStreamHomeSupport.kt).

/** Scroll distance that must build up before the CS3 pill flips. */
internal const val CLOUDSTREAM_FAB_SCROLL_THRESHOLD_PX = 12f

internal data class CloudStreamFabScrollState(
    val visible: Boolean = true,
    val accumulatedDeltaPx: Float = 0f,
)

/**
 * Next CS3 pill visibility for a Home list movement.
 *
 * Small movements accumulate first, so a one-pixel jitter or a settling fling
 * does not toggle the pill: it folds away after [thresholdPx] downward and comes
 * back after [thresholdPx] upward. At the very top it is always shown, and a
 * direction change restarts the accumulation.
 *
 * [previousFirstIndex]/[previousOffset] and [firstIndex]/[offset] are the
 * LazyListState first-visible item and its scroll offset before and after the
 * movement.
 */
internal fun nextCloudStreamFabScrollState(
    previousFirstIndex: Int,
    previousOffset: Int,
    firstIndex: Int,
    offset: Int,
    state: CloudStreamFabScrollState,
    thresholdPx: Float = CLOUDSTREAM_FAB_SCROLL_THRESHOLD_PX,
): CloudStreamFabScrollState {
    if (firstIndex <= 0 && offset <= 0) return CloudStreamFabScrollState(visible = true)
    val threshold = thresholdPx.coerceAtLeast(1f)
    val delta = when {
        // Crossing an item boundary is already a real scroll, not jitter.
        firstIndex > previousFirstIndex -> threshold
        firstIndex < previousFirstIndex -> -threshold
        else -> (offset - previousOffset).toFloat()
    }
    if (delta == 0f) return state
    val accumulated = if (
        state.accumulatedDeltaPx != 0f &&
        (state.accumulatedDeltaPx > 0f) != (delta > 0f)
    ) {
        delta
    } else {
        state.accumulatedDeltaPx + delta
    }
    return when {
        accumulated >= threshold -> CloudStreamFabScrollState(visible = false)
        accumulated <= -threshold -> CloudStreamFabScrollState(visible = true)
        else -> state.copy(accumulatedDeltaPx = accumulated)
    }
}
