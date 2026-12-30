package com.nuvio.app.features.plugins.cloudstream

// Mew: pure (UI-free) logic behind the CloudStream extension hub that is shared by
// the Home source sheet and Settings > CloudStream. Everything here is a plain
// function over CloudStreamUiState models so it can be covered by commonTest.

import com.nuvio.app.features.cloudstream.isCloudStreamNsfw
import com.nuvio.app.features.cloudstream.isCloudStreamPackageIntegrityFailure
import com.nuvio.app.features.cloudstream.CloudStreamPluginItem
import com.nuvio.app.features.cloudstream.CloudStreamPluginStatus
import com.nuvio.app.features.cloudstream.CloudStreamRepositoryItem
import com.nuvio.app.features.cloudstream.CloudStreamTvType
import com.nuvio.app.features.cloudstream.CloudStreamUiState
import com.nuvio.app.features.home.CloudStreamPickerSelection
import com.nuvio.app.features.home.resolveCloudStreamPickerSelection
import com.nuvio.app.features.home.cloudStreamPickerRepositoryDisplayName

/** Top-level sections of the hub. */
internal enum class CloudStreamHubTab { Home, Extensions, Repositories }

/** Screens of the hub. [Main] renders the selected [CloudStreamHubTab]. */
internal sealed interface CloudStreamHubRoute {
    data object Main : CloudStreamHubRoute
    data class Repository(val repositoryUrl: String) : CloudStreamHubRoute
    data class Plugin(val pluginId: String) : CloudStreamHubRoute
}

/** Status filter of the Extensions list. */
internal enum class CloudStreamStatusFilter { All, Installed, Enabled, Updates, Errors, Available }

/**
 * User-facing content categories. Several CloudStream TvTypes collapse into one
 * category (Anime + AnimeMovie + OVA are all "Anime"); a plugin that declares no
 * known type lands in [Other].
 */
internal enum class CloudStreamCategory(val tvTypes: Set<CloudStreamTvType>) {
    Movies(setOf(CloudStreamTvType.Movie)),
    Series(setOf(CloudStreamTvType.TvSeries)),
    Anime(setOf(CloudStreamTvType.Anime, CloudStreamTvType.AnimeMovie, CloudStreamTvType.Ova)),
    AsianDrama(setOf(CloudStreamTvType.AsianDrama)),
    Cartoons(setOf(CloudStreamTvType.Cartoon)),
    Documentaries(setOf(CloudStreamTvType.Documentary)),
    Live(setOf(CloudStreamTvType.Live)),
    Music(setOf(CloudStreamTvType.Music)),
    Torrents(setOf(CloudStreamTvType.Torrent)),
    Nsfw(setOf(CloudStreamTvType.Nsfw)),
    Other(setOf(CloudStreamTvType.Other)),
}

internal enum class CloudStreamSort { Recommended, Name, RecentlyInstalled }

internal data class CloudStreamHubFilter(
    val query: String = "",
    val status: CloudStreamStatusFilter = CloudStreamStatusFilter.All,
    val category: CloudStreamCategory? = null,
    val languages: Set<String> = emptySet(),
) {
    val isActive: Boolean
        get() = query.isNotBlank() || status != CloudStreamStatusFilter.All || category != null || languages.isNotEmpty()
}

internal fun CloudStreamPluginItem.cloudStreamCategories(): Set<CloudStreamCategory> {
    val types = metadata.tvTypes.toSet()
    if (types.isEmpty()) return setOf(CloudStreamCategory.Other)
    return CloudStreamCategory.entries.filterTo(linkedSetOf()) { category -> category.tvTypes.any { it in types } }
        .ifEmpty { setOf(CloudStreamCategory.Other) }
}

/**
 * True when a plugin has something the user should look at: a load/install error, a
 * failed package check, or the user switched it on but it cannot run right now
 * (repository marks it down, or it is incompatible).
 */
internal val CloudStreamPluginItem.hasProblem: Boolean
    get() = errorMessage != null || (isInstalled && !verified) || (isInstalled && enabled && !isRunnable)

