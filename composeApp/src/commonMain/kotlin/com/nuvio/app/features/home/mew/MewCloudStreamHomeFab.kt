package com.nuvio.app.features.home

// Mew: visibility of the floating CS3 pill while Home scrolls. Kept next to the
// other Mew-owned CloudStream Home helpers (MewCloudStreamHomeSupport.kt).

/**
 * Whether the floating CS3 pill stays visible for a Home list movement.
 *
 * The pill folds away while the list scrolls down (content moves up) and comes
 * back on an upward scroll, so reading a long Home is not blocked by it. At the
 * very top it is always shown, and a movement with no delta keeps the current
 * visibility (e.g. a fling settling without crossing an item boundary).
 *
 * [previousFirstIndex]/[previousOffset] and [firstIndex]/[offset] are the
 * LazyListState first-visible item and its scroll offset before and after the
 * movement.
 */
internal fun shouldShowCloudStreamFab(
    previousFirstIndex: Int,
    previousOffset: Int,
    firstIndex: Int,
    offset: Int,
    currentVisible: Boolean,
): Boolean {
    if (firstIndex <= 0 && offset <= 0) return true
    val movedDown = firstIndex > previousFirstIndex ||
        (firstIndex == previousFirstIndex && offset > previousOffset)
    val movedUp = firstIndex < previousFirstIndex ||
        (firstIndex == previousFirstIndex && offset < previousOffset)
    return when {
        movedDown -> false
        movedUp -> true
        else -> currentVisible
    }
}
