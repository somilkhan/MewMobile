package com.nuvio.app.features.settings

import com.nuvio.app.features.home.HomeReleaseRadarCategory
import com.nuvio.app.features.home.HomeReleaseRadarItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

internal data class NuvioEnhancedSettingsUiState(
    val enhancedHomeFeaturesEnabled: Boolean = true,
    val nuvioConciergeEnabled: Boolean = true,
    val smartResumeEnabled: Boolean = true,
    val releaseRadarHomeSignalsEnabled: Boolean = true,
    val profileStatsEnabled: Boolean = true,
    val liveTvEnabled: Boolean = true,
    val streamSourcePinningEnabled: Boolean = false,
    val backgroundStreamPrefetchEnabled: Boolean = false,
    val seasonBatchDownloadEnabled: Boolean = false,
    val nuvioReadEnabled: Boolean = false,
    val cinematicDetailHeaderEnabled: Boolean = false,
    val cinematicHeaderContentMode: CinematicHeaderContentMode = CinematicHeaderContentMode.Productions,
    val heroDisplayMode: NuvioHeroDisplayMode = NuvioHeroDisplayMode.Balanced,
    val heroArtworkSource: NuvioHeroArtworkSource = NuvioHeroArtworkSource.Backdrop,
    val posterArtHeroEnabled: Boolean = false,
    val streamingShowcaseHeroEnabled: Boolean = false,
    val streamingShowcaseVideoPreviewEnabled: Boolean = true,
    val streamingShowcaseVideoPreviewSoundEnabled: Boolean = true,
    val compactHeroMetadata: Boolean = true,
    val showHeroRatings: Boolean = true,
    val ratingsAboveMetadata: Boolean = false,
    val showHeroOverview: Boolean = true, // Mew hook: overview on by default, like the upstream hero
    val showHeroDetailsButton: Boolean = true,
    val originalNuvioHeroBannerEnabled: Boolean = false,
    val heroRefreshHapticsEnabled: Boolean = true,
    val smartShelvesEnabled: Boolean = false,
    val releaseRadarDigestEnabled: Boolean = false,
    val quietHomeModeEnabled: Boolean = false,
    val cloudStreamOnHome: NuvioCloudStreamHomeMode = NuvioCloudStreamHomeMode.Auto,
    val cloudStreamAutoPlayEnabled: Boolean = true,
    val libraryHealthEnabled: Boolean = false,
    val statusBarVisible: Boolean = true,
    val playerStatusOverlayEnabled: Boolean = false,
    val subtitleSelectorStyle: NuvioSubtitleSelectorStyle = NuvioSubtitleSelectorStyle.Enhanced,
    val audioSelectorStyle: NuvioAudioSelectorStyle = NuvioAudioSelectorStyle.Enhanced,
    val nextEpisodeButtonEnabled: Boolean = false,
    val showContinueWatchingReadyBadge: Boolean = true,
    val releaseRadarLibraryOnly: Boolean = true,
    val releaseRadarWindowDays: Int = 30,
    val releaseRadarContentFilter: NuvioReleaseRadarContentFilter = NuvioReleaseRadarContentFilter.All,
    val featureHighlightsEnabled: Boolean = true,
    val livePreviewEnabled: Boolean = true,
    val discordWelcomeSeen: Boolean = false,
    val seenFeatureIds: Set<String> = emptySet(),
) {
    fun isNew(feature: NuvioEnhancedFeature): Boolean =
        featureHighlightsEnabled && feature.id !in seenFeatureIds

    val hasNewFeatures: Boolean
        get() = featureHighlightsEnabled && NuvioEnhancedFeature.entries.any {
            it.showInEnhancedSettings && it.id !in seenFeatureIds
        }
}

internal enum class NuvioHeroDisplayMode {
    Cinematic,
    Balanced,
    InfoRich,
}

internal enum class NuvioHeroArtworkSource {
    Backdrop,
    Poster,
}

internal enum class CinematicHeaderContentMode {
    Productions,
    WhereToWatch,
    Hidden,
}

internal enum class NuvioReleaseRadarContentFilter {
    All,
    Episodes,
    Movies,
}

internal enum class NuvioSubtitleSelectorStyle {
    Enhanced,
    Nuvio,
}

internal enum class NuvioAudioSelectorStyle {
    Enhanced,
    Nuvio,
}