internal fun CloudStreamPluginItem.matchesStatus(filter: CloudStreamStatusFilter): Boolean = when (filter) {
    CloudStreamStatusFilter.All -> true
    CloudStreamStatusFilter.Installed -> isInstalled
    CloudStreamStatusFilter.Enabled -> isInstalled && enabled
    CloudStreamStatusFilter.Updates -> hasUpdate
    CloudStreamStatusFilter.Errors -> hasProblem
    CloudStreamStatusFilter.Available -> !isInstalled
}

internal fun CloudStreamPluginItem.matchesQuery(query: String): Boolean {
    val normalized = query.trim()
    if (normalized.isEmpty()) return true
    return listOf(
        metadata.name,
        metadata.internalName,
        metadata.description.orEmpty(),
        metadata.authors.joinToString(" "),
        metadata.language.orEmpty(),
    ).any { it.contains(normalized, ignoreCase = true) }
}

internal fun filterCloudStreamHubPlugins(
    plugins: List<CloudStreamPluginItem>,
    filter: CloudStreamHubFilter,
): List<CloudStreamPluginItem> = plugins.filter { plugin ->
    plugin.matchesStatus(filter.status) &&
        (filter.category == null || filter.category in plugin.cloudStreamCategories()) &&
        (filter.languages.isEmpty() || plugin.metadata.language in filter.languages) &&
        plugin.matchesQuery(filter.query)
}

internal data class CloudStreamStatusCounts(
    val all: Int = 0,
    val installed: Int = 0,
    val enabled: Int = 0,
    val updates: Int = 0,
    val errors: Int = 0,
    val available: Int = 0,
) {
    operator fun get(filter: CloudStreamStatusFilter): Int = when (filter) {
        CloudStreamStatusFilter.All -> all
        CloudStreamStatusFilter.Installed -> installed
        CloudStreamStatusFilter.Enabled -> enabled
        CloudStreamStatusFilter.Updates -> updates
        CloudStreamStatusFilter.Errors -> errors
        CloudStreamStatusFilter.Available -> available
    }
}

internal fun cloudStreamStatusCounts(plugins: List<CloudStreamPluginItem>): CloudStreamStatusCounts {
    var installed = 0
    var enabled = 0
    var updates = 0
    var errors = 0
    plugins.forEach { plugin ->
        if (plugin.isInstalled) installed++
        if (plugin.isInstalled && plugin.enabled) enabled++
        if (plugin.hasUpdate) updates++
        if (plugin.hasProblem) errors++
    }
    return CloudStreamStatusCounts(
        all = plugins.size,
        installed = installed,
        enabled = enabled,
        updates = updates,
        errors = errors,
        available = plugins.size - installed,
    )
}

internal data class CloudStreamCategoryCount(val category: CloudStreamCategory, val count: Int)

/** Categories present in [plugins], in [CloudStreamCategory] order, without empty ones. */
internal fun cloudStreamCategoryCounts(plugins: List<CloudStreamPluginItem>): List<CloudStreamCategoryCount> {
    val counts = IntArray(CloudStreamCategory.entries.size)
    plugins.forEach { plugin -> plugin.cloudStreamCategories().forEach { counts[it.ordinal]++ } }
    return CloudStreamCategory.entries.mapNotNull { category ->
        counts[category.ordinal].takeIf { it > 0 }?.let { CloudStreamCategoryCount(category, it) }
    }
}

internal fun cloudStreamLanguages(plugins: List<CloudStreamPluginItem>): List<String> =
    plugins.mapNotNull { it.metadata.language?.trim()?.takeIf(String::isNotEmpty) }.distinct().sorted()

/**
 * Recommended order puts what needs attention first (updates, then problems), then
 * enabled, then installed-but-off, then not installed; names break ties.
 */
internal fun sortCloudStreamHubPlugins(
    plugins: List<CloudStreamPluginItem>,
    sort: CloudStreamSort,
): List<CloudStreamPluginItem> {
    val byName = compareBy<CloudStreamPluginItem> { it.metadata.name.lowercase() }.thenBy { it.metadata.id.value }
    return when (sort) {
        CloudStreamSort.Name -> plugins.sortedWith(byName)
        CloudStreamSort.RecentlyInstalled -> plugins.sortedWith(
            compareBy<CloudStreamPluginItem> { !it.isInstalled }
                .thenByDescending { it.installedAtEpochMs }
                .then(byName),
        )
        CloudStreamSort.Recommended -> plugins.sortedWith(compareBy<CloudStreamPluginItem> { cloudStreamAttentionRank(it) }.then(byName))
    }
}

