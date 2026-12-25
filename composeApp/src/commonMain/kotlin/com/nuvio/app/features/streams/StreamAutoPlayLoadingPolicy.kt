package com.nuvio.app.features.streams

import com.nuvio.app.features.player.PlayerSettingsUiState

internal fun StreamsUiState.shouldShowAutoPlayLoading(
    expectedRequestToken: String,
    settings: PlayerSettingsUiState,
    manualSelection: Boolean,
): Boolean =
    if (requestToken == expectedRequestToken && autoPlayDecided) {
        showDirectAutoPlayOverlay
    } else {
        !manualSelection && StreamAutoPlayPolicy.isEffectivelyEnabled(settings)
    }

internal fun StreamsUiState.shouldUseLandscapeAutoPlayLoading(
    expectedRequestToken: String,
    settings: PlayerSettingsUiState,
    manualSelection: Boolean,
): Boolean =
    !manualSelection &&
        (settings.streamAutoPlayMode != StreamAutoPlayMode.MANUAL || SmartStreamSettingsRepository.state.value.autoPlay) &&
        requestToken == expectedRequestToken &&
        autoPlayDecided &&
        isDirectAutoPlayFlow &&
        showDirectAutoPlayOverlay

/**
 * At least one CloudStream group has resolved with streams, so auto-play has
 * something to evaluate without waiting for every CS provider to finish.
 */
internal fun List<AddonStreamGroup>.hasSettledCloudStreamGroup(): Boolean =
    any { group -> group.isCloudStreamGroup && !group.isLoading && group.streams.isNotEmpty() }

/**
 * True while the group of the CS provider the user opened is still loading.
 * Auto-play must not settle on another provider's streams in that window:
 * "settled" for a CS route means the preferred group finished (success or
 * failure). The wait stays finite: the 360s per-provider task timeout sits
 * inside the concurrency-8 gate (`gate.withPermit`), so queue time can add
 * beyond 360s -- the bound is finite, just not strictly 360s.
 */
internal fun List<AddonStreamGroup>.isPreferredCloudStreamGroupLoading(
    preferredCloudStreamGroupAddonId: String?,
): Boolean = preferredCloudStreamGroupAddonId != null &&
    any { group -> group.addonId == preferredCloudStreamGroupAddonId && group.isLoading }

/**
 * Whether the binge exact-match check (filename, then infoHash) may run now.
 * It never runs while the preferred CS group is loading, so a binge match
 * from another provider cannot lock in before the opened provider finishes.
 * Normally it also stops once the auto-play wait has elapsed -- except on
 * the preferred-finish re-evaluation ([preferredGroupWasLoading] and now
 * finished), where gating alone would lose the match: the timeout may have
 * flipped while the preferred group was still loading. Exact-match only;
 * this does not loosen general settling after the timeout.
 */
internal fun shouldRunBingeExactMatchCheck(
    hasPersistedBingeGroup: Boolean,
    timeoutElapsed: Boolean,
    preferredGroupLoading: Boolean,
    preferredGroupWasLoading: Boolean,
): Boolean = hasPersistedBingeGroup &&
    !preferredGroupLoading &&
    (!timeoutElapsed || preferredGroupWasLoading)

internal const val CLOUDSTREAM_AUTO_PLAY_MIN_WAIT_MS = 10_000L

/**
 * INSTANT playback: a verified stream from the opened CloudStream provider is
 * playable now. When the auto-play evaluation's winner belongs to the preferred
 * group (repository group id) or provider (provider-level addon id), auto-play
 * may settle immediately -- ahead of still-loading sibling providers, the CS
 * minimum wait, the timeout fallback and Smart's all-loaded gate.
 *
 * Any other winner keeps every existing gate unchanged: the check never settles
 * on another provider, and without a preferred stream published it does not
 * fire at all, so the existing priority/timeout semantics are untouched.
 */
internal fun shouldSettleInstantlyOnPreferredStream(
    preferredAddonIds: Set<String>,
    groups: List<AddonStreamGroup>,
    winnerAddonId: String?,
): Boolean = preferredAddonIds.isNotEmpty() &&
    winnerAddonId != null &&
    winnerAddonId in preferredAddonIds &&
    // The preferred group must actually have published streams. It may still be
    // isLoading=true: in grouped mode siblings keep merging into the same
    // group after the opened provider's early publish.
    groups.any { group -> group.addonId in preferredAddonIds && group.streams.isNotEmpty() }

/**
 * Auto-play wait before the timeout fallback. A CloudStream direct flow waits at
 * least 10s because CS providers commonly take 1.5-20s to resolve; a longer
 * configured timeout still wins. A configured 0 keeps its instant behaviour for
 * non-CS flows only.
 */
internal fun autoPlayWaitMs(timeoutSeconds: Int, cloudStreamDirect: Boolean): Long {
    val configured = timeoutSeconds.coerceAtLeast(0) * 1_000L
    return if (cloudStreamDirect) {
        maxOf(configured, CLOUDSTREAM_AUTO_PLAY_MIN_WAIT_MS)
    } else {
        configured
    }
}

/**
 * No candidate can produce a playable stream any more: every group finished
 * without streams, or the auto-play wait timed out with nothing to play. In that
 * case the overlay must close so the user gets the Streams list instead of a
 * spinner forever.
 */
internal fun shouldAbandonAutoPlay(
    groups: List<AddonStreamGroup>,
    timeoutElapsed: Boolean,
    preferredCloudStreamGroupAddonId: String? = null,
): Boolean = !groups.isPreferredCloudStreamGroupLoading(preferredCloudStreamGroupAddonId) &&
    groups.none { group -> group.streams.isNotEmpty() } &&
    (timeoutElapsed || groups.none { group -> group.isLoading })

internal fun List<AddonStreamGroup>.areAutoPlaySourcesLoaded(
    source: StreamAutoPlaySource,
    installedAddonIds: Set<String>,
    cloudStreamSettled: Boolean = false,
    preferredCloudStreamGroupAddonId: String? = null,
): Boolean =
    // A settled CS group releases the other CS groups, but never the opened
    // provider's own group: it must finish (success or failure) first.
    !isPreferredCloudStreamGroupLoading(preferredCloudStreamGroupAddonId) && none { group ->
    group.isLoading &&
        // Once one CloudStream group has streams, remaining CS groups (some keep a
        // WebView tail) must not delay auto-play.
        !(cloudStreamSettled && group.isCloudStreamGroup) &&
        when (source) {
            StreamAutoPlaySource.ALL_SOURCES -> true
            StreamAutoPlaySource.INSTALLED_ADDONS_ONLY -> group.addonId in installedAddonIds
            StreamAutoPlaySource.ENABLED_PLUGINS_ONLY -> group.addonId !in installedAddonIds
        }
}
