package com.nuvio.app.features.search

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import com.nuvio.app.features.home.HomeCatalogSection

/**
 * Mew SR-00 — stable search result order (bug fix, default on).
 *
 * Search results stream in per source and [SearchRepository] re-sorts them by source index on every
 * arrival, so a slow low-index source inserts its row ABOVE rows the user is already looking at and
 * taps land on the wrong row. With this on, rows already shown never move; late arrivals are appended
 * below, ordered by source index among themselves. Off = upstream ordering.
 */
internal val LocalMewSearchStableOrder = staticCompositionLocalOf { true }

/**
 * Pure ordering rule. [shownKeys] = keys in the order they are currently displayed. Rows still present
 * keep that order (removed rows drop out); new rows follow in [incoming] order.
 */
internal fun <T> mewStableOrder(
    shownKeys: List<String>,
    incoming: List<T>,
    key: (T) -> String,
): List<T> {
    if (shownKeys.isEmpty()) return incoming
    val byKey = LinkedHashMap<String, T>(incoming.size)
    incoming.forEach { item ->
        val itemKey = key(item)
        if (itemKey !in byKey) byKey[itemKey] = item
    }
    val shown = shownKeys.mapNotNull { byKey[it] }
    val shownSet = shownKeys.toHashSet()
    val fresh = incoming.filterNot { key(it) in shownSet }
    return shown + fresh
}

/**
 * Holds the displayed key order for one query. [preview] is pure (safe in composition); [commit] records
 * what was actually shown and is called from `SideEffect`, so a discarded composition never moves rows.
 */
internal class MewStableOrderTracker {
    private var shownKeys: List<String> = emptyList()

    fun <T> preview(incoming: List<T>, key: (T) -> String): List<T> = mewStableOrder(shownKeys, incoming, key)

    fun <T> commit(shown: List<T>, key: (T) -> String) {
        shownKeys = shown.map(key)
    }

    /** preview + commit in one step (tests / non-Compose callers). */
    fun <T> order(incoming: List<T>, key: (T) -> String): List<T> =
        preview(incoming, key).also { commit(it, key) }
}

@Composable
internal fun mewStableSearchSections(
    sections: List<HomeCatalogSection>,
    query: String?,
): List<HomeCatalogSection> {
    val enabled = LocalMewSearchStableOrder.current
    val tracker = remember(query, enabled) { MewStableOrderTracker() }
    if (!enabled) return sections
    val ordered = remember(tracker, sections) { tracker.preview(sections) { it.key } }
    SideEffect { tracker.commit(ordered) { it.key } }
    return ordered
}
