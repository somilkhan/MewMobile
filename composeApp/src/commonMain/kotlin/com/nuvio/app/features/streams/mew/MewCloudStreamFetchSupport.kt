package com.nuvio.app.features.streams

// Mew: CloudStream stream resolution, title matching and episode mapping.
// Kept out of the upstream StreamFetchSupport.kt (same package, so callers are
// unchanged) to keep luq merges conflict-free. See MEW_INTEGRATION.md.

import com.nuvio.app.features.player.DeviceLanguagePreferences
import co.touchlab.kermit.Logger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import com.nuvio.app.features.cloudstream.CloudStreamLoadItem
import com.nuvio.app.features.cloudstream.CloudStreamRouteData
import com.nuvio.app.features.cloudstream.CloudStreamEpisode
import com.nuvio.app.features.cloudstream.CloudStreamPluginItem
import com.nuvio.app.features.cloudstream.CloudStreamPlatformRuntime
import com.nuvio.app.features.cloudstream.CloudStreamRepository
import com.nuvio.app.features.cloudstream.CloudStreamSearchItem
import com.nuvio.app.features.cloudstream.CloudStreamSearchRouteIndex
import com.nuvio.app.features.cloudstream.CloudStreamTvType
import com.nuvio.app.features.cloudstream.isCloudStreamDiscoveryAllowed
import com.nuvio.app.features.cloudstream.isPermanentCloudStreamLoadFailure
import com.nuvio.app.features.cloudstream.CloudStreamPlaybackSource
import com.nuvio.app.features.cloudstream.parseCloudStreamRouteId
import com.nuvio.app.features.cloudstream.sha256Hex
import com.nuvio.app.features.cloudstream.sortCloudStreamEpisodes
import com.nuvio.app.features.cloudstream.toStreamItem
import com.nuvio.app.features.details.MetaDetailsRepository
import com.nuvio.app.features.tmdb.TmdbSettingsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull

private val cloudStreamFetchLog = Logger.withTag("CloudStreamFetch")
private val cloudStreamProviderScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

internal data class CloudStreamProviderTarget(
    val providerId: String,
    val providerName: String,
    val repositoryUrl: String,
    val directData: String? = null,
    /**
     * True when [directData] is the details (load) route the user opened rather than
     * playback data (a movie's dataUrl or an episode's data). UPSTREAM never passes the
     * load URL to loadLinks; it always resolves load() first and uses LoadResponse.dataUrl.
     */
    val directDataIsDetailsRoute: Boolean = false,
)

internal data class CloudStreamProviderGroup(
    val addonId: String,
    val addonName: String,
    val providerId: String,
    val directData: String? = null,
    val providers: List<CloudStreamProviderTarget> = emptyList(),
    val directDataIsDetailsRoute: Boolean = false,
)

internal data class CloudStreamSearchRequest(
    val title: String,
    val aliases: List<String> = emptyList(),
    val type: String,
    val year: Int?,
    val season: Int?,
    val episode: Int?,
    val episodeTitle: String? = null,
    val externalId: String? = null,
    val genres: List<String> = emptyList(),
    /**
     * Provider/route identity (`providerId:dataHash`) so a cached search or
     * session cannot be reused across different CloudStream providers.
     */
    val routeIdentity: String? = null,
) {
    val titleCandidates: List<String> =
        (listOf(title) + aliases)
            .mapNotNull { candidate -> candidate.trim().takeIf(String::isNotBlank) }
            .distinctBy { candidate -> candidate.normalizedCloudStreamSearchTitle() }

    val cacheKey: String =
        "${type.trim().lowercase()}::${titleCandidates.joinToString("|") { it.lowercase() }}::" +
            "${year ?: ""}::${season ?: ""}::${episode ?: ""}::${episodeTitle.orEmpty().trim().lowercase()}::" +
            "${externalId.orEmpty().lowercase()}::${genres.joinToString(",") { it.trim().lowercase() }}::" +
            routeIdentity.orEmpty()
}

internal fun cloudStreamAddonId(providerId: String): String =
    "cloudstream:${sha256Hex(providerId.encodeToByteArray()).take(16)}"

private val genericCloudStreamFailureMessages = setOf(
    "CloudStream episode not found",
    "No links found",
    "CloudStream search title is unavailable",
)

/**
 * Keeps the first meaningful provider failure: a later generic "nothing matched"
 * error must not hide the root cause, and cancellation-derived exceptions
 * (including internal timeouts) are never stored.
 */
internal fun recordCloudStreamFailure(current: Throwable?, candidate: Throwable?): Throwable? {
    if (candidate == null || candidate is CancellationException) return current
    if (current == null) return candidate
    val currentIsGeneric = current.isGenericCloudStreamFailure()
    val candidateIsGeneric = candidate.isGenericCloudStreamFailure()
    return if (currentIsGeneric && !candidateIsGeneric) candidate else current
}

private fun Throwable.isGenericCloudStreamFailure(): Boolean =
    this is IllegalStateException && message in genericCloudStreamFailureMessages

internal fun cloudStreamProviderGroupsForRequest(
    type: String,
    request: CloudStreamSearchRequest?,
    directRoute: CloudStreamRouteData? = null,
    groupByRepository: Boolean = false,
    directRouteIsDetailsRoute: Boolean = false,
): List<CloudStreamProviderGroup> {
    TmdbSettingsRepository.ensureLoaded()
    if (!isCloudStreamDiscoveryAllowed(TmdbSettingsRepository.snapshot().enabled)) {
        return emptyList()
    }
    CloudStreamRepository.initialize()
    val state = CloudStreamRepository.uiState.value
    val repositoryNames = state.repositories.associate { repository ->
        repository.manifest.sourceUrl.trimEnd('/') to repository.manifest.name
    }
    val targets = orderCloudStreamProviders(
        plugins = state.plugins,
        type = type,
        request = request,
        directRoute = directRoute,
        preferredLanguages = DeviceLanguagePreferences.preferredLanguageCodes(),
    )
        .map { plugin ->
            CloudStreamProviderTarget(
                providerId = plugin.metadata.id.value,
                providerName = plugin.metadata.name.ifBlank { plugin.metadata.internalName },
                repositoryUrl = plugin.metadata.repositoryManifestUrl.trim().ifBlank {
                    plugin.metadata.id.value
                },
                directData = directRoute
                    ?.takeIf { route -> route.providerId == plugin.metadata.id.value }
                    ?.data,
                directDataIsDetailsRoute = directRouteIsDetailsRoute &&
                    directRoute?.providerId == plugin.metadata.id.value,
            )
        }
        .distinctBy(CloudStreamProviderTarget::providerId)

    if (!groupByRepository) {
        return targets.map { target ->
            CloudStreamProviderGroup(
                addonId = cloudStreamAddonId(target.providerId),
                addonName = target.providerName,
                providerId = target.providerId,
                directData = target.directData,
                directDataIsDetailsRoute = target.directDataIsDetailsRoute,
            )
        }
    }

    return targets
        .groupBy { target -> target.repositoryUrl.trimEnd('/') }
        .map { (repositoryUrl, providers) ->
            val repositoryName = repositoryNames[repositoryUrl]
                ?.takeIf { it.isNotBlank() }
                ?: repositoryUrl.substringAfter("://").substringBefore('/').ifBlank { "CloudStream" }
            val groupId = "cloudstream-repo:${sha256Hex(repositoryUrl.encodeToByteArray()).take(16)}"
            val firstProvider = providers.first()
            // The opened route's provider keeps its direct data as the preferred
            // sub-target even when the repository group has more providers.
            val preferredTarget = providers.preferredCloudStreamDirectTarget()
            CloudStreamProviderGroup(
                addonId = groupId,
                addonName = repositoryName,
                providerId = preferredTarget?.providerId ?: firstProvider.providerId,
                directData = preferredTarget?.directData
                    ?: firstProvider.directData.takeIf { providers.size == 1 },
                providers = providers.takeIf { providers.size > 1 }.orEmpty(),
                directDataIsDetailsRoute = (preferredTarget ?: firstProvider.takeIf { providers.size == 1 })
                    ?.directDataIsDetailsRoute == true,
            )
        }
}

