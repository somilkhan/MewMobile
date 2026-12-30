package com.nuvio.app.features.home

// Mew: CloudStream home shelves (provider selection, MainPage scan, section building).
// Kept out of the upstream HomeRepository.kt / HomeModels.kt (same package, so callers
// are unchanged) to keep luq merges conflict-free. See MEW_INTEGRATION.md.

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nuvio.app.features.catalog.CatalogTarget
import com.nuvio.app.features.cloudstream.CLOUDSTREAM_DISCOVERY_TIMEOUT_MS
import com.nuvio.app.features.cloudstream.CloudStreamPluginItem
import com.nuvio.app.features.cloudstream.CloudStreamPluginStatus
import com.nuvio.app.features.cloudstream.CloudStreamRepository
import com.nuvio.app.features.cloudstream.CloudStreamSearchItem
import com.nuvio.app.features.cloudstream.isCloudStreamDiscoveryAllowed
import com.nuvio.app.features.cloudstream.toMetaPreview
import com.nuvio.app.features.settings.NuvioCloudStreamHomeMode
import com.nuvio.app.features.tmdb.TmdbSettingsRepository
import co.touchlab.kermit.Logger
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull

internal const val HOME_CLOUDSTREAM_PROVIDER_TIMEOUT_MS = CLOUDSTREAM_DISCOVERY_TIMEOUT_MS + 5_000L
private const val HOME_CLOUDSTREAM_PROVIDER_CONCURRENCY = 4

private val cloudStreamHomeLog = Logger.withTag("CloudStreamHome")

internal fun cloudStreamSectionKey(
    providerStorageKey: String,
    categoryName: String,
    categoryIndex: Int = 0,
): String = "cloudstream:$providerStorageKey:$categoryIndex:$categoryName"

/**
 * CloudStream home shelves are a fallback discovery surface in [NuvioCloudStreamHomeMode.Auto]:
 * when at least one Stremio-style add-on catalog is enabled, its catalogs own Home.
 * [NuvioCloudStreamHomeMode.Always] lets both surfaces coexist (the user asked for it),
 * and [NuvioCloudStreamHomeMode.Off] removes CloudStream from Home entirely.
 * CloudStream stream extraction is independent of this gate.
 */
internal fun shouldShowCloudStreamHomeCatalogs(
    hasAddonCatalogs: Boolean,
    tmdbEnabled: Boolean,
    mode: NuvioCloudStreamHomeMode,
): Boolean = when (mode) {
    NuvioCloudStreamHomeMode.Always -> tmdbEnabled
    NuvioCloudStreamHomeMode.Auto -> !hasAddonCatalogs && tmdbEnabled
    NuvioCloudStreamHomeMode.Off -> false
}

internal fun effectiveHomeCloudStreamProviderId(
    selectedProviderId: String?,
    hasAddonCatalogs: Boolean,
    mode: NuvioCloudStreamHomeMode,
): String? = when (mode) {
    // Always keeps the user's pick even when add-on catalogs are present.
    NuvioCloudStreamHomeMode.Always -> selectedProviderId
    NuvioCloudStreamHomeMode.Auto,
    NuvioCloudStreamHomeMode.Off,
    -> selectedProviderId.takeUnless { hasAddonCatalogs }
}

internal fun buildCloudStreamHomeSections(
    providerStorageKey: String,
    providerId: String,
    providerName: String,
    categories: List<Pair<String, List<CloudStreamSearchItem>>>,
): List<HomeCatalogSection> {
    val categoryNameCounts = categories.groupingBy { it.first }.eachCount()
    val occurrenceByName = mutableMapOf<String, Int>()
    return categories.mapIndexedNotNull { categoryIndex, (categoryName, items) ->
        if (items.isEmpty()) return@mapIndexedNotNull null
        val occurrence = (occurrenceByName[categoryName] ?: 0) + 1
        occurrenceByName[categoryName] = occurrence
        val displayName = if ((categoryNameCounts[categoryName] ?: 0) > 1) {
            "$categoryName $occurrence"
        } else {
            categoryName
        }
        val previews = items.take(HOME_CATALOG_PREVIEW_FETCH_LIMIT).map { it.toMetaPreview() }
        HomeCatalogSection(
            key = cloudStreamSectionKey(providerStorageKey, categoryName, categoryIndex),
            title = displayName,
            subtitle = "$providerName · CloudStream",
            addonName = providerName,
            target = CatalogTarget.CloudStream(
                providerId = providerId,
                categoryName = categoryName,
                contentType = items.first().type.nuvioType,
                supportsPagination = false,
                categoryIndex = categoryIndex,
            ),
            items = previews,
            availableItemCount = items.size,
            hasMore = items.size > previews.size,
        )
    }
}