/**
 * When CloudStream extension shelves and the CS3 Home pill appear on Home.
 *
 * [Always] keeps them alongside add-on catalogs, [Auto] is the old fallback
 * behaviour (CloudStream only owns Home when no add-on catalog is enabled) and
 * [Off] removes them from Home while leaving stream extraction untouched.
 */
internal enum class NuvioCloudStreamHomeMode {
    Always,
    Auto,
    Off,
}

internal enum class NuvioEnhancedFeature(
    val id: String,
    val showInEnhancedSettings: Boolean = true,
) {
    HomeExperienceControls("home_experience_controls"),
    HeroControlsV2("hero_controls_v2"),
    // Mew: these controls now live on their upstream page only; kept so stored ids stay valid.
    DetailPresentationControlsV2("detail_presentation_controls_v2", showInEnhancedSettings = false),
    NuvioRead("nuvio_read_v1"),
    CinematicDetailHeader("cinematic_detail_header_v1"),
    SmartResume2("smart_resume_2"),
    BackupImport("backup_import"),
    FeatureHighlights("feature_highlights"),
    LiveTvControls("live_tv_controls", showInEnhancedSettings = false),
    ContactSupport("contact_support"),
    HeroExperienceControls("hero_experience_controls"),
    ReleaseRadarFilters("release_radar_filters"),
    DetailExperienceControls("detail_experience_controls", showInEnhancedSettings = false),
    PlayerStatusOverlay("player_status_overlay"),
    SubtitleSyncMenu("subtitle_sync_menu_v3"),
    SubtitleSelectorStyle("subtitle_selector_style_v1"),
    AudioSelectorStyle("audio_selector_style_v1"),
    NextEpisodeButton("next_episode_button_v1", showInEnhancedSettings = false),
    PlayerTimeOverlay("player_time_overlay_v3", showInEnhancedSettings = false),
    PersistentEpisodeShuffle("persistent_episode_shuffle_v3"),
    StatusBarVisibility("status_bar_visibility"),
    // Mew: the DNS row moved to Settings > Advanced; kept so stored "seen" ids stay valid.
    NetworkControls("network_controls", showInEnhancedSettings = false),
    CommunityLinks("community_links"),
    PremiumLabs("premium_labs"),
    SmartShelfComposer("smart_shelf_composer"),
    ReleaseRadarDigest("release_radar_digest"),
    QuietHomeMode("quiet_home_mode"),
    LibraryHealth("library_health"),
    StreamSourcePinning("stream_source_pinning"),
    BackgroundStreamPrefetch("background_stream_prefetch"),
    ContentWarnings("content_warnings", showInEnhancedSettings = false),
    AnimeTracking("anime_tracking_v1", showInEnhancedSettings = false),
}

private val latestReleaseFeatureIds = setOf(
    NuvioEnhancedFeature.HeroControlsV2.id,
    NuvioEnhancedFeature.DetailPresentationControlsV2.id,
    NuvioEnhancedFeature.NuvioRead.id,
    NuvioEnhancedFeature.CinematicDetailHeader.id,
    NuvioEnhancedFeature.AnimeTracking.id,
)

private val previouslyReleasedFeatureIds = NuvioEnhancedFeature.entries
    .mapTo(mutableSetOf()) { it.id }
    .apply { removeAll(latestReleaseFeatureIds) }