/**
 * Route data that may be passed verbatim to loadLinks before any load(). A details route
 * (the load URL of the page the user opened) is not playback data: UPSTREAM resolves it via
 * load() and calls loadLinks with LoadResponse.dataUrl, which resolveFromRouteData does.
 * Without a search request that resolver cannot run, so the raw route stays the last resort.
 */
internal fun CloudStreamProviderGroup.rawLoadLinksDirectData(hasSearchRequest: Boolean): String? =
    directData?.takeUnless { directDataIsDetailsRoute && hasSearchRequest }

/** Details passes parentMetaId = meta.id, so a movie's videoId equal to it is the load route. */
internal fun isCloudStreamDetailsRoute(
    route: CloudStreamRouteData?,
    videoId: String,
    parentMetaId: String?,
): Boolean = route != null && videoId == parentMetaId

/** The opened route's provider inside a repository group, if it is present. */
internal fun List<CloudStreamProviderTarget>.preferredCloudStreamDirectTarget(): CloudStreamProviderTarget? =
    firstOrNull { target -> target.directData != null }
internal fun flattenCloudStreamProviderTasks(
    groups: List<CloudStreamProviderGroup>,
): List<CloudStreamProviderGroup> =
    groups.flatMap { group ->
        if (group.providers.isEmpty()) {
            listOf(group)
        } else {
            group.providers.map { target ->
                CloudStreamProviderGroup(
                    addonId = group.addonId,
                    addonName = group.addonName,
                    providerId = target.providerId,
                    directData = target.directData,
                    directDataIsDetailsRoute = target.directDataIsDetailsRoute,
                )
            }
        }
    }

private fun mergeGroupedCloudStreamResults(
    providerGroup: CloudStreamProviderGroup,
    providerResults: List<AddonStreamGroup>,
    isLoading: Boolean,
): AddonStreamGroup {
    val mergedStreams = providerResults
        .flatMap(AddonStreamGroup::streams)
        .distinctBy { stream -> "${stream.addonId}:${stream.url}" }
    return AddonStreamGroup(
        addonName = providerGroup.addonName,
        addonId = providerGroup.addonId,
        streams = mergedStreams,
        isLoading = isLoading,
        error = if (!isLoading && mergedStreams.isEmpty()) {
            providerResults.firstNotNullOfOrNull(AddonStreamGroup::error)
        } else {
            null
        },
    )
}