internal data class CloudHomeProviderResult(
    val sections: List<HomeCatalogSection>,
    val errorMessage: String?,
)

internal data class CloudHomeSectionsResult(
    val sections: List<HomeCatalogSection>,
    val errorMessage: String?,
)

internal fun selectHomeCloudStreamPlugins(
    plugins: List<CloudStreamPluginItem>,
    hasAddonCatalogs: Boolean,
    selectedProviderId: String?,
    mode: NuvioCloudStreamHomeMode,
): List<CloudStreamPluginItem> {
    // CloudStream catalogs follow the user's "CloudStream on Home" mode (see
    // shouldShowCloudStreamHomeCatalogs). CloudStream provider execution for
    // stream extraction is handled independently by StreamsRepository.
    val tmdbEnabled = isCloudStreamDiscoveryAllowed(TmdbSettingsRepository.snapshot().enabled)
    return if (shouldShowCloudStreamHomeCatalogs(hasAddonCatalogs, tmdbEnabled, mode)) {
        val runnablePlugins = plugins.filter(CloudStreamPluginItem::isRunnable)
        // A stale selection (provider removed/disabled since it was picked) must
        // fall back to "all providers", not an empty shelf list. The id itself is
        // a repository URL, so only its length is logged.
        val effectiveSelectedProviderId = selectedProviderId
            ?.takeIf { selected -> runnablePlugins.any { it.metadata.id.value == selected } }
        if (selectedProviderId != null && effectiveSelectedProviderId == null) {
            cloudStreamHomeLog.w {
                "Stale CloudStream home provider selection ignored " +
                    "(selectedLength=${selectedProviderId.length} runnable=${runnablePlugins.size}); showing all providers"
            }
        }
        runnablePlugins.filter {
            effectiveSelectedProviderId == null || it.metadata.id.value == effectiveSelectedProviderId
        }
    } else {
        emptyList()
    }
}

internal const val CLOUDSTREAM_ALL_EXTENSIONS_LABEL = "All extensions"

/** Identity of the CloudStream providers Home may load shelves from. */
internal fun cloudStreamHomeRegistrySignature(
    registryRevision: Long,
    plugins: List<CloudStreamPluginItem>,
): String = buildString {
    append(registryRevision)
    append(':')
    plugins.filter(CloudStreamPluginItem::isRunnable)
        .map { it.metadata.id.value }
        .sorted()
        .joinTo(this, separator = ",")
}

/**
 * Home must reload once the runnable CloudStream set changes after it last loaded.
 * Before Home's first refresh ([lastSignature] null) the app's own initial refresh
 * owns loading, so the watcher stays quiet.
 */
internal fun shouldRefreshHomeForCloudStreamRegistry(
    lastSignature: String?,
    currentSignature: String,
): Boolean = lastSignature != null && lastSignature != currentSignature

/**
 * Whether Home shows the CloudStream FAB. Unlike the shelves picker it does not need
 * runnable providers: with none installed it becomes the "Add extensions" entry point,
 * so a new user is never left without a way in.
 */
internal fun shouldShowCloudStreamHomeFab(
    hasAddonCatalogs: Boolean,
    discoveryAllowed: Boolean,
    mode: NuvioCloudStreamHomeMode,
    pluginsEnabled: Boolean,
): Boolean = pluginsEnabled && discoveryAllowed && when (mode) {
    NuvioCloudStreamHomeMode.Always -> true
    NuvioCloudStreamHomeMode.Auto -> !hasAddonCatalogs
    NuvioCloudStreamHomeMode.Off -> false
}

