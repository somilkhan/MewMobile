package com.nuvio.app.features.player

// Mew: automatic source failover. When a source fails before its first frame (HTTP 4xx/5xx,
// an HTML page instead of video, a startup timeout or an error the engine switch could not
// fix), the failed link is remembered for the session and the next candidate from the
// shared source search is played: the same provider first, then the others, up to
// MEW_SOURCE_FAILOVER_MAX_ATTEMPTS sources in total. Upstream's own fallback
// (tryFallbackToNextSourceAfterError) only applies to auto-selected sources while the engine
// switch is off and the setting is on; this one is the Mew default. Hooks: onError in
// PlayerScreenRuntimeUi.kt, showErrorUnlessSourceFallback and the startup timeout.

import co.touchlab.kermit.Logger
import com.nuvio.app.core.ui.NuvioToastController
import com.nuvio.app.features.debrid.DirectDebridPlayableResult
import com.nuvio.app.features.debrid.DirectDebridPlaybackResolver
import com.nuvio.app.features.streams.MewSessionFailedSources
import com.nuvio.app.features.streams.StreamItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.mew_player_trying_next_source
import org.jetbrains.compose.resources.getString

/** Sources tried in one failover chain, the first (failed) one included. */
internal const val MEW_SOURCE_FAILOVER_MAX_ATTEMPTS = 5
/**
 * Failed links of one provider after which the chain stops preferring that provider and
 * rotates through the providers with the fewest tries. Device E2E (Bollyflix Interstellar):
 * all 19 Bollyflix links were GDFlix workers.dev mirrors answering HTTP 500, so "same provider
 * first" spent all five attempts on them while MoviesDrive and CineStream links were ready.
 */
internal const val MEW_SOURCE_FAILOVER_SAME_PROVIDER_LIMIT = 2
private const val MEW_FAILOVER_POLL_COUNT = 30
private const val MEW_FAILOVER_POLL_INTERVAL_MS = 500L

private val mewFailoverLog = Logger.withTag("MewSourceFailover")

internal enum class MewPlaybackFailureKind { HttpStatus, Timeout, Other }

private val HTTP_STATUS_PATTERN = Regex("""\bHTTP(?:\s+error)?\s*(\d{3})\b""", RegexOption.IGNORE_CASE)

/** HTTP 4xx/5xx from ExoPlayer ("HTTP 403 … [ERROR_CODE_IO_BAD_HTTP_STATUS]") or mpv ("HTTP error 403"). */
internal fun classifyMewPlaybackFailure(message: String?): MewPlaybackFailureKind {
    val text = message ?: return MewPlaybackFailureKind.Other
    val code = HTTP_STATUS_PATTERN.find(text)?.groupValues?.get(1)?.toIntOrNull()
    if (code != null && code in 400..599) return MewPlaybackFailureKind.HttpStatus
    if ("ERROR_CODE_IO_BAD_HTTP_STATUS" in text) return MewPlaybackFailureKind.HttpStatus
    return MewPlaybackFailureKind.Other
}

/** State of the failover chain of the playing title. */
internal class MewSourceFailoverState {
    var job: Job? = null
    var attempts = 0
    /** The URL failover started last; a failure of any other URL starts a new chain. */
    var lastStartedUrl: String? = null
    /** Video of this chain; a source upstream's fallback started for it continues the chain. */
    var chainVideoId: String? = null
    val triedKeys = mutableSetOf<String>()
    /** Failed sources per provider (addon id) in this chain. */
    val providerFailures = mutableMapOf<String, Int>()
}

internal fun StreamItem.mewFailoverKey(): String? =
    playerSourceIdentityKey() ?: playableDirectUrl?.let { "url:$it" }

/**
 * The next source to try after [failedAddonId]'s link failed: untried sources of the same
 * provider first, then the other providers, each in the order the source list ranks them.
 * Once a provider has failed [MEW_SOURCE_FAILOVER_SAME_PROVIDER_LIMIT] times in the chain
 * ([providerFailures]), providers are rotated instead: fewest failures first, list order as
 * tie-break. Links that already failed this session go last.
 */
internal fun mewNextFailoverCandidate(
    streams: List<StreamItem>,
    failedAddonId: String?,
    failedUrl: String,
    triedKeys: Set<String>,
    isFailed: (StreamItem) -> Boolean,
    canResolve: (StreamItem) -> Boolean = { false },
    providerFailures: Map<String, Int> = emptyMap(),
): StreamItem? {
    val pool = streams.filter { stream ->
        val key = stream.mewFailoverKey()
        (key == null || key !in triedKeys) &&
            !stream.needsUsenetPreparation &&
            stream.playableDirectUrl != failedUrl &&
            (stream.playableDirectUrl != null || canResolve(stream))
    }
    if (providerFailures.values.any { it >= MEW_SOURCE_FAILOVER_SAME_PROVIDER_LIMIT }) {
        val rotated = pool.sortedBy { providerFailures[it.addonId] ?: 0 } // stable: keeps list order
        return (rotated.filterNot(isFailed) + rotated.filter(isFailed)).firstOrNull()
    }
    val (sameProvider, others) = pool.partition { failedAddonId != null && it.addonId == failedAddonId }
    val ordered = sameProvider.filterNot(isFailed) + others.filterNot(isFailed) +
        sameProvider.filter(isFailed) + others.filter(isFailed)
    return ordered.firstOrNull()
}