internal suspend fun resolveCloudStreamProviderStreams(
    providerGroup: CloudStreamProviderGroup,
    request: CloudStreamSearchRequest?,
    onPartial: (suspend (AddonStreamGroup) -> Unit)? = null,
): AddonStreamGroup {
    if (providerGroup.providers.size > 1) {
        val gate = Semaphore(CLOUDSTREAM_GROUPED_PROVIDER_CONCURRENCY)
        // The opened provider (directData) must take the first permit; behind three slow
        // siblings it waited for a slot and its partial result was published last.
        val orderedProviders = providerGroup.providers.sortedByDescending { it.directData != null }
        val preferredPartialRelay: (suspend (AddonStreamGroup) -> Unit)? = onPartial?.let { sink ->
            val relay: suspend (AddonStreamGroup) -> Unit = { childPartial ->
                sink(
                    mergeGroupedCloudStreamResults(
                        providerGroup = providerGroup,
                        providerResults = listOf(childPartial),
                        isLoading = true,
                    ),
                )
            }
            relay
        }
        return coroutineScope {
            val deferreds = orderedProviders.map { target ->
                async {
                    gate.withPermit {
                        resolveCloudStreamProviderStreams(
                            providerGroup = CloudStreamProviderGroup(
                                addonId = cloudStreamAddonId(target.providerId),
                                addonName = target.providerName,
                                providerId = target.providerId,
                                directData = target.directData,
                                directDataIsDetailsRoute = target.directDataIsDetailsRoute,
                            ),
                            request = request,
                            // The opened provider streams its links into this group as they
                            // arrive, so auto-play need not wait for its slowest extractor.
                            onPartial = preferredPartialRelay.takeIf { target.directData != null },
                        )
                    }
                }
            }
            val preferredIndex = orderedProviders.indexOfFirst { it.directData != null }
            val results = LinkedHashMap<Int, AddonStreamGroup>()
            if (preferredIndex >= 0 && onPartial != null) {
                val preferredResult = deferreds[preferredIndex].await()
                results[preferredIndex] = preferredResult
                val partial = mergeGroupedCloudStreamResults(
                    providerGroup = providerGroup,
                    providerResults = results.values.toList(),
                    isLoading = true,
                )
                if (partial.streams.isNotEmpty()) {
                    onPartial(partial)
                }
                deferreds.forEachIndexed { index, deferred ->
                    if (index == preferredIndex) return@forEachIndexed
                    results[index] = deferred.await()
                }
            } else {
                deferreds.awaitAll().forEachIndexed { index, group -> results[index] = group }
            }
            mergeGroupedCloudStreamResults(
                providerGroup = providerGroup,
                providerResults = results.values.toList(),
                isLoading = false,
            )
        }
    }

    val searchRequest = request?.takeIf { it.title.isNotBlank() }
    if (searchRequest == null && providerGroup.directData == null) {
        return providerGroup.toCloudStreamGroup(
            streams = emptyList(),
            error = "CloudStream search title is unavailable",
        )
    }

    // Third-party plugins can execute blocking code that ignores coroutine cancellation.
    // Run them in a detached supervisor and bound the wait with the chain timeout; on
    // timeout the task is cancelled and awaited for a bounded grace period (see below)
    // so the caller's semaphore permit is normally held until the task truly finishes.
    // Links reach the Streams screen as the provider's extractors emit them (UPSTREAM
    // RepoLinkGenerator callback), not only when loadLinks completes or times out.
    suspend fun loadLinksStreaming(linkData: String): List<CloudStreamPlaybackSource> {
        val partialSink = onPartial
            ?: return CloudStreamRepository.loadLinks(providerGroup.providerId, linkData).getOrThrow()
        return loadWithPartialPublishing(
            publish = { sources ->
                val streams = cloudStreamSourcesToStreamItems(
                    providerId = providerGroup.providerId,
                    providerName = providerGroup.addonName,
                    sources = sources,
                )
                if (streams.isNotEmpty()) {
                    partialSink(providerGroup.toCloudStreamGroup(streams = streams).copy(isLoading = true))
                }
            },
        ) { onProgress ->
            CloudStreamRepository.loadLinks(providerGroup.providerId, linkData, onProgress).getOrThrow()
        }
    }

    val providerTask = cloudStreamProviderScope.async {
        runCatchingUnlessCancelled {
            var lastError: Throwable? = null
            providerGroup.rawLoadLinksDirectData(hasSearchRequest = searchRequest != null)?.let { directData ->
                val directSources = runCatchingUnlessCancelled {
                    loadLinksStreaming(directData)
                }.onFailure { error -> lastError = recordCloudStreamFailure(lastError, error) }
                    .getOrNull()
                val directStreams = directSources?.let { sources ->
                    cloudStreamSourcesToStreamItems(
                        providerId = providerGroup.providerId,
                        providerName = providerGroup.addonName,
                        sources = sources,
                    )
                }.orEmpty()
                if (directStreams.isNotEmpty()) return@runCatchingUnlessCancelled directStreams
            }
            val activeSearchRequest = searchRequest
                ?: throw IllegalStateException("CloudStream search title is unavailable")
            suspend fun resolveMatch(
                match: CloudStreamSearchItem,
                allowProviderRankedFallback: Boolean,
                isUniqueTitleMatch: Boolean = false,
            ): List<StreamItem>? {
                val loaded = runCatchingUnlessCancelled {
                    CloudStreamRepository.load(providerGroup.providerId, match.data).getOrThrow()
                }.onFailure { error -> lastError = recordCloudStreamFailure(lastError, error) }
                    .getOrNull()
                    ?: return null
                if (!loaded.matchesCloudStreamRequest(
                        request = activeSearchRequest,
                        searchItem = match,
                        allowProviderRankedFallback = allowProviderRankedFallback,
                        isUniqueTitleMatch = isUniqueTitleMatch,
                    )
                ) {
                    cloudStreamFetchLog.d {
                        "cs-match-rejected provider=${providerGroup.addonName} " +
                            loaded.cloudStreamMatchDiagnostic(activeSearchRequest, match) +
                            " fallback=$allowProviderRankedFallback unique=$isUniqueTitleMatch"
                    }
                    return null
                }

                val linkData = loaded.linkDataForCloudStreamRequest(activeSearchRequest)
                if (linkData == null) {
                    lastError = recordCloudStreamFailure(lastError, IllegalStateException("CloudStream episode not found"))
                    return null
                }

                val sources = runCatchingUnlessCancelled {
                    loadLinksStreaming(linkData)
                }.onFailure { error -> lastError = recordCloudStreamFailure(lastError, error) }
                    .getOrNull()
                    ?: return null
                return cloudStreamSourcesToStreamItems(
                    providerId = providerGroup.providerId,
                    providerName = providerGroup.addonName,
                    sources = sources,
                ).takeIf { streams -> streams.isNotEmpty() }
                    ?: run {
                        lastError = recordCloudStreamFailure(lastError, IllegalStateException("No links found"))
                        null
                    }
            }

            suspend fun resolveFromRouteData(routeData: String): List<StreamItem>? {
                val loaded = runCatchingUnlessCancelled {
                    CloudStreamRepository.load(providerGroup.providerId, routeData).getOrThrow()
                }.onFailure { error -> lastError = recordCloudStreamFailure(lastError, error) }
                    .getOrNull()
                    ?: return null
                loaded.routeMismatchKind(activeSearchRequest)?.let { kind ->
                    // Providers legitimately rename titles, so this is a diagnostic
                    // only: kind and lengths, never the raw titles.
                    cloudStreamFetchLog.d {
                        "cs-route-unverified kind=$kind titleLength=${loaded.name.length} " +
                            "requestedTitleLength=${activeSearchRequest.title.length} " +
                            "loadedYearPresent=${(loaded.year ?: loaded.name.normalizedCloudStreamSearchTitle().trailingCloudStreamReleaseYear()) != null} " +
                            "requestedYearPresent=${activeSearchRequest.year != null} type=${activeSearchRequest.type}"
                    }
                }
                val linkData = loaded.linkDataForCloudStreamRequest(activeSearchRequest)
                if (linkData == null) {
                    lastError = recordCloudStreamFailure(lastError, IllegalStateException("CloudStream episode not found"))
                    return null
                }
                val sources = runCatchingUnlessCancelled {
                    loadLinksStreaming(linkData)
                }.onFailure { error -> lastError = recordCloudStreamFailure(lastError, error) }
                    .getOrNull()
                    ?: return null
                return cloudStreamSourcesToStreamItems(
                    providerId = providerGroup.providerId,
                    providerName = providerGroup.addonName,
                    sources = sources,
                ).takeIf { streams -> streams.isNotEmpty() }
                    ?: run {
                        lastError = recordCloudStreamFailure(lastError, IllegalStateException("No links found"))
                        null
                    }
            }

            // Some providers expect the loaded payload (e.g. a JSON link list)
            // in loadLinks rather than the search/detail URL, so the direct-data
            // fast path above cannot work for them. Resolve the exact route the
            // user opened through load() first, then loadLinks on its payload.
            providerGroup.directData?.let { directData ->
                resolveFromRouteData(directData)?.let {
                    return@runCatchingUnlessCancelled it
                }
            }

            val indexedRoutes = CloudStreamSearchRouteIndex.find(
                providerId = providerGroup.providerId,
                titles = activeSearchRequest.titleCandidates,
                type = activeSearchRequest.type,
                year = activeSearchRequest.year,
            )
            for (route in indexedRoutes) {
                resolveMatch(route, allowProviderRankedFallback = true)?.let {
                    return@runCatchingUnlessCancelled it
                }
            }

            activeSearchRequest.externalId?.let { externalId ->
                val loaded = runCatchingUnlessCancelled {
                    CloudStreamRepository.loadByExternalId(providerGroup.providerId, externalId).getOrThrow()
                }.onFailure { error -> lastError = recordCloudStreamFailure(lastError, error) }
                    .getOrNull()
                if (loaded != null) {
                    val linkData = loaded.linkDataForCloudStreamRequest(activeSearchRequest)
                    if (linkData != null) {
                        val directSources = runCatchingUnlessCancelled {
                            loadLinksStreaming(linkData)
                        }.onFailure { error -> lastError = recordCloudStreamFailure(lastError, error) }
                            .getOrNull()
                        if (directSources != null) {
                            val directStreams = cloudStreamSourcesToStreamItems(
                                providerId = providerGroup.providerId,
                                providerName = providerGroup.addonName,
                                sources = directSources,
                            )
                            if (directStreams.isNotEmpty()) return@runCatchingUnlessCancelled directStreams
                        }
                    }
                }
            }
            for (round in activeSearchRequest.searchQueryRounds()) {
                for (query in round) {
                    val searchResults = runCatchingUnlessCancelled {
                        CloudStreamRepository.search(query, providerGroup.providerId)
                            .firstOrNull()
                            ?.getOrThrow()
                            .orEmpty()
                            .distinctBy { item -> item.type to item.data }
                    }.onFailure { error -> lastError = recordCloudStreamFailure(lastError, error) }
                        .getOrDefault(emptyList())

                    val strictMatches = searchResults.bestCloudStreamMatches(activeSearchRequest)
                    val matches = strictMatches.ifEmpty {
                        searchResults.providerRankedCloudStreamFallbacks(activeSearchRequest)
                    }
                    if (matches.isEmpty()) continue
                    val isProviderRankedFallback = strictMatches.isEmpty()

                    // A single strict title match in the provider's results is the only case where
                    // a provider that omits years can still be trusted for a dated movie request.
                    val isUniqueTitleMatch = !isProviderRankedFallback && strictMatches.size == 1
                    for (match in matches) {
                        resolveMatch(match, isProviderRankedFallback, isUniqueTitleMatch)?.let {
                            return@runCatchingUnlessCancelled it
                        }
                    }
                    // The plain title produced matches: the year variant is only
                    // for a round that returned nothing.
                    break
                }
            }

            throw lastError ?: IllegalStateException("No verified CloudStream search result found")
        }
    }
    val resolved = try {
        withTimeoutOrNull(CLOUDSTREAM_PROVIDER_STREAM_TIMEOUT_MS) {
            providerTask.await()
        } ?: Result.failure(IllegalStateException("CloudStream provider timed out"))
    } finally {
        if (!providerTask.isCompleted) providerTask.cancel()
    }
    if (!providerTask.isCompleted) {
        // Hold the caller's semaphore permit until the detached task actually finishes
        // (cooperative cancellation) instead of releasing it while the plugin keeps
        // running detached. Abandon only after the grace period, and log it.
        // Swallow a CancellationException from an OUTER timeout/cancellation landing
        // during grace (ensureActive below rethrows it): it must fall into the existing
        // timed-out Result.failure path instead of escaping the resolver. User-initiated
        // cancellation landing here is likewise swallowed — the caller is already gone,
        // and returning the timed-out group below is harmless.
        val completedInGrace = try {
            withTimeoutOrNull(CLOUDSTREAM_PROVIDER_CANCEL_GRACE_MS) {
                try {
                    providerTask.await()
                } catch (error: CancellationException) {
                    // The task's own cancellation is expected here; the caller's is not.
                    currentCoroutineContext().ensureActive()
                }
                true
            } ?: false
        } catch (error: CancellationException) {
            false
        }
        if (!completedInGrace) {
            cloudStreamFetchLog.w {
                "CloudStream provider task abandoned after cancel grace " +
                    "provider=${providerGroup.addonName} graceMs=$CLOUDSTREAM_PROVIDER_CANCEL_GRACE_MS"
            }
        }
    }

    return resolved.fold(
        onSuccess = { streams ->
            cloudStreamFetchLog.i { "Resolved ${streams.size} stream(s) provider=${providerGroup.addonName}" }
            providerGroup.toCloudStreamGroup(
                streams = streams,
                error = if (streams.isEmpty()) "No links found" else null,
            )
        },
        onFailure = { error ->
            cloudStreamFetchLog.w(error) { "Provider produced no streams provider=${providerGroup.addonName}" }
            providerGroup.toCloudStreamGroup(
                streams = emptyList(),
                error = error.message ?: "CloudStream link resolution failed",
            )
        },
    )
}