/**
 * The CS3 Home picker only makes sense when CloudStream discovery is allowed and at
 * least one provider can run. Without this gate the picker stayed visible (and did
 * nothing) when discovery was off, because it only looked at the provider list.
 *
 * [NuvioCloudStreamHomeMode.Always] drops the add-on-catalog condition (both sources
 * may share Home), [NuvioCloudStreamHomeMode.Auto] keeps the old fallback behaviour
 * and [NuvioCloudStreamHomeMode.Off] hides the pill.
 */
internal fun shouldShowCloudStreamHomeProviderPicker(
    hasAddonCatalogs: Boolean,
    runnableProviderCount: Int,
    discoveryAllowed: Boolean,
    mode: NuvioCloudStreamHomeMode,
): Boolean = when (mode) {
    NuvioCloudStreamHomeMode.Always -> runnableProviderCount > 0 && discoveryAllowed
    NuvioCloudStreamHomeMode.Auto -> !hasAddonCatalogs && runnableProviderCount > 0 && discoveryAllowed
    NuvioCloudStreamHomeMode.Off -> false
}

/**
 * What the CS3 Home picker shows for a repository selection: the button label, which
 * row carries the check mark and which provider actually drives the shelves.
 *
 * A stale selection (the provider was removed or disabled after it was picked) is
 * displayed as "All extensions" with the check on that row - the same fallback
 * [selectHomeCloudStreamPlugins] applies - instead of the old label/check mismatch
 * (the label fell back but no row was checked).
 */
internal data class CloudStreamPickerSelection(
    val label: String,
    val checkedProviderId: String?,
    val effectiveProviderId: String?,
    val isStale: Boolean,
)

internal fun resolveCloudStreamPickerSelection(
    runnableProviders: List<CloudStreamPluginItem>,
    selectedProviderId: String?,
): CloudStreamPickerSelection {
    val effectiveProviderId = selectedProviderId?.takeIf { selected ->
        runnableProviders.any { it.metadata.id.value == selected }
    }
    val selectedProvider = effectiveProviderId?.let { id ->
        runnableProviders.first { it.metadata.id.value == id }
    }
    return CloudStreamPickerSelection(
        label = selectedProvider?.metadata?.name.takeIf { !it.isNullOrBlank() }
            ?: CLOUDSTREAM_ALL_EXTENSIONS_LABEL,
        checkedProviderId = effectiveProviderId,
        effectiveProviderId = effectiveProviderId,
        isStale = selectedProviderId != null && effectiveProviderId == null,
    )
}

/** A provider row in the CS3 picker menu, already filtered and marked for the UI. */
internal data class CloudStreamPickerMenuProvider(
    val id: String,
    val name: String,
    val iconUrl: String?,
    val status: CloudStreamPluginStatus,
    val isSelected: Boolean,
    val repositoryManifestUrl: String,
)

internal const val CLOUDSTREAM_PICKER_SEARCH_MIN_PROVIDERS = 10

/**
 * 48 provider rows are unusable without a way to narrow them; the search field is
 * only worth its space once the flat list gets long.
 */
internal fun shouldShowCloudStreamPickerSearch(providerCount: Int): Boolean =
    providerCount > CLOUDSTREAM_PICKER_SEARCH_MIN_PROVIDERS

/**
 * Filters the picker rows by a case-insensitive name match, preserving the registry
 * order and marking the row that currently drives Home. "All extensions" is not part
 * of this list: the menu always renders it first.
 */
internal fun buildCloudStreamPickerMenuProviders(
    runnableProviders: List<CloudStreamPluginItem>,
    query: String,
    selectedProviderId: String?,
): List<CloudStreamPickerMenuProvider> {
    val normalizedQuery = query.trim()
    return runnableProviders
        .asSequence()
        .filter { provider ->
            normalizedQuery.isEmpty() ||
                provider.metadata.name.contains(normalizedQuery, ignoreCase = true)
        }
        .map { provider ->
            CloudStreamPickerMenuProvider(
                id = provider.metadata.id.value,
                name = provider.metadata.name,
                iconUrl = provider.metadata.iconUrl,
                status = provider.metadata.status,
                isSelected = provider.metadata.id.value == selectedProviderId,
                repositoryManifestUrl = provider.metadata.repositoryManifestUrl,
            )
        }
        .toList()
}

