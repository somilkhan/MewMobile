package com.nuvio.app.features.streams

// Mew: links that failed to start playing during this app session. The player marks them
// (see player/mew/MewSourceFailover.kt); automatic selection then ranks them last so the
// same dead link (HTTP 4xx/5xx, HTML page, startup timeout) is not picked again.

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

object MewSessionFailedSources {
    private val failedKeys = MutableStateFlow<Set<String>>(emptySet())

    fun markFailed(stream: StreamItem?, url: String?) {
        val keys = buildSet {
            stream?.let { addAll(sessionFailedSourceKeys(it)) }
            url?.trim()?.takeIf { it.isNotEmpty() }?.let { add(urlKey(it)) }
        }
        if (keys.isEmpty()) return
        failedKeys.update { it + keys }
    }

    fun isFailed(stream: StreamItem): Boolean {
        val failed = failedKeys.value
        if (failed.isEmpty()) return false
        return sessionFailedSourceKeys(stream).any { it in failed }
    }

    fun isFailedUrl(url: String): Boolean = urlKey(url.trim()) in failedKeys.value

    /** Test hook. */
    internal fun clear() {
        failedKeys.value = emptySet()
    }

    private fun urlKey(url: String): String = "url:$url"

    private fun sessionFailedSourceKeys(stream: StreamItem): List<String> =
        listOfNotNull(stream.playableDirectUrl?.let(::urlKey))
}

/** [readyStreams] with links that already failed this session moved last (Mew). */
fun StreamAutoPlayEvaluation.withSessionFailedSourcesLast(
    isFailed: (StreamItem) -> Boolean = MewSessionFailedSources::isFailed,
): StreamAutoPlayEvaluation {
    if (readyStreams.none(isFailed) && stream?.let(isFailed) != true) return this
    val (failed, healthy) = readyStreams.partition(isFailed)
    val reordered = healthy + failed
    val chosen = stream?.takeUnless(isFailed) ?: healthy.firstOrNull() ?: stream
    return copy(stream = chosen, readyStreams = reordered)
}