internal fun cloudStreamAttentionRank(plugin: CloudStreamPluginItem): Int = when {
    plugin.hasUpdate -> 0
    plugin.hasProblem -> 1
    plugin.isInstalled && plugin.enabled -> 2
    plugin.isInstalled -> 3
    else -> 4
}

internal data class CloudStreamPluginGroup(
    val repositoryUrl: String,
    val displayName: String,
    val plugins: List<CloudStreamPluginItem>,
)

/** Groups by publishing repository, ordered by visible repository name; plugin order is kept. */
internal fun groupCloudStreamPluginsByRepository(
    plugins: List<CloudStreamPluginItem>,
    repositoryNames: Map<String, String>,
): List<CloudStreamPluginGroup> = plugins
    .groupBy { it.metadata.repositoryManifestUrl }
    .map { (url, rows) ->
        CloudStreamPluginGroup(
            repositoryUrl = url,
            displayName = cloudStreamPickerRepositoryDisplayName(url, repositoryNames[url]),
            plugins = rows,
        )
    }
    .sortedWith(compareBy<CloudStreamPluginGroup>({ it.displayName.lowercase() }, { it.repositoryUrl }))

internal fun cloudStreamRepositoryNames(repositories: List<CloudStreamRepositoryItem>): Map<String, String> =
    repositories.associate { it.manifest.sourceUrl to it.manifest.name }

// ---- Per-plugin presentation ---------------------------------------------------

/** The single state a row shows, most important first. */
internal enum class CloudStreamPluginState {
    Installing,
    Error,
    UpdateAvailable,
    Unverified,
    Unavailable,
    Incompatible,
    Enabled,
    Disabled,
    NotInstalled,
}

internal enum class CloudStreamPluginAction { Install, Update, Reinstall, Retry }

/** Why a toggle/install is not possible right now. */
internal enum class CloudStreamPluginBlocker { SecurityWarning, NotInstalled, Unverified, Down, Incompatible }

internal data class CloudStreamPluginPresentation(
    val state: CloudStreamPluginState,
    /** Main call to action for the row, or null when the switch is the only control. */
    val primaryAction: CloudStreamPluginAction?,
    val canInstall: Boolean,
    val canToggle: Boolean,
    val toggleBlockers: List<CloudStreamPluginBlocker>,
    val installBlockers: List<CloudStreamPluginBlocker>,
)

internal fun cloudStreamPluginPresentation(
    plugin: CloudStreamPluginItem,
    securityWarningAccepted: Boolean,
): CloudStreamPluginPresentation {
    val down = !plugin.metadata.status.canInstall
    val incompatible = !plugin.compatibility.isRunnable
    // Mirrors the repository gate in setPluginEnabled (installed + verified + compatible + not down).
    val toggleBlockers = buildList {
        if (!plugin.isInstalled) add(CloudStreamPluginBlocker.NotInstalled)
        if (plugin.isInstalled && !plugin.verified) add(CloudStreamPluginBlocker.Unverified)
        if (down) add(CloudStreamPluginBlocker.Down)
        if (incompatible) add(CloudStreamPluginBlocker.Incompatible)
    }
    val installBlockers = buildList {
        if (!securityWarningAccepted) add(CloudStreamPluginBlocker.SecurityWarning)
        if (down) add(CloudStreamPluginBlocker.Down)
        if (incompatible) add(CloudStreamPluginBlocker.Incompatible)
    }
    val canInstall = !plugin.isInstalling && installBlockers.isEmpty()
    val state = when {
        plugin.isInstalling -> CloudStreamPluginState.Installing
        plugin.errorMessage != null -> CloudStreamPluginState.Error
        plugin.hasUpdate && !down && !incompatible -> CloudStreamPluginState.UpdateAvailable
        plugin.isInstalled && !plugin.verified -> CloudStreamPluginState.Unverified
        incompatible -> CloudStreamPluginState.Incompatible
        down -> CloudStreamPluginState.Unavailable
        plugin.isInstalled && plugin.enabled -> CloudStreamPluginState.Enabled
        plugin.isInstalled -> CloudStreamPluginState.Disabled
        else -> CloudStreamPluginState.NotInstalled
    }
    val primaryAction = when {
        plugin.isInstalling -> null
        !plugin.isInstalled -> CloudStreamPluginAction.Install
        plugin.hasUpdate -> CloudStreamPluginAction.Update
        !plugin.verified -> CloudStreamPluginAction.Reinstall
        // A damaged/changed local file cannot be fixed by reloading it.
        isCloudStreamPackageIntegrityFailure(plugin.errorMessage) -> CloudStreamPluginAction.Reinstall
        plugin.errorMessage != null -> CloudStreamPluginAction.Retry
        else -> null
    }?.takeIf { action ->
        // Retry of a load error reloads the package first, so it does not need install permission.
        action == CloudStreamPluginAction.Retry || canInstall || installBlockers == listOf(CloudStreamPluginBlocker.SecurityWarning)
    }
    return CloudStreamPluginPresentation(
        state = state,
        primaryAction = primaryAction,
        canInstall = canInstall,
        canToggle = toggleBlockers.isEmpty() && !plugin.isInstalling,
        toggleBlockers = toggleBlockers,
        installBlockers = installBlockers,
    )
}

