package com.nuvio.app.features.streams

import com.nuvio.app.features.cloud.CloudStreamSource
import nuvio.composeapp.generated.resources.cloud_stream_source
import co.touchlab.kermit.Logger
import com.nuvio.app.core.logging.InAppLogger
import com.nuvio.app.core.build.AppFeaturePolicy
import com.nuvio.app.features.addons.AddonRepository
import com.nuvio.app.features.addons.enabledAddons
import com.nuvio.app.features.cloudstream.parseCloudStreamRouteId
import com.nuvio.app.features.debrid.DirectDebridStreamPreparer
import com.nuvio.app.features.debrid.DebridSettingsRepository
import com.nuvio.app.features.debrid.DebridStreamPresentation
import com.nuvio.app.features.details.MetaDetailsRepository
import com.nuvio.app.features.downloads.DownloadsRepository
import com.nuvio.app.features.downloads.DownloadSubtitles
import com.nuvio.app.features.downloads.displayTitle
import com.nuvio.app.features.player.PlayerSettingsRepository
import com.nuvio.app.features.plugins.PluginRepository
import com.nuvio.app.features.profiles.ProfileRepository
import com.nuvio.app.features.plugins.PluginsUiState
import com.nuvio.app.features.servers.ServerStreams
import com.nuvio.app.features.settings.NuvioEnhancedSettingsRepository
import com.nuvio.app.features.usenet.BuiltInUsenetOrder
import com.nuvio.app.features.usenet.UsenetPlayback
import com.nuvio.app.features.usenet.UsenetRepository
import com.nuvio.app.features.usenet.UsenetStreamSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import nuvio.composeapp.generated.resources.*
import org.jetbrains.compose.resources.getString

object StreamsRepository {
    private val log = Logger.withTag("StreamsRepo")
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val _uiState = MutableStateFlow(StreamsUiState())
    val uiState: StateFlow<StreamsUiState> = _uiState.asStateFlow()

    private var activeJob: Job? = null
    private var activeRequestKey: String? = null
    private var deferredBadges: DeferredStreamBadges? = null

    init {
        // A release that just failed for good, or played, is relabelled and moved in the list on screen.
        scope.launch {
            UsenetPlayback.outcomeChanges.drop(1).collect {
                _uiState.update { current ->
                    val groups = UsenetPlayback.arrangeOutcomes(current.groups)
                    if (groups === current.groups) current else current.copy(groups = groups)
                }
            }
        }
    }

    fun requestToken(
        type: String,
        videoId: String,
        season: Int? = null,
        episode: Int? = null,
        manualSelection: Boolean = false,
    ): String =
        "$type::$videoId::$season::$episode::$manualSelection"

    fun load(type: String, videoId: String, parentMetaId: String? = null, parentMetaType: String? = null, season: Int? = null, episode: Int? = null, manualSelection: Boolean = false, searchTitle: String? = null) {
        PluginRepository.setLocalPluginSearchPaused(false)
        load(
            type = type,
            videoId = videoId,
            parentMetaId = parentMetaId,
            parentMetaType = parentMetaType,
            season = season,
            episode = episode,
            manualSelection = manualSelection,
            searchTitle = searchTitle,
            forceRefresh = false,
        )
    }

    fun reload(type: String, videoId: String, parentMetaId: String? = null, parentMetaType: String? = null, season: Int? = null, episode: Int? = null, searchTitle: String? = null, manualSelection: Boolean = false) {
        PluginRepository.setLocalPluginSearchPaused(false)
        load(
            type = type,
            videoId = videoId,
            parentMetaId = parentMetaId,
            parentMetaType = parentMetaType,
            season = season,
            episode = episode,
            manualSelection = manualSelection,
            searchTitle = searchTitle,
            forceRefresh = true,
        )
    }