@Serializable
private data class StoredNuvioEnhancedSettings(
    val enhancedHomeFeaturesEnabled: Boolean = true,
    val nuvioConciergeEnabled: Boolean = true,
    val smartResumeEnabled: Boolean = true,
    val releaseRadarHomeSignalsEnabled: Boolean = true,
    val profileStatsEnabled: Boolean = true,
    val liveTvEnabled: Boolean = true,
    val streamSourcePinningEnabled: Boolean = false,
    val backgroundStreamPrefetchEnabled: Boolean = false,
    val seasonBatchDownloadEnabled: Boolean = false,
    val nuvioReadEnabled: Boolean = false,
    val cinematicDetailHeaderEnabled: Boolean = false,
    val cinematicHeaderContentMode: CinematicHeaderContentMode = CinematicHeaderContentMode.Productions,
    val heroDisplayMode: NuvioHeroDisplayMode = NuvioHeroDisplayMode.Balanced,
    val heroArtworkSource: NuvioHeroArtworkSource = NuvioHeroArtworkSource.Backdrop,
    val posterArtHeroEnabled: Boolean = false,
    val streamingShowcaseHeroEnabled: Boolean = false,
    val streamingShowcaseVideoPreviewEnabled: Boolean = true,
    val streamingShowcaseVideoPreviewSoundEnabled: Boolean = true,
    val compactHeroMetadata: Boolean = true,
    val showHeroRatings: Boolean = true,
    val ratingsAboveMetadata: Boolean = false,
    val showHeroOverview: Boolean = true, // Mew hook: overview on by default, like the upstream hero
    val showHeroDetailsButton: Boolean = true,
    val originalNuvioHeroBannerEnabled: Boolean = false,
    val heroRefreshHapticsEnabled: Boolean = true,
    val smartShelvesEnabled: Boolean = false,
    val releaseRadarDigestEnabled: Boolean = false,
    val quietHomeModeEnabled: Boolean = false,
    val cloudStreamOnHome: NuvioCloudStreamHomeMode = NuvioCloudStreamHomeMode.Auto,
    val cloudStreamAutoPlayEnabled: Boolean = true,
    val libraryHealthEnabled: Boolean = false,
    val statusBarVisible: Boolean = true,
    val playerStatusOverlayEnabled: Boolean = false,
    val subtitleSelectorStyle: NuvioSubtitleSelectorStyle = NuvioSubtitleSelectorStyle.Enhanced,
    val audioSelectorStyle: NuvioAudioSelectorStyle = NuvioAudioSelectorStyle.Enhanced,
    val nextEpisodeButtonEnabled: Boolean = false,
    val showContinueWatchingReadyBadge: Boolean = true,
    val releaseRadarLibraryOnly: Boolean = true,
    val releaseRadarWindowDays: Int = 30,
    val releaseRadarContentFilter: NuvioReleaseRadarContentFilter = NuvioReleaseRadarContentFilter.All,
    val featureHighlightsEnabled: Boolean = true,
    val livePreviewEnabled: Boolean = true,
    val discordWelcomeSeen: Boolean = false,
    val seenFeatureIds: Set<String> = previouslyReleasedFeatureIds,
    val heroOverviewUserConfigured: Boolean = false,
)