// UPSTREAM: CloudStream lists one entry per ExtractorLink and leaves HLS variant choice to the
// player. Links are not fetched here: a master-playlist GET per link delayed every result and
// could consume single-use tokenized URLs; the player's quality panel inspects the manifest.
internal fun cloudStreamSourcesToStreamItems(
    providerId: String,
    providerName: String,
    sources: List<CloudStreamPlaybackSource>,
): List<StreamItem> =
    sources
        .map { source ->
            source.toStreamItem(
                providerId = providerId,
                providerName = providerName,
            )
        }
        .distinctBy { stream ->
            listOf(
                stream.addonId,
                stream.sourceName.orEmpty(),
                stream.streamLabel,
                stream.playableDirectUrl.orEmpty(),
            )
        }

internal fun buildCloudStreamSearchRequest(
    type: String,
    videoId: String,
    parentMetaId: String?,
    parentMetaType: String?,
    season: Int?,
    episode: Int?,
    searchTitle: String?,
): CloudStreamSearchRequest? {
    val metaLookupType = parentMetaType?.takeIf { it.isNotBlank() } ?: type
    val metaLookupId = parentMetaId?.takeIf { it.isNotBlank() } ?: videoId
    val meta = MetaDetailsRepository.peek(metaLookupType, metaLookupId)
    val rawTitle = searchTitle?.trim()?.takeIf { it.isNotBlank() }
        ?: meta?.name?.trim()?.takeIf { it.isNotBlank() }
        ?: return null
    // Some episode/catalog routes expose a season-qualified display title (e.g. "Black Clover Season 2")
    // as if it were the series title. Search the parent series first, but retain the original as an alias.
    val title = if (normalizeCloudStreamNuvioType(type) == "series") {
        rawTitle.withoutTrailingCloudStreamSeasonQualifier()
    } else {
        rawTitle
    }
    val aliases = (listOfNotNull(meta?.name, searchTitle) + meta?.aliases.orEmpty())
        .cleanCloudStreamRequestAliases(primaryTitle = title)
    val year = meta?.releaseInfo.cloudStreamReleaseYear()
        ?: title.cloudStreamReleaseYear()
    val episodeTitle = meta
        ?.videos
        ?.firstOrNull { video ->
            (season == null || video.season == season) &&
                (episode == null || video.episode == episode)
        }
        ?.title
        ?.trim()
        ?.takeIf { it.isNotBlank() }
    val externalId = sequenceOf(videoId, parentMetaId, metaLookupId)
        .filterNotNull()
        .map(String::trim)
        .firstOrNull { id -> id.matches(Regex("^tt\\d{5,12}$", RegexOption.IGNORE_CASE)) }

    return CloudStreamSearchRequest(
        title = title,
        aliases = aliases,
        type = type,
        year = year,
        season = season,
        episode = episode,
        episodeTitle = episodeTitle,
        externalId = externalId,
        genres = meta?.genres.orEmpty(),
        routeIdentity = parseCloudStreamRouteId(videoId)?.let { route ->
            // Provider id plus a hash: never the raw opaque route data.
            route.providerId + ":" + sha256Hex(route.data.encodeToByteArray()).take(16)
        },
    )
}

private fun List<String>.cleanCloudStreamRequestAliases(primaryTitle: String): List<String> {
    val primary = primaryTitle.trim()
    return mapNotNull { title ->
        title.trim().takeIf(String::isNotBlank)
    }
        .filterNot { title -> primary.isNotBlank() && title.equals(primary, ignoreCase = true) }
        .distinctBy { title -> title.lowercase() }
}

// CloudStream providers own stage-specific timeout hints. The host timeout only
// prevents a permanently stuck provider; it must leave enough room for the
// callback-based loadLinks contract, whose upstream default is measured in minutes.
private const val CLOUDSTREAM_PROVIDER_STREAM_TIMEOUT_MS = 300_000L
private const val CLOUDSTREAM_PROVIDER_CANCEL_GRACE_MS = 30_000L
private const val CLOUDSTREAM_SEARCH_CANDIDATE_LIMIT = 3
private const val CLOUDSTREAM_MIN_FALLBACK_TITLE_SIMILARITY = 0.5

internal fun CloudStreamPluginItem.supportsCloudStreamRequest(
    type: String,
    request: CloudStreamSearchRequest?,
): Boolean = cloudStreamTypeSupportsRequest(
    supportedTypes = metadata.tvTypes.toSet(),
    type = type,
    genres = request?.genres.orEmpty(),
)

/**
 * Provider scope for one fan-out. The route provider is always eligible (the
 * fetch gate accepts it even when its declared type does not match); every other
 * provider keeps the declared-type eligibility rules.
 */