    private fun load(type: String, videoId: String, parentMetaId: String?, parentMetaType: String? = null, season: Int?, episode: Int?, manualSelection: Boolean, searchTitle: String? = null, forceRefresh: Boolean) {
        val pluginUiState = if (AppFeaturePolicy.pluginsEnabled) {
            PluginRepository.initialize()
            PluginRepository.uiState.value
        } else {
            PluginsUiState(pluginsEnabled = false)
        }
        val requestToken = requestToken(
            type = type,
            videoId = videoId,
            season = season,
            episode = episode,
            manualSelection = manualSelection,
        )
        val requestKey = "$requestToken::pluginsGrouped=${pluginUiState.groupStreamsByRepository}"
        val currentState = _uiState.value
        if (
            !forceRefresh &&
            activeRequestKey == requestKey &&
            (currentState.groups.isNotEmpty() || currentState.emptyStateReason != null || currentState.isAnyLoading)
        ) {
            log.d { "Skipping stream reload for unchanged request type=$type id=$videoId" }
            // Playback paused the badges of the streams shown; back on the list, they carry on.
            deferredBadges?.resume()
            return
        }

        activeRequestKey = requestKey
        activeJob?.cancel()
        deferredBadges?.cancel()
        deferredBadges = null
        _uiState.value = StreamsUiState(requestToken = requestToken)

        PlayerSettingsRepository.ensureLoaded()
        val playerSettings = PlayerSettingsRepository.uiState.value
        NuvioEnhancedSettingsRepository.ensureLoaded()
        val cloudStreamAutoPlayEnabled =
            NuvioEnhancedSettingsRepository.uiState.value.cloudStreamAutoPlayEnabled
        val debridSettings = DebridSettingsRepository.snapshot()
        val streamBadgeRules = StreamBadgeSettingsRepository.snapshot()
        InAppLogger.info(
            "Streams/StreamsRepository",
            "Loading streams type=$type id=$videoId season=${season ?: -1} episode=${episode ?: -1} " +
                "manual=$manualSelection force=$forceRefresh",
        )
        val isCloudStreamRoute = parseCloudStreamRouteId(videoId) != null
        val routeProviderId = parseCloudStreamRouteId(videoId)?.providerId
        val cloudStreamRouteAutoPlay = !manualSelection && isCloudStreamRoute && cloudStreamAutoPlayEnabled
        val autoPlayMode = StreamAutoPlayPolicy.effectiveMode(
            settings = playerSettings,
            cloudStreamRoute = !manualSelection && isCloudStreamRoute,
            cloudStreamAutoPlayEnabled = cloudStreamAutoPlayEnabled,
        )
        val smartSettings = SmartStreamSettingsRepository.state.value
        val smartAutoPlay = !manualSelection && smartSettings.autoPlay
        val smartDevice = if (smartAutoPlay) currentSmartDeviceProfile() else null
        val isAutoPlayEnabled = smartAutoPlay || (
            !manualSelection && autoPlayMode != StreamAutoPlayMode.MANUAL &&
                !(autoPlayMode == StreamAutoPlayMode.REGEX_MATCH &&
                    !StreamAutoPlayPolicy.isRegexSelectionConfigured(playerSettings.streamAutoPlayRegex))
            )

        // Look up persisted binge group when both settings are enabled
        val persistedBingeGroup = if (
            playerSettings.streamAutoPlayPreferBingeGroup &&
            playerSettings.streamAutoPlayReuseBingeGroup
        ) {
            parentMetaId?.let { BingeGroupCacheRepository.get(it) }
        } else null
        val persistedFilename = if (persistedBingeGroup != null) {
            parentMetaId?.let { BingeGroupCacheRepository.getFilename(it) }
        } else null
        val persistedInfoHash = if (persistedBingeGroup != null) {
            parentMetaId?.let { BingeGroupCacheRepository.getInfoHash(it) }
        } else null

        // Enable direct auto-play flow if normal auto-play is enabled,
        // OR if we have a persisted binge group in MANUAL mode
        val bingeGroupDirectFlow = !manualSelection &&
            persistedBingeGroup != null &&
            autoPlayMode == StreamAutoPlayMode.MANUAL
        val isDirectAutoPlayFlow = isAutoPlayEnabled || bingeGroupDirectFlow

        if (isDirectAutoPlayFlow) {
            _uiState.value = StreamsUiState(
                requestToken = requestToken,
                isDirectAutoPlayFlow = true,
                autoPlayDecided = true,
                showDirectAutoPlayOverlay = true,
            )
        }

        val downloadedGroup = findDownloadedStreamGroup(type, videoId, parentMetaId, season, episode)
        val cloudGroup = CloudStreamSource.group(type, videoId, parentMetaId, season, episode, runBlocking { getString(Res.string.cloud_stream_source) })
        if (cloudGroup != null && CloudStreamSource.isFocused(videoId, parentMetaId)) {
            val single = cloudGroup.streams.singleOrNull()
            _uiState.value = StreamsUiState(
                requestToken = requestToken,
                groups = listOf(cloudGroup),
                activeAddonIds = setOf(cloudGroup.addonId),
                isAnyLoading = false,
                autoPlayDecided = true,
                autoPlayStream = single,
                isDirectAutoPlayFlow = single != null,
                showDirectAutoPlayOverlay = single != null,
            )
            return
        }

        val embeddedStreams = MetaDetailsRepository.findEmbeddedStreams(videoId)
        if (embeddedStreams.isNotEmpty()) {
            log.d { "Using ${embeddedStreams.size} embedded streams for type=$type id=$videoId" }
            InAppLogger.info("Streams/StreamsRepository", "Using embedded streams count=${embeddedStreams.size} type=$type id=$videoId")
            val group = AddonStreamGroup(
                addonName = embeddedStreams.first().addonName,
                addonId = "embedded",
                streams = embeddedStreams,
                isLoading = false,
            )
            val presentedGroup = StreamBadgePresentation.apply(
                groups = listOf(group),
                rules = streamBadgeRules,
            ).firstOrNull() ?: group
            val finalGroups = listOfNotNull(downloadedGroup, cloudGroup, presentedGroup)
            _uiState.value = StreamsUiState(
                requestToken = requestToken,
                groups = finalGroups,
                autoPlayDecided = true,
                activeAddonIds = finalGroups.map { it.addonId }.toSet(),
                isAnyLoading = false,
            )
            return
        }

        val isNativeServerRequest = ServerStreams.isNativeRequest(videoId)
        val serverSources = ServerStreams.sources(type, videoId, season, episode, forceRefresh, debridSettings)
        val preferredGroupIds = serverSources.filter { it.preferred }.mapTo(mutableSetOf()) { it.addonId }
        val installedAddons = if (isNativeServerRequest) emptyList() else AddonRepository.uiState.value.addons.enabledAddons()
        val pluginScrapers = if (AppFeaturePolicy.pluginsEnabled && !isNativeServerRequest) {
            PluginRepository.getEnabledScrapersForType(type)
        } else {
            emptyList()
        }
        val pluginProviderGroups = pluginScrapers.toPluginProviderGroups(
            repositories = pluginUiState.repositories,
            groupByRepository = pluginUiState.groupStreamsByRepository,
        )
        // Built-in sources are searched on play, so a title can play even with no addon installed.
        val usenetSource = if (isNativeServerRequest) null else UsenetStreamSource.create(type, videoId, season, episode, parentMetaId)

        fun showOnlyDownloadedOrEmpty(reason: StreamsEmptyStateReason, logMessage: String) {
            val localGroups = listOfNotNull(downloadedGroup, cloudGroup)
            _uiState.value = if (localGroups.isNotEmpty()) {
                StreamsUiState(
                    requestToken = requestToken,
                    groups = localGroups,
                    activeAddonIds = localGroups.map { it.addonId }.toSet(),
                    isAnyLoading = false,
                    autoPlayDecided = true,
                )
            } else {
                InAppLogger.warn("Streams/StreamsRepository", logMessage)
                StreamsUiState(
                    requestToken = requestToken,
                    isAnyLoading = false,
                    emptyStateReason = reason,
                    autoPlayDecided = true,
                )
            }
        }

        val mewExtras = mewStreamSearchExtras(
            type = type,
            videoId = videoId,
            parentMetaId = parentMetaId,
            parentMetaType = parentMetaType,
            season = season,
            episode = episode,
            searchTitle = searchTitle,
            groupByRepository = pluginUiState.groupStreamsByRepository,
        )
        val preferredCloudStreamGroupAddonId = routeProviderId?.let { providerId ->
            mewExtras.cloudStreamGroups.firstOrNull { group ->
                group.providerId == providerId ||
                    group.providers.any { target -> target.providerId == providerId }
            }?.addonId
        }
        if (installedAddons.isEmpty() && pluginProviderGroups.isEmpty() && serverSources.isEmpty() && usenetSource == null && mewExtras.isEmpty) {
            showOnlyDownloadedOrEmpty(
                StreamsEmptyStateReason.NoAddonsInstalled,
                "No stream addons or plugin scrapers installed for type=$type id=$videoId",
            )
            return
        }

        val streamAddons = installedAddons
            .mapNotNull { addon ->
                val manifest = addon.manifest ?: return@mapNotNull null
                if (!manifest.supportsStream(type, videoId)) return@mapNotNull null

                InstalledStreamAddonTarget(
                    addonName = addon.displayTitle.ifBlank { manifest.name },
                    addonId = addon.streamAddonInstanceId(manifest.id),
                    manifest = manifest,
                    manifestUrl = addon.manifestUrl,
                )
            }

        log.d { "Found ${streamAddons.size} addons for stream type=$type id=$videoId" }
        InAppLogger.info(
            "Streams/StreamsRepository",
            "Found addons=${streamAddons.size} pluginGroups=${pluginProviderGroups.size} pluginScrapers=${pluginScrapers.size} " +
                "for type=$type id=$videoId",
        )

        if (streamAddons.isEmpty() && pluginProviderGroups.isEmpty() && serverSources.isEmpty() && usenetSource == null && mewExtras.isEmpty) {
            showOnlyDownloadedOrEmpty(
                StreamsEmptyStateReason.NoCompatibleAddons,
                "No compatible stream addon/plugin for type=$type id=$videoId",
            )
            return
        }

        // Initialise loading placeholders
        val searchTargets = StreamSearchTargets(
            type = type,
            videoId = videoId,
            season = season,
            episode = episode,
            streamAddons = streamAddons,
            serverSources = serverSources,
            pluginProviderGroups = pluginProviderGroups,
            usenetSource = usenetSource,
            mewExtras = mewExtras,
        )
        val installedAddonOrder = BuiltInUsenetOrder.sourceOrder(
            addonNames = streamAddons.map { it.addonName },
            addonUrls = streamAddons.map { it.manifestUrl },
            usenetName = usenetSource?.addonName,
            addonsAbove = UsenetRepository.sources().addonsAbove,
        )
        val placeholderGroups = StreamAutoPlaySelector.orderAddonStreams(streamAddons.map { addon ->
            AddonStreamGroup(
                addonName = addon.addonName,
                addonId = addon.addonId,
                streams = emptyList(),
                isLoading = true,
            )
        } + pluginProviderGroups.map { providerGroup ->
            AddonStreamGroup(
                addonName = providerGroup.addonName,
                addonId = providerGroup.addonId,
                streams = emptyList(),
                isLoading = true,
            )
        } + serverSources.map { it.loadingGroup() } + listOfNotNull(usenetSource?.loadingGroup()) + mewExtras.loadingGroups(),
            installedAddonOrder, preferredGroupIds)
        val initialGroups = listOfNotNull(downloadedGroup, cloudGroup) + placeholderGroups
        val isInitiallyLoading = initialGroups.any { it.isLoading }
        _uiState.value = StreamsUiState(
            requestToken = requestToken,
            groups = initialGroups,
            activeAddonIds = initialGroups.map { it.addonId }.toSet(),
            isAnyLoading = isInitiallyLoading,
            emptyStateReason = null,
            isDirectAutoPlayFlow = isDirectAutoPlayFlow,
            autoPlayDecided = true,
            showDirectAutoPlayOverlay = isDirectAutoPlayFlow,
            preferredCloudStreamGroupAddonId = preferredCloudStreamGroupAddonId,
            preferredCloudStreamProviderAddonId = routeProviderId?.let(::cloudStreamAddonId),
        )

        val badges = DeferredStreamBadges(scope, streamBadgeRules) { matched ->
            _uiState.update { current ->
                val groups = StreamBadgePresentation.merge(current.groups, matched)
                if (groups === current.groups) current else current.copy(groups = groups)
            }
        }
        deferredBadges = badges

        activeJob = scope.launch {
            val pluginRemainingByAddonId = pluginProviderGroups
                .associate { it.addonId to it.scrapers.size }
                .toMutableMap()
            val pluginFirstErrorByAddonId = mutableMapOf<String, String>()

            val installedAddonNames = installedAddonOrder.toSet()
            val installedAddonIds = streamAddons.map { it.addonId }.toSet()
            val autoPlayAddonIds = installedAddonIds + listOfNotNull(usenetSource?.addonId)
            var autoSelectTriggered = false
            var timeoutElapsed = false
            // Preferred-group loading as of the previous evaluation, so the
            // re-evaluation right after it finishes is recognisable (the
            // binge exact-match check is allowed to run then, see below).
            var preferredGroupWasLoading = false
            val smartRuntime = smartRuntimeSeconds(type, parentMetaId, videoId, season, episode)
            fun smartRanking(): SmartAutoPlayRanking? = smartDevice?.let { device ->
                SmartStreamRanking.rankForAutoPlay(
                    streams = _uiState.value.groups.flatMap { it.streams },
                    settings = smartSettings,
                    device = device,
                    debridEnabled = debridSettings.canResolvePlayableLinks,
                    runtimeSeconds = smartRuntime,
                    preferredBingeGroup = persistedBingeGroup,
                    // Both ids: the group id covers per-provider groups, the
                    // provider id covers grouped streams (see compute()).
                    preferredAddonIds = setOfNotNull(
                        preferredCloudStreamGroupAddonId,
                        routeProviderId?.let(::cloudStreamAddonId),
                    ),
                )
            }

            fun smartEvaluation(ranking: SmartAutoPlayRanking): StreamAutoPlayEvaluation {
                val ready = ranking.ranked.map { it.stream }
                return StreamAutoPlayEvaluation(stream = ready.firstOrNull(), readyStreams = ready)
            }

            fun evaluateAutoPlayRanked(bingeGroupOnly: Boolean): StreamAutoPlayEvaluation =
                if (smartAutoPlay && !bingeGroupOnly) {
                    smartRanking()?.let(::smartEvaluation) ?: StreamAutoPlayEvaluation()
                } else StreamAutoPlaySelector.evaluateAutoPlayStream(
                    streams = _uiState.value.groups.autoPlayStreams(
                        cloudStreamFirst = cloudStreamRouteAutoPlay,
                        preferredAddonId = _uiState.value.preferredCloudStreamGroupAddonId,
                    ),
                    mode = autoPlayMode,
                    regexPattern = playerSettings.streamAutoPlayRegex,
                    source = playerSettings.streamAutoPlaySource,
                    installedAddonNames = installedAddonNames,
                    selectedAddons = playerSettings.streamAutoPlaySelectedAddons,
                    selectedPlugins = playerSettings.streamAutoPlaySelectedPlugins,
                    preferredBingeGroup = persistedBingeGroup,
                    preferBingeGroupInSelection = persistedBingeGroup != null,
                    bingeGroupOnly = bingeGroupOnly,
                    debridEnabled = debridSettings.canResolvePlayableLinks,
                    activeResolverProviderId = debridSettings.activeResolverProviderId,
                )

            fun evaluateAutoPlay(bingeGroupOnly: Boolean = false): StreamAutoPlayEvaluation =
                evaluateAutoPlayRanked(bingeGroupOnly).withSessionFailedSourcesLast() // Mew hook

            fun settleAutoPlay(evaluation: StreamAutoPlayEvaluation) {
                if (autoSelectTriggered) return
                autoSelectTriggered = true
                _uiState.update { current ->
                    if (evaluation.stream == null) {
                        current.copy(
                            autoPlayStream = null,
                            autoPlayCandidates = emptyList(),
                            isDirectAutoPlayFlow = false,
                            showDirectAutoPlayOverlay = false,
                        )
                    } else {
                        current.copy(
                            autoPlayStream = evaluation.stream,
                            autoPlayCandidates = evaluation.readyStreams,
                        )
                    }
                }
            }

            fun updateAutoPlayAfterStreamsChanged() {
                if (!isDirectAutoPlayFlow || autoSelectTriggered) return

                // Snapshot preferred-group loading for this evaluation, then
                // remember it for the next one. The binge exact-match check
                // below may settle only when the opened CS group is not
                // loading -- including on this preferred-finish re-evaluation
                // even if the timeout flipped in the meantime (exact-match
                // only; general settling keeps its existing timeout rules).
                val preferredLoadingNow = _uiState.value.groups
                    .isPreferredCloudStreamGroupLoading(
                        _uiState.value.preferredCloudStreamGroupAddonId,
                    )
                val runBingeExactMatch = shouldRunBingeExactMatchCheck(
                    hasPersistedBingeGroup = persistedBingeGroup != null,
                    timeoutElapsed = timeoutElapsed,
                    preferredGroupLoading = preferredLoadingNow,
                    preferredGroupWasLoading = preferredGroupWasLoading,
                )
                preferredGroupWasLoading = preferredLoadingNow

                // Try binge group + filename first (most precise), then infoHash
                if (runBingeExactMatch) {
                    val allStreams = _uiState.value.groups.flatMap { it.streams }
                    // Filename match
                    if (persistedFilename != null) {
                        val nextFilename = run {
                            val extracted = FilenameEpisodeMatcher.extractSeasonEpisode(persistedFilename)
                            if (extracted != null) {
                                FilenameEpisodeMatcher.buildNextFilename(
                                    persistedFilename, extracted.first, extracted.second, season, episode ?: 0
                                ) ?: persistedFilename
                            } else persistedFilename
                        }
                        val bingeAndFilename = allStreams.firstOrNull { stream ->
                            stream.behaviorHints.bingeGroup == persistedBingeGroup &&
                                FilenameEpisodeMatcher.matches(stream.behaviorHints.filename, nextFilename)
                        }
                        if (bingeAndFilename != null) {
                            settleAutoPlay(StreamAutoPlayEvaluation(bingeAndFilename, allStreams))
                            return
                        }
                    }
                    // InfoHash match (fallback when filename didn't match or was null)
                    if (persistedInfoHash != null) {
                        val bingeAndInfoHash = allStreams.firstOrNull { stream ->
                            stream.behaviorHints.bingeGroup == persistedBingeGroup &&
                                stream.infoHash?.equals(persistedInfoHash, ignoreCase = true) == true
                        }
                        if (bingeAndInfoHash != null) {
                            settleAutoPlay(StreamAutoPlayEvaluation(bingeAndInfoHash, allStreams))
                            return
                        }
                    }
                }

                // INSTANT priority-safe settle: a verified stream from the opened
                // CS provider wins immediately, ahead of sibling providers still
                // loading, the CS minimum wait, timeout fallback and Smart's
                // all-loaded gate. Never settles on another provider.
                val preferredAddonIds = setOfNotNull(
                    _uiState.value.preferredCloudStreamGroupAddonId,
                    _uiState.value.preferredCloudStreamProviderAddonId,
                )
                if (preferredAddonIds.isNotEmpty()) {
                    val instantEvaluation = evaluateAutoPlay()
                    if (
                        shouldSettleInstantlyOnPreferredStream(
                            preferredAddonIds = preferredAddonIds,
                            groups = _uiState.value.groups,
                            winnerAddonId = instantEvaluation.stream?.addonId,
                        )
                    ) {
                        settleAutoPlay(instantEvaluation)
                        return
                    }
                }

                if (smartAutoPlay) {
                    val ranking = smartRanking() ?: return
                    val groups = _uiState.value.groups.filterNot { it.isLocalDownload }
                    _uiState.update { current ->
                        current.copy(
                            smartAutoPlaySearch = SmartAutoPlaySearch(
                                loadedSources = groups.count { !it.isLoading },
                                totalSources = groups.size,
                                candidateSummary = ranking.ranked.firstOrNull()?.info?.summary(instantLabel = null),
                            ),
                        )
                    }
                    val allLoaded = groups.none { it.isLoading }
                    // Past the wait, still do not settle while the opened CS
                    // provider is loading; its publish re-evaluates with
                    // timeoutElapsed still set. The wait stays finite (the
                    // 360s provider timeout sits inside the concurrency-8
                    // gate, so queue time can add beyond it).
                    val preferredGroupLoading = groups.isPreferredCloudStreamGroupLoading(
                        _uiState.value.preferredCloudStreamGroupAddonId,
                    )
                    when {
                        allLoaded -> settleAutoPlay(smartEvaluation(ranking))
                        timeoutElapsed && ranking.ranked.isNotEmpty() && !preferredGroupLoading ->
                            settleAutoPlay(smartEvaluation(ranking))
                    }
                    return
                }

                val earlyEvaluation = when {
                    timeoutElapsed -> evaluateAutoPlay()
                    persistedBingeGroup != null -> evaluateAutoPlay(bingeGroupOnly = true)
                    else -> null
                }
                // Early (timeout/binge) evaluation must not settle on another
                // provider while the opened CS group is still loading.
                if (
                    earlyEvaluation?.stream != null &&
                        !_uiState.value.groups.isPreferredCloudStreamGroupLoading(
                            _uiState.value.preferredCloudStreamGroupAddonId,
                        )
                ) {
                    settleAutoPlay(earlyEvaluation)
                    return
                }

                // Nothing left can produce a stream: do not keep the overlay up.
                // This deliberately does not cancel still-loading CS groups: the
                // Streams list keeps filling behind the fallback, and only leaving
                // the route calls cancelLoading().
                val groupsNow = _uiState.value.groups
                if (
                    shouldAbandonAutoPlay(
                        groups = groupsNow,
                        timeoutElapsed = timeoutElapsed,
                        preferredCloudStreamGroupAddonId = _uiState.value.preferredCloudStreamGroupAddonId,
                    )
                ) {
                    val evaluation = evaluateAutoPlay()
                    if (evaluation.stream == null) {
                        groupsNow.firstNotNullOfOrNull(AddonStreamGroup::error)?.let { reason ->
                            log.w { "auto-play gave up: $reason" }
                        }
                        settleAutoPlay(evaluation)
                        return
                    }
                }

                if (
                    _uiState.value.groups.areAutoPlaySourcesLoaded(
                        source = playerSettings.streamAutoPlaySource,
                        installedAddonIds = autoPlayAddonIds,
                        cloudStreamSettled = _uiState.value.groups.hasSettledCloudStreamGroup(),
                        preferredCloudStreamGroupAddonId = _uiState.value.preferredCloudStreamGroupAddonId,
                    )
                ) {
                    settleAutoPlay(evaluateAutoPlay())
                }
            }

            fun presentStreamGroup(group: AddonStreamGroup): AddonStreamGroup {
                // Results held from earlier predate releases tried since: label and arrange them again.
                val arrangedGroup = UsenetPlayback.arrangeOutcomes(group)
                val badgeGroup = badges.present(arrangedGroup) { stream ->
                    DebridStreamPresentation.rendersBadges(stream, debridSettings)
                }
                return DebridStreamPresentation.apply(
                    groups = listOf(badgeGroup),
                    settings = debridSettings,
                ).firstOrNull() ?: badgeGroup
            }

            // Mew: results arrive from several coroutines, so the bookkeeping is atomic. The
            // prepared streams are kept so a later publish of the same group (a CloudStream
            // grouped provider publishes a partial, then the merged final group built from the raw
            // links) does not put the unprepared links back while their keys count as prepared.
            fun StreamItem.debridPrepareKey(): String = url ?: infoHash ?: streamLabel
            val preparedDebridKeys = MutableStateFlow<Set<String>>(emptySet())
            val preparedDebridStreams = MutableStateFlow<Map<String, StreamItem>>(emptyMap())
            fun prepareDebridIncrementally(sourceGroups: List<AddonStreamGroup>) {
                val debridEligibleGroupIds = installedAddonIds +
                    sourceGroups.filter { it.isCloudStreamGroup }.map { it.addonId }
                val candidates = sourceGroups
                    .filter { it.addonId in debridEligibleGroupIds }
                    .flatMap { it.streams }
                var claimed: Set<String> = emptySet()
                preparedDebridKeys.update { prepared ->
                    claimed = candidates.map { it.debridPrepareKey() }.filterNot { it in prepared }.toSet()
                    prepared + claimed
                }
                val streamsToPrepare = candidates
                    .filter { it.debridPrepareKey() in claimed }
                    .distinctBy { it.debridPrepareKey() }
                if (streamsToPrepare.isEmpty()) return
                launch {
                    DirectDebridStreamPreparer.prepare(
                        streams = streamsToPrepare,
                        season = season,
                        episode = episode,
                        playerSettings = playerSettings,
                        installedAddonNames = installedAddonNames,
                    ) { original, prepared ->
                        preparedDebridStreams.update { it + (original.debridPrepareKey() to prepared) }
                        _uiState.update { current ->
                            val currentEligibleIds = installedAddonIds +
                                current.groups.filter { it.isCloudStreamGroup }.map { it.addonId }
                            current.copy(
                                groups = DirectDebridStreamPreparer.replacePreparedStream(
                                    groups = current.groups,
                                    original = original,
                                    prepared = prepared,
                                    eligibleGroupIds = currentEligibleIds,
                                ),
                            )
                        }
                        updateAutoPlayAfterStreamsChanged()
                    }
                }
            }

            fun publishAddonGroup(incoming: AddonStreamGroup) {
                val prepared = preparedDebridStreams.value
                val group = if (prepared.isEmpty()) {
                    incoming
                } else {
                    incoming.copy(streams = incoming.streams.map { prepared[it.debridPrepareKey()] ?: it })
                }
                _uiState.update { current ->
                    val updated = StreamAutoPlaySelector.orderAddonStreams(
                        groups = current.groups.map { currentGroup ->
                            if (currentGroup.addonId == group.addonId) group else currentGroup
                        },
                        installedOrder = installedAddonOrder,
                        preferredGroupIds = preferredGroupIds,
                    )
                    val anyLoading = updated.any { it.isLoading }
                    current.copy(
                        groups = updated,
                        isAnyLoading = anyLoading,
                        emptyStateReason = updated.toEmptyStateReason(anyLoading),
                    )
                }
                val preferredIds = setOfNotNull(preferredCloudStreamGroupAddonId, routeProviderId?.let(::cloudStreamAddonId))
                if (group.addonId in preferredIds && group.streams.isNotEmpty()) {
                    prepareDebridIncrementally(listOf(group))
                }
                updateAutoPlayAfterStreamsChanged()
            }

            updateAutoPlayAfterStreamsChanged()

            val timeoutJob = if (smartAutoPlay) {
                val timeoutSeconds = playerSettings.streamAutoPlayTimeoutSeconds
                val maxWaitMs = when {
                    timeoutSeconds <= 0 -> 0L
                    timeoutSeconds == Int.MAX_VALUE -> SMART_AUTOPLAY_UNLIMITED_WAIT_MS
                    else -> timeoutSeconds * 1_000L
                }
                launch {
                    delay(maxWaitMs)
                    timeoutElapsed = true
                    updateAutoPlayAfterStreamsChanged()
                }
            } else if (isDirectAutoPlayFlow) {
                val timeoutSeconds = playerSettings.streamAutoPlayTimeoutSeconds
                val isUnlimitedTimeout = timeoutSeconds == Int.MAX_VALUE
                // Timeout semantics:
                // - unlimited (Int.MAX_VALUE): timeoutElapsed immediately, full select on
                //   each response, with a 60s hard fallback to the stream picker
                // - otherwise: wait the configured delay, then stop waiting. A CS direct
                //   flow waits at least 10s because CS providers commonly take 1.5-20s.
                if (isUnlimitedTimeout) {
                    timeoutElapsed = true
                    updateAutoPlayAfterStreamsChanged()
                    launch {
                        delay(60_000L)
                        // Same rule as the other timeout settles: not while the
                        // opened CS provider is still loading; its publish (or
                        // the final settle after the search) will re-evaluate.
                        if (
                            !autoSelectTriggered &&
                                !_uiState.value.groups.isPreferredCloudStreamGroupLoading(
                                    _uiState.value.preferredCloudStreamGroupAddonId,
                                )
                        ) {
                            settleAutoPlay(evaluateAutoPlay())
                        }
                    }
                } else {
                    val waitMs = autoPlayWaitMs(
                        timeoutSeconds = timeoutSeconds,
                        cloudStreamDirect = cloudStreamRouteAutoPlay,
                    )
                    if (waitMs <= 0L) {
                        timeoutElapsed = true
                        updateAutoPlayAfterStreamsChanged()
                        null
                    } else {
                        launch {
                            delay(waitMs)
                            timeoutElapsed = true
                            updateAutoPlayAfterStreamsChanged()
                        }
                    }
                }
            } else {
                null
            }

            StreamSearchSessions.search(
                profileId = ProfileRepository.activeProfileId,
                targets = searchTargets,
                forceRefresh = forceRefresh,
            ).collect { completion ->
                when (completion) {
                    is StreamLoadCompletion.Addon -> {
                        val result = completion.group
                        publishAddonGroup(presentStreamGroup(result))
                    }

                    is StreamLoadCompletion.PluginScraper -> {
                        val remaining = (pluginRemainingByAddonId[completion.addonId] ?: 1) - 1
                        pluginRemainingByAddonId[completion.addonId] = remaining.coerceAtLeast(0)
                        if (!completion.error.isNullOrBlank() && pluginFirstErrorByAddonId[completion.addonId].isNullOrBlank()) {
                            pluginFirstErrorByAddonId[completion.addonId] = completion.error
                        }

                        _uiState.update { current ->
                            val updated = StreamAutoPlaySelector.orderAddonStreams(
                                groups = current.groups.map { group ->
                                    if (group.addonId != completion.addonId) {
                                        group
                                    } else {
                                        val mergedStreams = if (completion.streams.isEmpty()) {
                                            group.streams
                                        } else {
                                            (group.streams + StreamBadgePresentation.applyToStreams(completion.streams, streamBadgeRules))
                                                .sortedForGroupedDisplay()
                                        }
                                        val stillLoading = remaining > 0
                                        val finalError = if (mergedStreams.isEmpty() && !stillLoading) {
                                            pluginFirstErrorByAddonId[completion.addonId]
                                        } else {
                                            null
                                        }
                                        group.copy(
                                            streams = mergedStreams,
                                            isLoading = stillLoading,
                                            error = finalError,
                                        )
                                    }
                                },
                                installedOrder = installedAddonOrder,
                                preferredGroupIds = preferredGroupIds,
                            )
                            val anyLoading = updated.any { it.isLoading }
                            current.copy(
                                groups = updated,
                                isAnyLoading = anyLoading,
                                emptyStateReason = updated.toEmptyStateReason(anyLoading),
                            )
                        }
                        updateAutoPlayAfterStreamsChanged()
                    }

                }
            }

            // A search dropped before it finished leaves its remaining sources without a result.
            _uiState.update { it.withoutPendingGroups() }

            // Final pass catches non-preferred groups; preferred was already prepared
            // incrementally on publish (deduped by preparedDebridKeys).
            prepareDebridIncrementally(_uiState.value.groups)

            if (isDirectAutoPlayFlow && !autoSelectTriggered) {
                settleAutoPlay(evaluateAutoPlay())
            }
            InAppLogger.info(
                "Streams/StreamsRepository",
                "Finished loading streams type=$type id=$videoId groups=${_uiState.value.groups.size} streams=${_uiState.value.groups.sumOf { it.streams.size }}",
            )
            timeoutJob?.cancel()
        }
    }