/** Plugins an "Install and enable all" pass would act on (unchanged rule from the old settings page). */
internal fun cloudStreamBulkInstallTargets(plugins: List<CloudStreamPluginItem>): List<CloudStreamPluginItem> =
    plugins.filter { item ->
        !item.isInstalling &&
            item.metadata.status.canInstall &&
            item.compatibility.isRunnable &&
            (!item.isRunnable || item.hasUpdate || !item.isInstalled || !item.verified)
    }

/** Installed plugins with a newer, installable version. */
internal fun cloudStreamUpdateTargets(plugins: List<CloudStreamPluginItem>): List<CloudStreamPluginItem> =
    plugins.filter { item ->
        item.hasUpdate && !item.isInstalling && item.metadata.status.canInstall && item.compatibility.isRunnable
    }

// ---- Home source ---------------------------------------------------------------

/** Plugins offered as a Home source: everything installed (disabled ones can be switched on in place). */
internal fun cloudStreamHomeSourceCandidates(
    plugins: List<CloudStreamPluginItem>,
    category: CloudStreamCategory?,
    query: String,
): List<CloudStreamPluginItem> = plugins
    .filter { it.isInstalled }
    .filter { category == null || category in it.cloudStreamCategories() }
    .filter { it.metadata.name.contains(query.trim(), ignoreCase = true) }

/** What tapping a Home source card does. */
internal enum class CloudStreamHomeSourceTap { Select, EnableAndSelect, OpenDetails }

internal fun cloudStreamHomeSourceTap(
    plugin: CloudStreamPluginItem,
    securityWarningAccepted: Boolean,
): CloudStreamHomeSourceTap = when {
    plugin.isRunnable -> CloudStreamHomeSourceTap.Select
    cloudStreamPluginPresentation(plugin, securityWarningAccepted).canToggle && !plugin.enabled ->
        CloudStreamHomeSourceTap.EnableAndSelect
    else -> CloudStreamHomeSourceTap.OpenDetails
}

// ---- Repository input ----------------------------------------------------------

internal enum class CloudStreamRepositoryInputKind { Blank, Discovery, ShortCode, Url, Invalid }

/**
 * Mirrors CloudStreamRepository.resolveCloudStreamRepositoryInput so the add sheet
 * can tell the user what will happen before they submit. "MegaRepo"/"MegaProvider"
 * load the community repository list instead of a single repository.
 */
internal fun classifyCloudStreamRepositoryInput(raw: String): CloudStreamRepositoryInputKind {
    val trimmed = raw.trim()
    return when {
        trimmed.isEmpty() -> CloudStreamRepositoryInputKind.Blank
        isCloudStreamDiscoveryInput(trimmed) -> CloudStreamRepositoryInputKind.Discovery
        trimmed.startsWith("!") || trimmed.matches(SHORT_CODE_PATTERN) -> CloudStreamRepositoryInputKind.ShortCode
        trimmed.any(Char::isWhitespace) -> CloudStreamRepositoryInputKind.Invalid
        else -> CloudStreamRepositoryInputKind.Url
    }
}