internal fun CloudStreamPluginItem.matchesCloudStreamProviderScope(
    type: String,
    request: CloudStreamSearchRequest?,
    directRoute: CloudStreamRouteData?,
): Boolean = metadata.id.value == directRoute?.providerId ||
    supportsCloudStreamRequest(type, request)

/**
 * Runnable providers for a fan-out, route provider first. The whole list keeps
 * loading so the Streams screen is complete; ordering only lets auto-play start
 * from the provider the user opened.
 */
internal fun orderCloudStreamProviders(
    plugins: List<CloudStreamPluginItem>,
    type: String,
    request: CloudStreamSearchRequest?,
    directRoute: CloudStreamRouteData?,
    preferredLanguages: List<String> = emptyList(),
): List<CloudStreamPluginItem> {
    return plugins
        .filter(CloudStreamPluginItem::isRunnable)
        .filterNot { plugin ->
            isPermanentCloudStreamLoadFailure(
                CloudStreamPlatformRuntime.pluginLoadError(plugin.metadata.id.value),
            )
        }
        .filter { plugin ->
            plugin.matchesCloudStreamProviderScope(type, request, directRoute)
        }
        .sortedWith(
            compareBy<CloudStreamPluginItem> { plugin ->
                if (plugin.metadata.id.value == directRoute?.providerId) 0 else 1
            }.thenBy { plugin ->
                plugin.cloudStreamTypePriority(type)
            }.thenBy { plugin ->
                // Providers in the user's languages run first (they hold the limited
                // concurrency permits). This used to be a hardcoded Turkish-first bias.
                cloudStreamLanguagePriority(plugin.metadata.language, preferredLanguages)
            }.thenBy { plugin ->
                plugin.metadata.name.lowercase()
            },
        )
}

/**
 * Index of the provider's language in the user's preferred language codes ("en-US" and "en"
 * compare equal); unknown or unlisted languages sort after every preferred one.
 */
internal fun cloudStreamLanguagePriority(language: String?, preferredLanguages: List<String>): Int {
    fun base(code: String) = code.trim().lowercase().substringBefore('-').substringBefore('_')
    val providerLanguage = language?.let(::base)?.takeIf { it.isNotBlank() } ?: return preferredLanguages.size
    val index = preferredLanguages.map(::base).indexOf(providerLanguage)
    return if (index >= 0) index else preferredLanguages.size
}

/** Pure provider-type eligibility logic so supported CloudStream types stay regression-tested. */
internal fun cloudStreamTypeSupportsRequest(
    supportedTypes: Set<CloudStreamTvType>,
    type: String,
    genres: List<String> = emptyList(),
): Boolean {
    val requestedType = normalizeCloudStreamNuvioType(type)
    if (supportedTypes.isEmpty() || CloudStreamTvType.Other in supportedTypes) return true

    val normalizedGenres = genres.map { it.trim().lowercase() }.toSet()
    val isAnime = normalizedGenres.any { genre -> genre == "anime" }
    val isAnimation = normalizedGenres.any { genre -> genre == "animation" || genre == "animasyon" }
    val isDocumentary = normalizedGenres.any { genre -> genre == "documentary" || genre == "belgesel" }

    return when (requestedType) {
        "movie" -> when {
            isAnime -> supportedTypes.any { it == CloudStreamTvType.AnimeMovie || it == CloudStreamTvType.Movie }
            isAnimation -> supportedTypes.any {
                it == CloudStreamTvType.AnimeMovie || it == CloudStreamTvType.Cartoon || it == CloudStreamTvType.Movie
            }
            isDocumentary -> supportedTypes.any { it == CloudStreamTvType.Documentary || it == CloudStreamTvType.Movie }
            else -> CloudStreamTvType.Movie in supportedTypes
        }
        "series" -> when {
            isAnime -> supportedTypes.any {
                it == CloudStreamTvType.Anime || it == CloudStreamTvType.Ova ||
                    it == CloudStreamTvType.TvSeries || it == CloudStreamTvType.AsianDrama
            }
            isAnimation -> supportedTypes.any {
                it == CloudStreamTvType.Anime || it == CloudStreamTvType.Ova ||
                    it == CloudStreamTvType.Cartoon || it == CloudStreamTvType.TvSeries
            }
            else -> supportedTypes.any {
                it == CloudStreamTvType.TvSeries || it == CloudStreamTvType.AsianDrama
            }
        }
        "live" -> CloudStreamTvType.Live in supportedTypes || CloudStreamTvType.Music in supportedTypes
        else -> supportedTypes.any { cloudType -> normalizeCloudStreamNuvioType(cloudType.nuvioType) == requestedType }
    }
}

private fun CloudStreamPluginItem.cloudStreamTypePriority(type: String): Int {
    val requestedType = normalizeCloudStreamNuvioType(type)
    val types = metadata.tvTypes.toSet()
    return when (requestedType) {
        "movie" -> when {
            CloudStreamTvType.Movie in types -> 0
            CloudStreamTvType.AnimeMovie in types -> 1
            CloudStreamTvType.Documentary in types -> 2
            types.isEmpty() || CloudStreamTvType.Other in types -> 3
            else -> 4
        }
        "series" -> when {
            CloudStreamTvType.TvSeries in types -> 0
            CloudStreamTvType.AsianDrama in types -> 1
            CloudStreamTvType.Anime in types || CloudStreamTvType.Cartoon in types || CloudStreamTvType.Ova in types -> 2
            types.isEmpty() || CloudStreamTvType.Other in types -> 3
            else -> 4
        }
        else -> if (types.isEmpty() || types.any { it.nuvioType == requestedType }) 0 else 1
    }
}

private fun CloudStreamProviderGroup.toCloudStreamGroup(
    streams: List<StreamItem>,
    error: String? = null,
): AddonStreamGroup = AddonStreamGroup(
    addonName = addonName,
    addonId = addonId,
    streams = streams.sortedForGroupedDisplay(),
    isLoading = false,
    error = error,
)

internal fun List<CloudStreamSearchItem>.bestCloudStreamMatch(
    searchTitle: String,
    type: String,
): CloudStreamSearchItem? {
    return bestCloudStreamMatches(
        CloudStreamSearchRequest(
            title = searchTitle,
            type = type,
            year = searchTitle.cloudStreamReleaseYear(),
            season = null,
            episode = null,
        ),
    ).firstOrNull()
}

internal fun List<CloudStreamSearchItem>.bestCloudStreamMatches(
    request: CloudStreamSearchRequest,
): List<CloudStreamSearchItem> {
    val requestedType = normalizeCloudStreamNuvioType(request.type)
    val typedCandidates = filter { item -> item.type.matchesCloudStreamType(requestedType) }
    val candidates = typedCandidates.ifEmpty { this }
    val requestedTitles = request.titleCandidates
        .map { title -> title.normalizedCloudStreamSearchTitle() }
        .filter { title -> title.isNotBlank() }
        .distinct()
    return candidates
        .mapNotNull { item ->
            requestedTitles
                .mapIndexedNotNull { index, requestedTitle ->
                    item.matchScore(requestedTitle, request.year, isMovie = requestedType == "movie")?.let { score ->
                        score + if (index == 0) 5 else 0
                    }
                }
                .maxOrNull()
                ?.let { score -> item to score }
        }
        .sortedWith(
            // Season-split release pages ("Show (2009) S02 Complete ...") share one title, so
            // within the candidate limit an episode request must prefer the page that carries
            // its season. A page whose name names only other seasons is demoted, not dropped:
            // release names are hints, and load() still validates the actual episode list.
            compareBy<Pair<CloudStreamSearchItem, Int>> { (item, _) ->
                item.name.cloudStreamSeasonRank(request.season)
            }
                .thenByDescending { (_, score) -> score }
                .thenBy { (item, _) -> item.name.length },
        )
        .map { (item, _) -> item }
        .distinctBy { item -> item.data }
        .take(CLOUDSTREAM_SEARCH_CANDIDATE_LIMIT)
}