    fun selectFilter(addonId: String?) {
        _uiState.update { it.copy(selectedFilter = addonId) }
    }

    fun consumeAutoPlay() {
        activeRequestKey = null
        _uiState.update {
            it.copy(
                autoPlayStream = null,
                autoPlayCandidates = emptyList(),
                isDirectAutoPlayFlow = false,
                showDirectAutoPlayOverlay = false,
            )
        }
    }

    fun skipAutoPlayStream(stream: StreamItem): Boolean {
        var hasNext = false
        _uiState.update { current ->
            val failedIndex = current.autoPlayCandidates.indexOf(stream)
            val remaining = if (failedIndex >= 0) {
                current.autoPlayCandidates.drop(failedIndex + 1)
            } else {
                current.autoPlayCandidates.drop(1)
            }
            hasNext = remaining.isNotEmpty()
            current.copy(
                autoPlayStream = remaining.firstOrNull(),
                autoPlayCandidates = remaining,
                isDirectAutoPlayFlow = remaining.isNotEmpty(),
                showDirectAutoPlayOverlay = remaining.isNotEmpty(),
                overlayMessage = null,
            )
        }
        return hasNext
    }

    fun cancelLoading() {
        PluginRepository.setLocalPluginSearchPaused(true)
        activeJob?.cancel()
        activeJob = null
        // This hands over to playback: badges wait so they don't slow its start.
        deferredBadges?.pause()
        // Groups still loading were stopped, so the list is partial: the next load for the
        // same title must search (or rejoin the shared session) instead of keeping it.
        if (_uiState.value.groups.any { it.isLoading }) activeRequestKey = null // Mew hook
        _uiState.update { current ->
            val updatedGroups = current.groups.map { group ->
                if (group.isLoading) group.copy(isLoading = false) else group
            }
            current.copy(
                groups = updatedGroups,
                isAnyLoading = false,
                // Leaving the list or starting playback must not leave a pending
                // auto-play overlay behind (it would spin forever on re-entry).
                isDirectAutoPlayFlow = false,
                showDirectAutoPlayOverlay = false,
                autoPlayStream = null,
                autoPlayCandidates = emptyList(),
                emptyStateReason = if (updatedGroups.isEmpty()) {
                    current.emptyStateReason
                } else {
                    updatedGroups.toEmptyStateReason(anyLoading = false)
                },
            )
        }
    }