private val SHORT_CODE_PATTERN = Regex("^[a-zA-Z0-9!_-]+$")

internal fun isCloudStreamDiscoveryInput(value: String): Boolean {
    val trimmed = value.trim()
    return trimmed.equals("MegaProvider", ignoreCase = true) ||
        trimmed.equals("MegaRepo", ignoreCase = true) ||
        trimmed.contains("self-similarity/MegaRepo", ignoreCase = true)
}

internal const val CLOUDSTREAM_DISCOVERY_INPUT = "MegaRepo"

// ---- Undo snapshots ------------------------------------------------------------

internal data class CloudStreamRepositoryRemovalSnapshot(
    val repositoryUrl: String,
    val repositoryName: String,
    val enabledPluginIds: List<String>,
    val disabledInstalledPluginIds: List<String>,
)

/** Captures what removing a repository throws away, so Undo can re-add and reinstall it. */
internal fun cloudStreamRepositoryRemovalSnapshot(
    repositoryUrl: String,
    repositoryName: String,
    plugins: List<CloudStreamPluginItem>,
): CloudStreamRepositoryRemovalSnapshot {
    val installed = plugins.filter { it.metadata.repositoryManifestUrl == repositoryUrl && it.isInstalled }
    return CloudStreamRepositoryRemovalSnapshot(
        repositoryUrl = repositoryUrl,
        repositoryName = repositoryName,
        enabledPluginIds = installed.filter { it.enabled }.map { it.metadata.id.value },
        disabledInstalledPluginIds = installed.filterNot { it.enabled }.map { it.metadata.id.value },
    )
}

// ---- Formatting ----------------------------------------------------------------

/** >= 999_500 bytes renders as "1.0 MB" so 999_500..999_999 never shows "1000 KB". */
internal fun formatCloudStreamFileSize(bytes: Long): String =
    if (bytes >= 999_500L) {
        val tenths = (bytes + 50_000) / 100_000
        "${tenths / 10}.${tenths % 10} MB"
    } else {
        "${(bytes + 500) / 1_000} KB"
    }

internal fun CloudStreamPluginStatus.isNoteworthy(): Boolean =
    this == CloudStreamPluginStatus.Down || this == CloudStreamPluginStatus.Slow || this == CloudStreamPluginStatus.BetaOnly

// ---- Snapshot ------------------------------------------------------------------

/**
 * Everything the hub renders that is derived from [CloudStreamUiState] plus the
 * user's filters. Chip counts are facet counts: the status chips count what the
 * other filters (category, language, query) leave, and vice versa, so a chip never
 * promises results that its own selection would hide.
 */
internal data class CloudStreamHubSnapshot(
    val visibleExtensions: List<CloudStreamPluginItem>,
    val statusCounts: CloudStreamStatusCounts,
    val categoryCounts: List<CloudStreamCategoryCount>,
    val languages: List<String>,
    val homeGroups: List<CloudStreamPluginGroup>,
    val homeCategoryCounts: List<CloudStreamCategoryCount>,
    val installedCount: Int,
    val runnableCount: Int,
    val updateTargets: List<CloudStreamPluginItem>,
    val problemCount: Int,
    val bulkTargets: List<CloudStreamPluginItem>,
    val homeSelection: CloudStreamPickerSelection,
    val repositoryNames: Map<String, String>,
    /** Extensions the NSFW filter keeps out of every list and count above. */
    val hiddenNsfwCount: Int = 0,
)

/** Plugins the hub may show: everything except NSFW ones while the profile hides them. */
internal fun cloudStreamHubVisiblePlugins(state: CloudStreamUiState): List<CloudStreamPluginItem> =
    if (!state.hideNsfw) state.plugins else state.plugins.filterNot { isCloudStreamNsfw(it.metadata) }

/** How many plugins (optionally of one repository) the NSFW filter hides. */
internal fun cloudStreamHiddenNsfwCount(state: CloudStreamUiState, repositoryUrl: String? = null): Int =
    if (!state.hideNsfw) {
        0
    } else {
        state.plugins.count {
            (repositoryUrl == null || it.metadata.repositoryManifestUrl == repositoryUrl) && isCloudStreamNsfw(it.metadata)
        }
    }