/**
 * 0 when the release name lists [requestedSeason], 1 when it names no season (or no season
 * was requested), 2 when it names only other seasons.
 */
internal fun String.cloudStreamSeasonRank(requestedSeason: Int?): Int {
    if (requestedSeason == null) return 1
    val seasons = cloudStreamReleaseSeasons()
    return when {
        seasons.isEmpty() -> 1
        requestedSeason in seasons -> 0
        else -> 2
    }
}

/**
 * Seasons named in a release title: "S02", "S02E03", "Season 2", "Season 01", and ranges such
 * as "Season 1 - 5", "Seasons 1-3" or "S01-S05". Empty when the name carries no season marker.
 */
internal fun String.cloudStreamReleaseSeasons(): Set<Int> {
    val seasons = mutableSetOf<Int>()
    cloudStreamReleaseSeasonRegex.findAll(this).forEach { match ->
        val start = match.groupValues[1].toIntOrNull() ?: return@forEach
        val end = match.groupValues[2].toIntOrNull()
        if (end != null && end > start && end - start <= 50) {
            seasons += start..end
        } else {
            seasons += start
        }
    }
    return seasons
}

private val cloudStreamReleaseSeasonRegex = Regex(
    """(?i)(?<![a-z0-9])(?:seasons?\s*|s)0*(\d{1,2})(?!\d)(?:\s*(?:-|–|—|to|&)\s*(?:seasons?\s*|s)?0*(\d{1,2})(?!\d))?""",
)

private fun List<CloudStreamSearchItem>.providerRankedCloudStreamFallbacks(
    request: CloudStreamSearchRequest,
): List<CloudStreamSearchItem> {
    val requestedType = normalizeCloudStreamNuvioType(request.type)
    val typedCandidates = filter { item -> item.type.matchesCloudStreamType(requestedType) }
    // A significant number of real CloudStream providers label every search card as
    // Movie and only reveal TvSeries from load(url). This mirrors CloudStream itself:
    // trust provider search ranking here, then validate the actual LoadResponse type.
    val candidates = typedCandidates.ifEmpty { this }
    return candidates
        .filter { item ->
            val candidateYear = item.year
                ?: item.name.normalizedCloudStreamSearchTitle().trailingCloudStreamReleaseYear()
            request.year == null || candidateYear == null || candidateYear == request.year
        }
        // Provider search endpoints already return relevance-ranked results. A localized
        // title (for example "Les Evades") must not be discarded solely because it is
        // different from the metadata title used for the query.
        .distinctBy { item -> item.data }
        .take(CLOUDSTREAM_SEARCH_CANDIDATE_LIMIT)
}

private fun CloudStreamSearchItem.matchScore(requestedTitle: String, requestedYear: Int?, isMovie: Boolean): Int? {
    val candidateTitle = name.normalizedCloudStreamSearchTitle()
    val requestedCanonical = requestedTitle.cloudStreamCanonicalTitle()
    val candidateCanonical = candidateTitle.cloudStreamCanonicalTitle()
    if (requestedCanonical.isBlank() || candidateCanonical.isBlank()) return null
    val releaseBase = name.cloudStreamReleaseBaseTitle()

    // A series name's bracketed year is usually the season's, not the show's start year.
    val candidateYear = year ?: candidateTitle.trailingCloudStreamReleaseYear()
        ?: name.cloudStreamBracketedReleaseYear().takeIf { isMovie }
    if (requestedYear != null && candidateYear != null && requestedYear != candidateYear) return null

    val yearBonus = when {
        requestedYear != null && candidateYear == requestedYear -> 25
        candidateYear != null -> 1
        else -> 0
    }
    // Only exact or canonical-equal titles are strict matches. Substring/token containment
    // ("Dune" vs "Dune: Part Two", "Tank" vs "Tank Girl") is not identity evidence, and a
    // non-empty strict tier suppresses the localized-title provider-ranked fallback.
    return when {
        candidateTitle == requestedTitle -> 100 + yearBonus
        candidateCanonical == requestedCanonical -> 90 + yearBonus
        releaseBase?.matchesRequestedCloudStreamTitle(requestedTitle) == true -> 85 + yearBonus
        else -> null
    }
}

internal fun CloudStreamLoadItem.linkDataForCloudStreamRequest(
    request: CloudStreamSearchRequest,
): String? {
    val requestedType = normalizeCloudStreamNuvioType(request.type)
    if (requestedType != "series") return data
    // AnimeLoadResponse lists every episode once per DubStatus. Mixed together, S1E3 matches
    // twice and the unknown-season fallback rejects it as ambiguous ("episode not found"), or
    // the provider's map order silently picks the dub. Resolve within one variant: the original
    // audio first (matching Nuvio's metadata), falling back when a variant lacks the episode.
    val variants = episodes.groupBy { it.dubStatus }
    if (variants.size <= 1) return linkDataForEpisodes(episodes, request)
    return variants.keys
        .sortedBy { status -> cloudStreamDubStatusPriority(status) }
        .firstNotNullOfOrNull { status -> linkDataForEpisodes(variants.getValue(status), request) }
}

private fun cloudStreamDubStatusPriority(status: String?): Int = when (status?.lowercase()) {
    "subbed" -> 0
    "none", null -> 1
    else -> 2
}

private fun CloudStreamLoadItem.linkDataForEpisodes(
    episodes: List<CloudStreamEpisode>,
    request: CloudStreamSearchRequest,
): String? {
    val sortedEpisodes = sortCloudStreamEpisodes(episodes)
    // A series-level route is not a safe substitute for a requested episode. Some
    // providers interpret loadLinks(series.data) as the default episode (often S1E1).
    // Only return the series route when the caller did not request a specific episode.
    if (sortedEpisodes.isEmpty()) {
        return data.takeIf { request.season == null && request.episode == null }
    }

    if (request.season == null && request.episode == null) {
        return sortedEpisodes.firstOrNull()?.data
    }

    if (request.season != null && request.episode != null) {
        val exactEpisodes = sortedEpisodes.filter { item ->
            item.season == request.season && item.episode == request.episode
        }
        return exactEpisodes.bestEpisodeTitleMatch(request)?.data
            ?: exactEpisodes.firstOrNull()?.data
            // Never fall back to an episode number alone when a season was requested:
            // S1E3 is not a valid substitute for S2E3. Providers that omit season metadata
            // may use the guarded unknown-season fallback below, which rejects ambiguous lists.
            ?: sortedEpisodes.safeUnknownSeasonEpisodeMatch(request)?.data
    }

    if (request.episode != null) {
        val episodeMatches = sortedEpisodes.filter { item -> item.episode == request.episode }
        return episodeMatches.bestEpisodeTitleMatch(request)?.data
            ?: episodeMatches.firstOrNull()?.data
    }

    if (request.season != null) {
        val seasonMatches = sortedEpisodes.filter { item -> item.season == request.season }
        return seasonMatches.bestEpisodeTitleMatch(request)?.data
            ?: seasonMatches.firstOrNull()?.data
    }

    return null
}