/** One repository section in the CS3 picker menu. */
internal data class CloudStreamPickerMenuGroup(
    val repositoryManifestUrl: String,
    val displayName: String,
    val providers: List<CloudStreamPickerMenuProvider>,
)

/**
 * Groups picker rows by the repository that published them. Registry order is kept
 * inside a repository; sections are ordered by their visible name (case-insensitive)
 * so the list reads alphabetically even when repositories were added out of order.
 * A blank name falls back to the repository URL host.
 */
internal fun buildCloudStreamPickerMenuGroups(
    providers: List<CloudStreamPickerMenuProvider>,
    repositoryNames: Map<String, String> = emptyMap(),
): List<CloudStreamPickerMenuGroup> = providers
    .groupBy { it.repositoryManifestUrl }
    .map { (repositoryUrl, rows) ->
        CloudStreamPickerMenuGroup(
            repositoryManifestUrl = repositoryUrl,
            displayName = cloudStreamPickerRepositoryDisplayName(
                repositoryManifestUrl = repositoryUrl,
                repositoryName = repositoryNames[repositoryUrl],
            ),
            providers = rows,
        )
    }
    .sortedWith(
        compareBy<CloudStreamPickerMenuGroup>(
            { it.displayName.lowercase() },
            { it.repositoryManifestUrl },
        ),
    )

/** Repository name for a section header, falling back to the URL host. */
internal fun cloudStreamPickerRepositoryDisplayName(
    repositoryManifestUrl: String,
    repositoryName: String?,
): String {
    val trimmedName = repositoryName?.trim()
    if (!trimmedName.isNullOrEmpty()) return trimmedName
    return cloudStreamRepositoryUrlHost(repositoryManifestUrl)
}

/** Host of a repository manifest URL without scheme, user info, port or path. */
internal fun cloudStreamRepositoryUrlHost(repositoryManifestUrl: String): String {
    val trimmed = repositoryManifestUrl.trim()
    if (trimmed.isEmpty()) return ""
    return trimmed
        .substringAfter("://", trimmed)
        .substringBefore('/')
        .substringBefore('?')
        .substringBefore('#')
        .substringAfter('@')
        .substringBefore(':')
        .lowercase()
}

/** A rendered row of the CS3 picker list; [key] is stable for LazyColumn items. */
internal sealed interface CloudStreamPickerMenuEntry {
    val key: String

    data object AllExtensions : CloudStreamPickerMenuEntry {
        override val key: String = "all_extensions"
    }

    data class RepositoryHeader(
        val group: CloudStreamPickerMenuGroup,
    ) : CloudStreamPickerMenuEntry {
        override val key: String = "repository:${group.repositoryManifestUrl}"
    }

    data class ProviderRow(
        val provider: CloudStreamPickerMenuProvider,
    ) : CloudStreamPickerMenuEntry {
        override val key: String = provider.id
    }
}

/** Flattens groups into the exact LazyColumn order: All extensions, then sections. */
internal fun buildCloudStreamPickerMenuEntries(
    groups: List<CloudStreamPickerMenuGroup>,
): List<CloudStreamPickerMenuEntry> = buildList {
    add(CloudStreamPickerMenuEntry.AllExtensions)
    groups.forEach { group ->
        add(CloudStreamPickerMenuEntry.RepositoryHeader(group))
        group.providers.forEach { add(CloudStreamPickerMenuEntry.ProviderRow(it)) }
    }
}

/**
 * LazyColumn index to scroll to when the menu opens. Row 0 is always
 * "All extensions"; repository headers count as rows too, so the index is read
 * from the flattened entries instead of the provider list. A stale or missing
 * selection falls back to the top row instead of an out-of-range index.
 */
internal fun cloudStreamPickerSelectedRowIndex(
    entries: List<CloudStreamPickerMenuEntry>,
): Int {
    val selectedIndex = entries.indexOfFirst {
        it is CloudStreamPickerMenuEntry.ProviderRow && it.provider.isSelected
    }
    return if (selectedIndex < 0) 0 else selectedIndex
}

/**
 * Menu height budget for the popup list. The old fixed 320dp clipped the search
 * field in short/landscape windows; take 75% of the space above the pill (the rest
 * stays for the search field, footer and insets) and keep the list usable between
 * 200dp and 480dp.
 */