internal fun buildCloudStreamHubSnapshot(
    state: CloudStreamUiState,
    filter: CloudStreamHubFilter,
    sort: CloudStreamSort,
    homeCategory: CloudStreamCategory?,
    homeQuery: String,
    selectedHomeProviderId: String?,
): CloudStreamHubSnapshot {
    val plugins = cloudStreamHubVisiblePlugins(state)
    val withoutStatus = filterCloudStreamHubPlugins(plugins, filter.copy(status = CloudStreamStatusFilter.All))
    val withoutCategory = filterCloudStreamHubPlugins(plugins, filter.copy(category = null))
    val visible = sortCloudStreamHubPlugins(filterCloudStreamHubPlugins(plugins, filter), sort)
    val repositoryNames = cloudStreamRepositoryNames(state.repositories)
    val installed = plugins.filter { it.isInstalled }
    val homeCandidates = cloudStreamHomeSourceCandidates(plugins, homeCategory, homeQuery)
        .sortedWith(compareBy<CloudStreamPluginItem> { it.metadata.name.lowercase() }.thenBy { it.metadata.id.value })
    val runnable = plugins.filter { it.isRunnable }
    return CloudStreamHubSnapshot(
        visibleExtensions = visible,
        statusCounts = cloudStreamStatusCounts(withoutStatus),
        categoryCounts = cloudStreamCategoryCounts(withoutCategory),
        languages = cloudStreamLanguages(plugins),
        homeGroups = groupCloudStreamPluginsByRepository(homeCandidates, repositoryNames),
        homeCategoryCounts = cloudStreamCategoryCounts(cloudStreamHomeSourceCandidates(plugins, null, homeQuery)),
        installedCount = installed.size,
        runnableCount = runnable.size,
        updateTargets = cloudStreamUpdateTargets(plugins),
        problemCount = plugins.count { it.hasProblem },
        bulkTargets = cloudStreamBulkInstallTargets(visible),
        homeSelection = resolveCloudStreamPickerSelection(runnable, selectedHomeProviderId),
        repositoryNames = repositoryNames,
        hiddenNsfwCount = state.plugins.size - plugins.size,
    )
}

/** Plugins published by one repository, in recommended order. */
internal fun cloudStreamRepositoryPlugins(
    state: CloudStreamUiState,
    repositoryUrl: String,
    filter: CloudStreamHubFilter,
    sort: CloudStreamSort,
): List<CloudStreamPluginItem> = sortCloudStreamHubPlugins(
    filterCloudStreamHubPlugins(cloudStreamHubVisiblePlugins(state).filter { it.metadata.repositoryManifestUrl == repositoryUrl }, filter),
    sort,
)

/** Discovered repositories that are not added yet. */
internal fun cloudStreamPendingDiscoveredRepositories(state: CloudStreamUiState) =
    state.repositories.map { it.manifest.sourceUrl }.toSet().let { added ->
        state.discoveredRepositories.filterNot { it.sourceUrl in added }
    }

// ---- Repository failures ---------------------------------------------------------

internal enum class CloudStreamRepositoryFailureKind { Offline, NotARepository, Other }

/**
 * Classifies the raw exception text of a failed repository fetch so the hub can
 * show "check your connection" or "this isn't a repository" instead of
 * "Unable to resolve host…" or "Unexpected JSON token at offset 0".
 */
internal fun cloudStreamRepositoryFailureKind(message: String?): CloudStreamRepositoryFailureKind {
    val text = message?.lowercase() ?: return CloudStreamRepositoryFailureKind.Other
    val offline = listOf(
        "unable to resolve host", "unknownhost", "no address associated", "failed to connect",
        "connection refused", "connection reset", "network is unreachable", "timeout", "timed out",
        "software caused connection abort", "unexpected end of stream", "the internet connection appears to be offline",
    )
    val notRepository = listOf(
        "unexpected json token", "json input", "expected start of the object", "is not a valid json",
        "missing required field", "field 'pluginlists' is required", "fields [", "illegal input",
    )
    return when {
        offline.any { it in text } -> CloudStreamRepositoryFailureKind.Offline
        notRepository.any { it in text } -> CloudStreamRepositoryFailureKind.NotARepository
        else -> CloudStreamRepositoryFailureKind.Other
    }
}