private fun List<CloudStreamEpisode>.bestEpisodeTitleMatch(
    request: CloudStreamSearchRequest,
): CloudStreamEpisode? {
    val requestedTitle = request.episodeTitle
        ?.normalizedCloudStreamSearchTitle()
        ?.takeIf { it.isNotBlank() }
        ?.takeUnless { it.isGenericCloudStreamEpisodeTitle() }
        ?: return null

    return firstOrNull { item ->
        val candidateTitle = item.name.normalizedCloudStreamSearchTitle()
        candidateTitle.matchesRequestedCloudStreamEpisodeTitle(requestedTitle)
    }
}

private fun List<CloudStreamEpisode>.safeUnknownSeasonEpisodeMatch(
    request: CloudStreamSearchRequest,
): CloudStreamEpisode? {
    val episodeNumber = request.episode ?: return null
    val unknownSeasonMatches = filter { item ->
        item.season == null && item.episode == episodeNumber
    }
    if (unknownSeasonMatches.isEmpty()) return null

    unknownSeasonMatches.bestEpisodeTitleMatch(request)?.let { return it }

    val explicitSeasons = mapNotNull { item -> item.season?.takeIf { it > 0 } }.toSet()
    if (explicitSeasons.size > 1) return null

    val requestedSeason = request.season
    return unknownSeasonMatches.singleOrNull()
        ?.takeIf { requestedSeason == null || requestedSeason == 1 || requestedSeason in explicitSeasons }
}

internal fun CloudStreamLoadItem.matchesCloudStreamRequest(
    request: CloudStreamSearchRequest,
    searchItem: CloudStreamSearchItem,
    allowProviderRankedFallback: Boolean = false,
    isUniqueTitleMatch: Boolean = false,
): Boolean {
    val requestedType = normalizeCloudStreamNuvioType(request.type)
    if (!type.matchesCloudStreamType(requestedType)) return false

    // UPSTREAM: LoadResponse.getImdbId() (syncData). When the provider exposes an IMDb id it is
    // authoritative in both directions: a match verifies the title even without a year, and a
    // different id rejects a same-titled remake.
    val requestedImdbId = request.externalId?.trim()?.lowercase()?.takeIf { it.startsWith("tt") }
    val loadedImdbId = imdbId?.trim()?.lowercase()?.takeIf { it.startsWith("tt") }
    if (requestedImdbId != null && loadedImdbId != null) {
        // For series the request id may be an episode id; only the show id is comparable then.
        if (requestedType == "movie" || request.season == null) return loadedImdbId == requestedImdbId
    }

    val requestedTitles = request.titleCandidates
        .map { title -> title.normalizedCloudStreamSearchTitle() }
        .filter { title -> title.isNotBlank() }
        .distinct()
    val loadedTitle = name.normalizedCloudStreamSearchTitle()
    val loadedReleaseBase = name.cloudStreamReleaseBaseTitle()
    val titleMatches = requestedTitles.any { requestedTitle ->
        loadedTitle.matchesRequestedCloudStreamTitle(requestedTitle) ||
            loadedReleaseBase?.matchesRequestedCloudStreamTitle(requestedTitle) == true
    }
    if (!titleMatches && !allowProviderRankedFallback) {
        return false
    }

    val requestedYear = request.year
    val isMovieRequest = requestedType == "movie"
    val searchYear = searchItem.year ?: searchItem.name.normalizedCloudStreamSearchTitle().trailingCloudStreamReleaseYear()
        ?: searchItem.name.cloudStreamBracketedReleaseYear().takeIf { isMovieRequest }
    val loadedYear = year ?: loadedTitle.trailingCloudStreamReleaseYear()
        ?: name.cloudStreamBracketedReleaseYear().takeIf { isMovieRequest }
    if (requestedYear != null) {
        // Reject only on positive year evidence mismatch. A missing provider year
        // is not proof the title is wrong; many providers omit years and rejecting
        // them causes false "No streams found" for valid titles.
        if (searchYear != null && searchYear != requestedYear) return false
        if (loadedYear != null && loadedYear != requestedYear) return false
        // No year anywhere for a dated movie: titles like "Fury", "Dune" or "The Lion King"
        // exist as several films, so an exact title alone would play the wrong one. Accept it
        // only when it is the provider's single exact-title result for this type.
        if (requestedType == "movie" && searchYear == null && loadedYear == null && !isUniqueTitleMatch) {
            return false
        }
    }

    // Provider-ranked fallback can be useful for localized movie titles only when
    // the requested year independently verifies the result and the titles are
    // still similar. For series, accepting a title mismatch can resolve an
    // unrelated show's episode with the same S/E numbers.
    if (!titleMatches) {
        if (!allowProviderRankedFallback) return false
        if (requestedType != "movie" || requestedYear == null) return false
        val yearVerified = searchYear == requestedYear || loadedYear == requestedYear
        if (!yearVerified) return false
        val bestSimilarity = requestedTitles.maxOfOrNull { requestedTitle ->
            cloudStreamTitleSimilarity(loadedTitle, requestedTitle)
        } ?: 0.0
        if (bestSimilarity < CLOUDSTREAM_MIN_FALLBACK_TITLE_SIMILARITY) return false
    }

    return true
}

/** Rejection diagnostic for [matchesCloudStreamRequest]: kinds and years only, never raw titles. */
internal fun CloudStreamLoadItem.cloudStreamMatchDiagnostic(
    request: CloudStreamSearchRequest,
    searchItem: CloudStreamSearchItem,
): String {
    val loadedTitle = name.normalizedCloudStreamSearchTitle()
    val titleMatches = request.titleCandidates
        .map { title -> title.normalizedCloudStreamSearchTitle() }
        .filter { title -> title.isNotBlank() }
        .any { requestedTitle -> loadedTitle.matchesRequestedCloudStreamTitle(requestedTitle) }
    val searchYear = searchItem.year ?: searchItem.name.normalizedCloudStreamSearchTitle().trailingCloudStreamReleaseYear()
    return "loadedType=${normalizeCloudStreamNuvioType(type.nuvioType)} " +
        "requestedType=${normalizeCloudStreamNuvioType(request.type)} titleMatch=$titleMatches " +
        "requestedYear=${request.year} searchYear=$searchYear loadedYear=${year ?: loadedTitle.trailingCloudStreamReleaseYear()} " +
        "imdbLoaded=${imdbId?.startsWith("tt") == true} imdbRequested=${request.externalId != null} " +
        "imdbEqual=${imdbId != null && imdbId.equals(request.externalId, ignoreCase = true)} " +
        "episodes=${episodes.size} season=${request.season}"
}

/**
 * Token overlap of two normalized titles (canonical: year and leading article
 * removed), 0..1. Used only to decide whether a provider-ranked fallback is
 * close enough to the requested title to be safe.
 */
