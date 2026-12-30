package com.nuvio.app.features.streams

// Mew: incremental CloudStream loadLinks publishing. See MEW_INTEGRATION.md.

import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * After the first link arrives, collect for this long before the first partial publish,
 * so auto-play can choose among the links a provider emits in its first burst instead of
 * locking in whichever extractor answered first.
 */
internal const val CLOUDSTREAM_PARTIAL_LINKS_GRACE_MS = 3_000L

/** Minimum spacing between later partial publishes while the provider keeps emitting. */
internal const val CLOUDSTREAM_PARTIAL_LINKS_THROTTLE_MS = 2_000L

/**
 * Runs [load] (a callback-based loadLinks) and forwards its growing link snapshots to
 * [publish] while it is still running, like upstream CloudStream's link callback.
 *
 * - Nothing is published until the first non-empty snapshot plus [graceMs].
 * - Later snapshots are published only when they grew, at most every [throttleMs].
 * - When [load] returns (completion or its own timeout) publishing stops; the caller
 *   publishes the final result, so a partial can never arrive after it.
 *
 * Returns [load]'s result unchanged; the stage timeout stays an upper bound.
 */
internal suspend fun <T> loadWithPartialPublishing(
    graceMs: Long = CLOUDSTREAM_PARTIAL_LINKS_GRACE_MS,
    throttleMs: Long = CLOUDSTREAM_PARTIAL_LINKS_THROTTLE_MS,
    publish: suspend (List<T>) -> Unit,
    load: suspend (onProgress: (List<T>) -> Unit) -> List<T>,
): List<T> = coroutineScope {
    val latest = MutableStateFlow<List<T>>(emptyList())
    val publisher = launch {
        latest.first { it.isNotEmpty() }
        delay(graceMs)
        var publishedSize = 0
        while (true) {
            val snapshot = latest.value
            if (snapshot.size > publishedSize) {
                publishedSize = snapshot.size
                publish(snapshot)
            }
            latest.first { it.size > publishedSize }
            delay(throttleMs)
        }
    }
    try {
        load { snapshot -> latest.value = snapshot }
    } finally {
        publisher.cancel()
    }
}