internal object NuvioEnhancedSettingsRepository {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        // Mew: an unknown/renamed enum value falls back to that field's default instead of resetting every option.
        coerceInputValues = true
    }

    private val _uiState = MutableStateFlow(NuvioEnhancedSettingsUiState())
    val uiState: StateFlow<NuvioEnhancedSettingsUiState> = _uiState.asStateFlow()

    private var hasLoaded = false
    private var stored = StoredNuvioEnhancedSettings()

    fun ensureLoaded() {
        if (hasLoaded) return
        hasLoaded = true
        val payload = NuvioEnhancedSettingsStorage.loadPayload().orEmpty().trim()
        stored = if (payload.isNotEmpty()) {
            runCatching { json.decodeFromString<StoredNuvioEnhancedSettings>(payload) }
                .getOrDefault(StoredNuvioEnhancedSettings())
                .let { decoded ->
                    val normalized = decoded.copy(
                        seenFeatureIds = decoded.seenFeatureIds + previouslyReleasedFeatureIds,
                        nuvioReadEnabled = decoded.nuvioReadEnabled && !decoded.cinematicDetailHeaderEnabled,
                    )
                    if (normalized.heroOverviewUserConfigured) {
                        normalized
                    } else {
                        normalized.copy(showHeroOverview = true) // Mew hook: untouched setting follows the new default
                    }
                }
        } else {
            StoredNuvioEnhancedSettings()
        }
        publish()
    }

    fun onProfileChanged() {
        hasLoaded = false
        stored = StoredNuvioEnhancedSettings()
        ensureLoaded()
    }

    /** Current `CloudStream on Home` mode; loads the settings first if needed. */
    fun cloudStreamHomeMode(): NuvioCloudStreamHomeMode {
        ensureLoaded()
        return _uiState.value.cloudStreamOnHome
    }

    fun exportPayload(): String {
        ensureLoaded()
        return json.encodeToString(stored)
    }

    fun importPayload(payload: String): Boolean {
        val decoded = payload
            .takeIf { it.isNotBlank() }
            ?.let { runCatching { json.decodeFromString<StoredNuvioEnhancedSettings>(it) }.getOrNull() }
            ?: return false
        stored = decoded.copy(
            seenFeatureIds = decoded.seenFeatureIds + previouslyReleasedFeatureIds,
            nuvioReadEnabled = decoded.nuvioReadEnabled && !decoded.cinematicDetailHeaderEnabled,
        )
        hasLoaded = true
        publish()
        persist()
        return true
    }

    fun replacePayload(payload: String) {
        val decoded = payload
            .takeIf { it.isNotBlank() }
            ?.let { runCatching { json.decodeFromString<StoredNuvioEnhancedSettings>(it) }.getOrNull() }
            ?: return
        stored = decoded.copy(
            seenFeatureIds = decoded.seenFeatureIds + previouslyReleasedFeatureIds,
            nuvioReadEnabled = decoded.nuvioReadEnabled && !decoded.cinematicDetailHeaderEnabled,
        )
        hasLoaded = true
        publish()
        persist()
    }

    fun setEnhancedHomeFeaturesEnabled(enabled: Boolean) = update {
        copy(enhancedHomeFeaturesEnabled = enabled)
    }

    fun setNuvioConciergeEnabled(enabled: Boolean) = update {
        copy(nuvioConciergeEnabled = enabled)
    }

    fun setSmartResumeEnabled(enabled: Boolean) = update {
        copy(smartResumeEnabled = enabled)
    }

    fun setReleaseRadarHomeSignalsEnabled(enabled: Boolean) = update {
        copy(releaseRadarHomeSignalsEnabled = enabled)
    }

    fun setProfileStatsEnabled(enabled: Boolean) = update {
        copy(profileStatsEnabled = enabled)
    }

    fun setLiveTvEnabled(enabled: Boolean) = update {
        copy(liveTvEnabled = enabled)
    }

    fun setStreamSourcePinningEnabled(enabled: Boolean) = update {
        copy(streamSourcePinningEnabled = enabled)
    }

    fun setBackgroundStreamPrefetchEnabled(enabled: Boolean) = update {
        copy(backgroundStreamPrefetchEnabled = enabled)
    }

    fun setSeasonBatchDownloadEnabled(enabled: Boolean) = update {
        copy(seasonBatchDownloadEnabled = enabled)
    }

    fun setNuvioReadEnabled(enabled: Boolean) = update {
        copy(
            nuvioReadEnabled = enabled,
            cinematicDetailHeaderEnabled = if (enabled) false else cinematicDetailHeaderEnabled,
        )
    }

    fun setCinematicDetailHeaderEnabled(enabled: Boolean) = update {
        copy(
            cinematicDetailHeaderEnabled = enabled,
            nuvioReadEnabled = if (enabled) false else nuvioReadEnabled,
        )
    }

    fun setCinematicHeaderContentMode(mode: CinematicHeaderContentMode) = update {
        copy(cinematicHeaderContentMode = mode)
    }

    fun setHeroDisplayMode(mode: NuvioHeroDisplayMode) = update {
        copy(heroDisplayMode = mode)
    }

    fun setHeroArtworkSource(source: NuvioHeroArtworkSource) = update {
        copy(heroArtworkSource = source)
    }

    fun setPosterArtHeroEnabled(enabled: Boolean) = update {
        copy(
            posterArtHeroEnabled = enabled,
            streamingShowcaseHeroEnabled = if (enabled) false else streamingShowcaseHeroEnabled,
        )
    }

    fun setStreamingShowcaseHeroEnabled(enabled: Boolean) = update {
        copy(
            streamingShowcaseHeroEnabled = enabled,
            posterArtHeroEnabled = if (enabled) false else posterArtHeroEnabled,
        )
    }

    fun setStreamingShowcaseVideoPreviewEnabled(enabled: Boolean) = update {
        copy(streamingShowcaseVideoPreviewEnabled = enabled)
    }

    fun setStreamingShowcaseVideoPreviewSoundEnabled(enabled: Boolean) = update {
        copy(streamingShowcaseVideoPreviewSoundEnabled = enabled)
    }

    fun setCompactHeroMetadata(enabled: Boolean) = update {
        copy(compactHeroMetadata = enabled)
    }

    fun setShowHeroRatings(enabled: Boolean) = update {
        copy(showHeroRatings = enabled)
    }

    fun setRatingsAboveMetadata(enabled: Boolean) = update {
        copy(ratingsAboveMetadata = enabled)
    }

    fun setShowHeroOverview(enabled: Boolean) = update {
        copy(
            showHeroOverview = enabled,
            heroOverviewUserConfigured = true,
        )
    }

    fun setShowHeroDetailsButton(enabled: Boolean) = update {
        copy(showHeroDetailsButton = enabled)
    }

    fun setOriginalNuvioHeroBannerEnabled(enabled: Boolean) = update {
        copy(originalNuvioHeroBannerEnabled = enabled)
    }

    fun setHeroRefreshHapticsEnabled(enabled: Boolean) = update {
        copy(heroRefreshHapticsEnabled = enabled)
    }

    fun setSmartShelvesEnabled(enabled: Boolean) = update {
        copy(smartShelvesEnabled = enabled)
    }

    fun setReleaseRadarDigestEnabled(enabled: Boolean) = update {
        copy(releaseRadarDigestEnabled = enabled)
    }

    fun setQuietHomeModeEnabled(enabled: Boolean) = update {
        copy(quietHomeModeEnabled = enabled)
    }

    fun setCloudStreamOnHome(mode: NuvioCloudStreamHomeMode) = update {
        copy(cloudStreamOnHome = mode)
    }

    fun setCloudStreamAutoPlayEnabled(enabled: Boolean) = update {
        copy(cloudStreamAutoPlayEnabled = enabled)
    }

    fun setLibraryHealthEnabled(enabled: Boolean) = update {
        copy(libraryHealthEnabled = enabled)
    }

    fun setPlayerStatusOverlayEnabled(enabled: Boolean) = update {
        copy(playerStatusOverlayEnabled = enabled)
    }

    fun setSubtitleSelectorStyle(style: NuvioSubtitleSelectorStyle) = update {
        copy(subtitleSelectorStyle = style)
    }

    fun setAudioSelectorStyle(style: NuvioAudioSelectorStyle) = update {
        copy(audioSelectorStyle = style)
    }

    fun setNextEpisodeButtonEnabled(enabled: Boolean) = update {
        copy(nextEpisodeButtonEnabled = enabled)
    }

    fun setStatusBarVisible(visible: Boolean) = update {
        copy(statusBarVisible = visible)
    }

    fun setShowContinueWatchingReadyBadge(enabled: Boolean) = update {
        copy(showContinueWatchingReadyBadge = enabled)
    }

    fun setReleaseRadarLibraryOnly(enabled: Boolean) = update {
        copy(releaseRadarLibraryOnly = enabled)
    }

    fun setReleaseRadarWindowDays(days: Int) = update {
        copy(releaseRadarWindowDays = days.coerceIn(7, 45))
    }

    fun setReleaseRadarContentFilter(filter: NuvioReleaseRadarContentFilter) = update {
        copy(releaseRadarContentFilter = filter)
    }

    fun setLivePreviewEnabled(enabled: Boolean) = update {
        copy(livePreviewEnabled = enabled)
    }

    fun setFeatureHighlightsEnabled(enabled: Boolean) = update {
        copy(featureHighlightsEnabled = enabled)
    }

    fun markDiscordWelcomeSeen() = update {
        copy(discordWelcomeSeen = true)
    }

    fun markFeatureSeen(feature: NuvioEnhancedFeature) {
        ensureLoaded()
        if (feature.id in stored.seenFeatureIds) return
        stored = stored.copy(seenFeatureIds = stored.seenFeatureIds + feature.id)
        publish()
        persist()
    }

    fun markAllFeaturesSeen() {
        ensureLoaded()
        stored = stored.copy(seenFeatureIds = NuvioEnhancedFeature.entries.mapTo(mutableSetOf()) { it.id })
        publish()
        persist()
    }

    private fun update(transform: StoredNuvioEnhancedSettings.() -> StoredNuvioEnhancedSettings) {
        ensureLoaded()
        val updated = stored.transform()
        if (updated == stored) return
        stored = updated
        publish()
        persist()
    }

    private fun publish() {
        _uiState.value = NuvioEnhancedSettingsUiState(
            enhancedHomeFeaturesEnabled = stored.enhancedHomeFeaturesEnabled,
            nuvioConciergeEnabled = stored.nuvioConciergeEnabled,
            smartResumeEnabled = stored.smartResumeEnabled,
            releaseRadarHomeSignalsEnabled = stored.releaseRadarHomeSignalsEnabled,
            profileStatsEnabled = stored.profileStatsEnabled,
            liveTvEnabled = stored.liveTvEnabled,
            streamSourcePinningEnabled = stored.streamSourcePinningEnabled,
            backgroundStreamPrefetchEnabled = stored.backgroundStreamPrefetchEnabled,
            seasonBatchDownloadEnabled = stored.seasonBatchDownloadEnabled,
            nuvioReadEnabled = stored.nuvioReadEnabled,
            cinematicDetailHeaderEnabled = stored.cinematicDetailHeaderEnabled,
            cinematicHeaderContentMode = stored.cinematicHeaderContentMode,
            heroDisplayMode = stored.heroDisplayMode,
            heroArtworkSource = stored.heroArtworkSource,
            posterArtHeroEnabled = stored.posterArtHeroEnabled,
            streamingShowcaseHeroEnabled = stored.streamingShowcaseHeroEnabled,
            streamingShowcaseVideoPreviewEnabled = stored.streamingShowcaseVideoPreviewEnabled,
            streamingShowcaseVideoPreviewSoundEnabled = stored.streamingShowcaseVideoPreviewSoundEnabled,
            compactHeroMetadata = stored.compactHeroMetadata,
            showHeroRatings = stored.showHeroRatings,
            ratingsAboveMetadata = stored.ratingsAboveMetadata,
            showHeroOverview = stored.showHeroOverview,
            showHeroDetailsButton = stored.showHeroDetailsButton,
            originalNuvioHeroBannerEnabled = stored.originalNuvioHeroBannerEnabled,
            heroRefreshHapticsEnabled = stored.heroRefreshHapticsEnabled,
            smartShelvesEnabled = stored.smartShelvesEnabled,
            releaseRadarDigestEnabled = stored.releaseRadarDigestEnabled,
            quietHomeModeEnabled = stored.quietHomeModeEnabled,
            cloudStreamOnHome = stored.cloudStreamOnHome,
            cloudStreamAutoPlayEnabled = stored.cloudStreamAutoPlayEnabled,
            libraryHealthEnabled = stored.libraryHealthEnabled,
            statusBarVisible = stored.statusBarVisible,
            playerStatusOverlayEnabled = stored.playerStatusOverlayEnabled,
            subtitleSelectorStyle = stored.subtitleSelectorStyle,
            audioSelectorStyle = stored.audioSelectorStyle,
            nextEpisodeButtonEnabled = stored.nextEpisodeButtonEnabled,
            showContinueWatchingReadyBadge = stored.showContinueWatchingReadyBadge,
            releaseRadarLibraryOnly = stored.releaseRadarLibraryOnly,
            releaseRadarWindowDays = stored.releaseRadarWindowDays.coerceIn(7, 45),
            releaseRadarContentFilter = stored.releaseRadarContentFilter,
            featureHighlightsEnabled = stored.featureHighlightsEnabled,
            livePreviewEnabled = stored.livePreviewEnabled,
            discordWelcomeSeen = stored.discordWelcomeSeen,
            seenFeatureIds = stored.seenFeatureIds,
        )
    }

    private fun persist() {
        NuvioEnhancedSettingsStorage.savePayload(json.encodeToString(stored))
    }
}

internal fun List<HomeReleaseRadarItem>.filteredByNuvioEnhancedReleaseRadar(
    settings: NuvioEnhancedSettingsUiState,
): List<HomeReleaseRadarItem> =
    asSequence()
        .filter { item ->
            val days = item.daysFromToday ?: return@filter true
            days in 0..settings.releaseRadarWindowDays.coerceIn(7, 45)
        }
        .filter { item ->
            !settings.releaseRadarLibraryOnly ||
                item.category != HomeReleaseRadarCategory.Catalog
        }
        .filter { item ->
            when (settings.releaseRadarContentFilter) {
                NuvioReleaseRadarContentFilter.All -> true
                NuvioReleaseRadarContentFilter.Episodes ->
                    item.category == HomeReleaseRadarCategory.Episode ||
                        item.category == HomeReleaseRadarCategory.NextUp
                NuvioReleaseRadarContentFilter.Movies -> item.category == HomeReleaseRadarCategory.Movie
            }
        }
        .toList()