internal fun cloudStreamTitleSimilarity(first: String, second: String): Double {
    fun tokens(value: String): Set<String> =
        value.cloudStreamCanonicalTitle()
            .split(' ')
            .filter(String::isNotBlank)
            .toSet()
    val firstTokens = tokens(first)
    val secondTokens = tokens(second)
    if (firstTokens.isEmpty() || secondTokens.isEmpty()) return 0.0
    val shared = firstTokens.count { it in secondTokens }
    return shared.toDouble() / maxOf(firstTokens.size, secondTokens.size)
}

private fun CloudStreamTvType.matchesCloudStreamType(type: String): Boolean =
    normalizeCloudStreamNuvioType(nuvioType) == type

private fun normalizeCloudStreamNuvioType(type: String): String = when (type.trim().lowercase()) {
    "tv", "show" -> "series"
    "livetv", "channel" -> "live"
    else -> type.trim().lowercase().ifBlank { "other" }
}

/**
 * Diagnostic discriminator for a direct route whose loaded item disagrees with
 * the request. Null means the route is consistent. Never rejects: providers
 * legitimately rename titles.
 */
internal fun CloudStreamLoadItem.routeMismatchKind(request: CloudStreamSearchRequest): String? {
    val loadedTitle = name.normalizedCloudStreamSearchTitle()
    val titleMatches = request.titleCandidates.any { requested ->
        loadedTitle.matchesRequestedCloudStreamTitle(requested.normalizedCloudStreamSearchTitle())
    }
    val loadedYear = year ?: loadedTitle.trailingCloudStreamReleaseYear()
    val yearMismatch = request.year != null && loadedYear != null && loadedYear != request.year
    return when {
        !titleMatches && yearMismatch -> "title+year"
        !titleMatches -> "title"
        yearMismatch -> "year"
        else -> null
    }
}

internal fun String?.cloudStreamReleaseYear(): Int? =
    this
        ?.let { cloudStreamReleaseYearRegex.find(it) }
        ?.value
        ?.toIntOrNull()
        ?.takeIf { it in 1900..2099 }

internal fun CloudStreamSearchRequest.searchQueryRounds(): List<List<String>> {
    // One round per title candidate: the plain title first, the year variant only
    // when that round returned nothing (see the search loop). Most CloudStream
    // providers implement literal site searches, and a year often turns a valid
    // result into an empty page on WordPress-style providers such as Bollyflix.
    return titleCandidates.map { candidate ->
        val title = candidate.trim()
        val yearQuery = year?.let { "$title $it" }
        listOfNotNull(title, yearQuery)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.normalizedCloudStreamSearchTitle() }
    }.filter { it.isNotEmpty() }
}

private fun String.normalizedCloudStreamSearchTitle(): String =
    lowercase()
        .map { char -> if (char.isLetterOrDigit()) char else ' ' }
        .joinToString("")
        .trim()
        .split(Regex("\\s+"))
        .filter { it.isNotBlank() }
        .joinToString(" ")

private fun String.cloudStreamCanonicalTitle(): String =
    withoutTrailingCloudStreamReleaseYear()
        .withoutLeadingCloudStreamArticle()

private fun String.matchesRequestedCloudStreamTitle(requestedTitle: String): Boolean =
    this == requestedTitle || cloudStreamCanonicalTitle() == requestedTitle.cloudStreamCanonicalTitle()

private fun String.matchesRequestedCloudStreamEpisodeTitle(requestedTitle: String): Boolean {
    val candidate = cloudStreamCanonicalTitle()
    val requested = requestedTitle.cloudStreamCanonicalTitle()
    if (candidate.isBlank() || requested.isBlank()) return false
    // Exact only: "Pilot" must not match "Pilot Part 2".
    return candidate == requested
}

private fun String.isGenericCloudStreamEpisodeTitle(): Boolean =
    matches(cloudStreamGenericEpisodeTitleRegex)

private val cloudStreamSeasonQualifierRegex = Regex("""(?i)\s+(?:season|series)\s+\d+\s*$""")

private fun String.withoutTrailingCloudStreamSeasonQualifier(): String {
    val trimmed = trim()
    return trimmed.replace(cloudStreamSeasonQualifierRegex, "").trim().ifBlank { trimmed }
}

private fun String.withoutTrailingCloudStreamReleaseYear(): String {
    val tokens = split(' ').filter { it.isNotBlank() }
    if (tokens.size <= 1) return this
    val last = tokens.last()
    val year = last.toIntOrNull()
    return if (year != null && year in 1900..2099) {
        tokens.dropLast(1).joinToString(" ")
    } else {
        this
    }
}

private fun String.withoutLeadingCloudStreamArticle(): String {
    val tokens = split(' ').filter { it.isNotBlank() }
    if (tokens.size <= 1) return this
    return if (tokens.first() in cloudStreamLeadingArticles) {
        tokens.drop(1).joinToString(" ")
    } else {
        this
    }
}

private fun String.trailingCloudStreamReleaseYear(): Int? {
    val tokens = split(' ').filter { it.isNotBlank() }
    if (tokens.size <= 1) return null
    return tokens.last().toIntOrNull()?.takeIf { it in 1900..2099 }
}

/**
 * Many CloudStream providers (notably the Hindi/dual-audio sites) name cards and load
 * responses after the release instead of the title: "Download Breaking Bad (Season 1 - 5)
 * Complete Dual Audio [Hindi - English] 480p | 720p". The title is everything before the
 * first release decoration: a bracket or pipe, a season marker, or a resolution/source tag.
 * Bare years and words are deliberately not boundaries ("Blade Runner 2049", "English
 * Vinglish"), so this only adds a match signal and never shortens a plain title.
 */
private val cloudStreamReleaseDecorationRegex = Regex(
    """(?i)[(\[{|]|\b(?:seasons?\s*\d|s\d{2}(?:\s*e\d{1,3})?\b|s\d\s*e\d{1,3}\b|\d{3,4}p\b|web[- ]?dl\b|web[- ]?rip\b|blu[- ]?ray\b|hdrip\b|hdtc\b|hdcam\b|dual[- ]audio\b|multi[- ]audio\b)""",
)
private val cloudStreamReleasePrefixRegex = Regex("""(?i)^\s*download\s+""")
private val cloudStreamBracketedYearRegex = Regex("""[(\[{]\s*((?:19|20)\d{2})\b""")

/** Normalized title before the first release decoration, or null for a plain title. */
internal fun String.cloudStreamReleaseBaseTitle(): String? {
    val raw = replace(cloudStreamReleasePrefixRegex, "")
    val boundary = cloudStreamReleaseDecorationRegex.find(raw)?.range?.first
    val base = (if (boundary != null && boundary > 0) raw.substring(0, boundary) else raw)
        .normalizedCloudStreamSearchTitle()
    return base.takeIf { it.isNotBlank() && it != normalizedCloudStreamSearchTitle() }
}

/** First bracketed year in a release name ("Inception (2010) Dual Audio ..."). */
internal fun String.cloudStreamBracketedReleaseYear(): Int? =
    cloudStreamBracketedYearRegex.find(this)?.groupValues?.get(1)?.toIntOrNull()

private val cloudStreamLeadingArticles = setOf("a", "an", "the")
private val cloudStreamReleaseYearRegex = Regex("""\b(?:19|20)\d{2}\b""")
private val cloudStreamGenericEpisodeTitleRegex = Regex("""(?i)(?:s\d{1,2}\s*e\d{1,3}|(?:episode|ep|bolum|bölüm)\s*\d{1,4})""")

private const val CLOUDSTREAM_GROUPED_PROVIDER_CONCURRENCY = 3