    fun clear() {
        PluginRepository.setLocalPluginSearchPaused(true)
        activeJob?.cancel()
        activeJob = null
        deferredBadges?.cancel()
        deferredBadges = null
        activeRequestKey = null
        _uiState.value = StreamsUiState()
    }

    fun setOverlayVisible(visible: Boolean, message: String? = null) {
        _uiState.update { it.copy(showDirectAutoPlayOverlay = visible, overlayMessage = message) }
    }

    private fun findDownloadedStreamGroup(
        type: String,
        videoId: String,
        parentMetaId: String?,
        season: Int?,
        episode: Int?,
    ): AddonStreamGroup? {
        DownloadsRepository.ensureLoaded()
        val downloadedItem = DownloadsRepository.findPlayableDownload(
            parentMetaId = parentMetaId ?: videoId,
            seasonNumber = season,
            episodeNumber = episode,
            videoId = videoId,
        ) ?: return null
        val localUri = DownloadsRepository.playableLocalFileUri(downloadedItem) ?: return null

        val streamTitle = downloadedItem.streamTitle.ifBlank { downloadedItem.displayTitle() }
        val streamSubtitle = downloadedItem.streamSubtitle
            ?: downloadedItem.providerName.takeIf { it.isNotBlank() }
        val streamItem = StreamItem(
            name = streamTitle,
            title = downloadedItem.episodeTitle ?: downloadedItem.title,
            description = streamSubtitle,
            url = localUri,
            // StreamDestination forwards this name to the player as its provider label.
            addonName = runBlocking { getString(Res.string.provider_downloaded) },
            addonId = DOWNLOADED_ADDON_ID,
            streamType = type,
            behaviorHints = StreamBehaviorHints(
                videoSize = downloadedItem.totalBytes?.takeIf { it > 0L } ?: downloadedItem.downloadedBytes,
            ),
            externalSubtitles = DownloadSubtitles.localSubtitles(localUri),
        )
        return AddonStreamGroup(
            addonName = DOWNLOADED_ADDON_ID,
            addonId = DOWNLOADED_ADDON_ID,
            streams = listOf(streamItem),
            isLoading = false,
        )
    }
}

private const val SMART_AUTOPLAY_UNLIMITED_WAIT_MS = 60_000L