internal fun cloudStreamPickerMenuMaxHeight(availableHeight: Dp): Dp =
    (availableHeight * 0.75f).coerceIn(200.dp, 480.dp)

/**
 * Home must say a selected extension produced nothing instead of silently showing
 * only Continue Watching. Only a concrete selection counts: with "All extensions"
 * one empty provider among many is not an empty Home.
 */
internal fun shouldShowCloudStreamHomeEmptyCard(
    pickerVisible: Boolean,
    selectedProviderName: String?,
    cloudStreamSectionCount: Int,
    isLoading: Boolean,
): Boolean = pickerVisible &&
    !selectedProviderName.isNullOrBlank() &&
    cloudStreamSectionCount == 0 &&
    !isLoading

internal fun StringBuilder.appendCloudStreamHomeRequestKey(
    registryRevision: Long,
    cloudPlugins: List<CloudStreamPluginItem>,
    selectedProviderId: String?,
) {
    append("|cloudstream=")
    append(registryRevision)
    append(':')
    append(cloudPlugins.joinToString(separator = ",") { it.metadata.id.value })
    append("|selectedCloudStreamProvider=")
    append(selectedProviderId.orEmpty())
}

internal suspend fun loadCloudStreamHomeSections(
    plugins: List<CloudStreamPluginItem>,
    onProgress: (List<HomeCatalogSection>) -> Unit,
): CloudHomeSectionsResult {
    val sections = mutableListOf<HomeCatalogSection>()
    var firstError: String? = null
    val scanPlugins = plugins
    val gate = Semaphore(HOME_CLOUDSTREAM_PROVIDER_CONCURRENCY)
    val resultChannel = Channel<Pair<CloudStreamPluginItem, CloudHomeProviderResult>>(Channel.BUFFERED)
    coroutineScope {
        scanPlugins.forEach { plugin ->
            launch {
                val result = gate.withPermit {
                    val mainPage = withTimeoutOrNull(HOME_CLOUDSTREAM_PROVIDER_TIMEOUT_MS) {
                        CloudStreamRepository.getMainPage(plugin.metadata.id.value, page = 1)
                    }
                    if (mainPage == null) {
                        CloudHomeProviderResult(emptyList(), "${plugin.metadata.name} timed out")
                    } else {
                        mainPage.fold(
                            onSuccess = { categories ->
                                CloudHomeProviderResult(
                                    buildCloudStreamHomeSections(
                                        providerStorageKey = plugin.metadata.id.storageKey,
                                        providerId = plugin.metadata.id.value,
                                        providerName = plugin.metadata.name,
                                        categories = categories,
                                    ),
                                    null,
                                )
                            },
                            onFailure = { error -> CloudHomeProviderResult(emptyList(), error.message) },
                        )
                    }
                }
                resultChannel.send(plugin to result)
            }
        }
        repeat(scanPlugins.size) {
            val (_, result) = resultChannel.receive()
            // Keep every category returned by each runnable provider as its own shelf.
            // Per-provider timeouts keep a broken extension from blocking the progressive scan.
            if (result.sections.isNotEmpty()) sections += result.sections
            if (firstError == null) firstError = result.errorMessage
            if (sections.isNotEmpty()) {
                onProgress(sections.toList())
            }
        }
    }
    resultChannel.close()
    return CloudHomeSectionsResult(sections = sections, errorMessage = firstError)
}

/**
 * Home shelves for "All extensions" are computed from the runnable CloudStream set at
 * refresh() time, so installing/enabling/updating an extension after Home loaded must
 * reload them (previously nothing did, and Home kept "No Home content available").
 */
internal fun launchCloudStreamHomeRegistryWatcher(
    scope: kotlinx.coroutines.CoroutineScope,
    lastSignature: () -> String?,
    onRegistryChanged: () -> Unit,
): kotlinx.coroutines.Job = scope.launch {
    CloudStreamRepository.uiState
        .map { state -> cloudStreamHomeRegistrySignature(state.registryRevision, state.plugins) }
        .distinctUntilChanged()
        .collect { signature ->
            if (shouldRefreshHomeForCloudStreamRegistry(lastSignature(), signature)) onRegistryChanged()
        }
}