/**
 * Starts the next source after a failure before the first frame. With [beforeEngineSwitch]
 * only HTTP 4xx/5xx is handled (switching engine cannot fix a server answer); otherwise any
 * failure is. When [showErrorWhenExhausted] is false (startup timeout) the current source
 * keeps loading if nothing else can be tried.
 *
 * Returns `true` when failover took over and the error must not be shown now.
 */
internal fun PlayerScreenRuntime.tryMewSourceFailover(
    message: String?,
    beforeEngineSwitch: Boolean,
    showErrorWhenExhausted: Boolean = true,
): Boolean {
    val state = mewSourceFailover
    if (state.job?.isActive == true) return true
    if (initialLoadCompleted) return false
    val failedUrl = activeSourceUrl
    if (failedUrl.isBlank()) return false
    if (beforeEngineSwitch && classifyMewPlaybackFailure(message) != MewPlaybackFailureKind.HttpStatus) return false
    val videoId = activeVideoId ?: return false

    // Upstream's auto fallback may have started this source from one failover picked. Resetting
    // here made the two fallbacks ping-pong between the same two links forever (device E2E).
    val upstreamContinued = videoId == state.chainVideoId && sourceFallbackAttempts > 0 &&
        failedUrl == autoSelectedSourceUrl
    if (failedUrl != state.lastStartedUrl && !upstreamContinued) {
        state.attempts = 1
        state.triedKeys.clear()
        state.providerFailures.clear()
    }
    val failedStream = activeStream
    MewSessionFailedSources.markFailed(failedStream, failedUrl)
    failedStream?.mewFailoverKey()?.let(state.triedKeys::add)
    state.triedKeys += "url:$failedUrl"
    val failedAddonId = activeProviderAddonId
    failedAddonId?.let { state.providerFailures[it] = (state.providerFailures[it] ?: 0) + 1 }
    if (state.attempts >= MEW_SOURCE_FAILOVER_MAX_ATTEMPTS) return false

    val season = activeSeasonNumber
    val episode = activeEpisodeNumber
    if (showErrorWhenExhausted) errorMessage = null

    state.job = scope.launch {
        try {
            PlayerStreamsRepository.loadSources(
                type = contentType ?: parentMetaType,
                parentMetaId = parentMetaId,
                videoId = videoId,
                season = season,
                episode = episode,
            )
            var polls = 0
            while (state.attempts < MEW_SOURCE_FAILOVER_MAX_ATTEMPTS) {
                // The user picked another source meanwhile; that choice wins.
                if (activeSourceUrl != failedUrl) return@launch
                val sourceState = PlayerStreamsRepository.sourceState.value
                val next = mewNextFailoverCandidate(
                    streams = sourceState.groups.flatMap { it.streams },
                    failedAddonId = failedAddonId,
                    failedUrl = failedUrl,
                    triedKeys = state.triedKeys,
                    isFailed = MewSessionFailedSources::isFailed,
                    canResolve = DirectDebridPlaybackResolver::shouldResolveToPlayableStream,
                    providerFailures = state.providerFailures,
                )
                if (next == null) {
                    val searchDone = sourceState.emptyStateReason != null ||
                        (!sourceState.isAnyLoading && sourceState.groups.isNotEmpty())
                    if (searchDone || polls >= MEW_FAILOVER_POLL_COUNT) break
                    delay(MEW_FAILOVER_POLL_INTERVAL_MS)
                    polls++
                    continue
                }
                next.mewFailoverKey()?.let(state.triedKeys::add)
                state.attempts++
                val playable = try {
                    when (val resolved = DirectDebridPlaybackResolver.resolveToPlayableStream(next, season, episode)) {
                        is DirectDebridPlayableResult.Success -> resolved.stream
                        else -> null
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }
                val url = playable?.playableDirectUrl
                if (playable == null || url.isNullOrBlank() || url == failedUrl || MewSessionFailedSources.isFailedUrl(url)) {
                    mewFailoverLog.d { "Failover candidate from ${next.addonName} has no playable link" }
                    continue
                }
                NuvioToastController.show(
                    getString(Res.string.mew_player_trying_next_source, state.attempts, MEW_SOURCE_FAILOVER_MAX_ATTEMPTS),
                )
                mewFailoverLog.i { "Source failed before the first frame, trying ${playable.addonName} (${state.attempts}/$MEW_SOURCE_FAILOVER_MAX_ATTEMPTS)" }
                state.lastStartedUrl = url
                state.chainVideoId = videoId
                playReplacementSource(playable, url, videoId)
                return@launch
            }
        } finally {
            PlayerStreamsRepository.stopSourcesLoading()
        }
        if (!showErrorWhenExhausted || activeSourceUrl != failedUrl) return@launch
        removeFailedStreamFromCache()
        errorMessage = message
        controlsVisible = !playerControlsLocked
    }
    return true
}
