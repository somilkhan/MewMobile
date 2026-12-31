package com.nuvio.app.features.plugins.cloudstream

import com.nuvio.app.features.cloudstream.CloudStreamCompatibility
import com.nuvio.app.features.cloudstream.CloudStreamPlatformSupport
import com.nuvio.app.features.cloudstream.CloudStreamPluginId
import com.nuvio.app.features.cloudstream.CloudStreamPluginItem
import com.nuvio.app.features.cloudstream.CloudStreamPluginMetadata
import com.nuvio.app.features.cloudstream.CloudStreamPluginStatus
import com.nuvio.app.features.cloudstream.CloudStreamRepositoryItem
import com.nuvio.app.features.cloudstream.CloudStreamRepositoryManifest
import com.nuvio.app.features.cloudstream.CloudStreamRuntimeKind
import com.nuvio.app.features.cloudstream.CloudStreamTvType
import com.nuvio.app.features.cloudstream.CloudStreamUiState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CloudStreamHubLogicTest {
    private val repoA = "https://a.example/repo.json"
    private val repoB = "https://b.example/repo.json"

    private val enabled = plugin("Alpha", types = listOf(CloudStreamTvType.Movie, CloudStreamTvType.TvSeries), language = "en")
    private val disabled = plugin("Beta", enabled = false, types = listOf(CloudStreamTvType.Anime), language = "tr")
    private val update = plugin("Gamma", version = 3, installedVersion = 2, types = listOf(CloudStreamTvType.Movie), language = "en")
    private val broken = plugin("Delta", errorMessage = "load failed", types = listOf(CloudStreamTvType.Live))
    private val available = plugin("Epsilon", installedVersion = null, enabled = false, repositoryUrl = repoB, types = emptyList())
    private val unverified = plugin("Zeta", verified = false, repositoryUrl = repoB, types = listOf(CloudStreamTvType.Nsfw))
    private val all = listOf(enabled, disabled, update, broken, available, unverified)

    @Test
    fun statusFiltersMatchTheirMeaning() {
        fun names(status: CloudStreamStatusFilter) =
            filterCloudStreamHubPlugins(all, CloudStreamHubFilter(status = status)).map { it.metadata.name }.toSet()
        assertEquals(all.size, names(CloudStreamStatusFilter.All).size)
        assertEquals(setOf("Alpha", "Beta", "Gamma", "Delta", "Zeta"), names(CloudStreamStatusFilter.Installed))
        assertEquals(setOf("Alpha", "Gamma", "Delta", "Zeta"), names(CloudStreamStatusFilter.Enabled))
        assertEquals(setOf("Gamma"), names(CloudStreamStatusFilter.Updates))
        assertEquals(setOf("Delta", "Zeta"), names(CloudStreamStatusFilter.Errors))
        assertEquals(setOf("Epsilon"), names(CloudStreamStatusFilter.Available))
    }

    @Test
    fun statusCountsAgreeWithFilters() {
        val counts = cloudStreamStatusCounts(all)
        CloudStreamStatusFilter.entries.forEach { status ->
            assertEquals(
                filterCloudStreamHubPlugins(all, CloudStreamHubFilter(status = status)).size,
                counts[status],
                "count for $status",
            )
        }
    }

    @Test
    fun categoriesMapTvTypesAndDefaultToOther() {
        assertEquals(setOf(CloudStreamCategory.Movies, CloudStreamCategory.Series), enabled.cloudStreamCategories())
        assertEquals(setOf(CloudStreamCategory.Other), available.cloudStreamCategories())
        val anime = plugin("Ova", types = listOf(CloudStreamTvType.Ova))
        assertEquals(setOf(CloudStreamCategory.Anime), anime.cloudStreamCategories())
    }

    @Test
    fun categoryCountsSkipEmptyCategoriesAndKeepEnumOrder() {
        val counts = cloudStreamCategoryCounts(all)
        assertTrue(counts.all { it.count > 0 })
        assertEquals(2, counts.first { it.category == CloudStreamCategory.Movies }.count)
        assertEquals(counts.map { it.category }, counts.map { it.category }.sortedBy { it.ordinal })
    }

    @Test
    fun queryMatchesNameAuthorAndLanguageCaseInsensitively() {
        val matches = filterCloudStreamHubPlugins(all, CloudStreamHubFilter(query = "  alp "))
        assertEquals(listOf("Alpha"), matches.map { it.metadata.name })
        assertEquals(
            setOf("Beta"),
            filterCloudStreamHubPlugins(all, CloudStreamHubFilter(languages = setOf("tr"))).map { it.metadata.name }.toSet(),
        )
        assertTrue(CloudStreamHubFilter(query = "x").isActive)
        assertFalse(CloudStreamHubFilter(query = "  ").isActive)
    }

    @Test
    fun recommendedSortPutsUpdatesThenProblemsFirst() {
        val sorted = sortCloudStreamHubPlugins(all, CloudStreamSort.Recommended).map { it.metadata.name }
        assertEquals("Gamma", sorted.first())
        assertEquals(setOf("Delta", "Zeta"), sorted.subList(1, 3).toSet())
        assertEquals("Epsilon", sorted.last())
        assertEquals(all.map { it.metadata.name }.sorted(), sortCloudStreamHubPlugins(all, CloudStreamSort.Name).map { it.metadata.name })
    }

    @Test
    fun recentlyInstalledSortsInstalledByTimeThenAvailable() {
        val older = plugin("Old", installedAt = 10)
        val newer = plugin("New", installedAt = 20)
        val sorted = sortCloudStreamHubPlugins(listOf(available, older, newer), CloudStreamSort.RecentlyInstalled)
        assertEquals(listOf("New", "Old", "Epsilon"), sorted.map { it.metadata.name })
    }

    @Test
    fun groupsByRepositoryNameAlphabetically() {
        val groups = groupCloudStreamPluginsByRepository(all, mapOf(repoA to "Zulu repo", repoB to "Alpha repo"))
        assertEquals(listOf("Alpha repo", "Zulu repo"), groups.map { it.displayName })
        assertEquals(setOf("Epsilon", "Zeta"), groups.first().plugins.map { it.metadata.name }.toSet())
    }

    @Test
    fun presentationPicksOnePrimaryActionAndState() {
        assertEquals(CloudStreamPluginAction.Install, cloudStreamPluginPresentation(available, true).primaryAction)
        assertEquals(CloudStreamPluginAction.Update, cloudStreamPluginPresentation(update, true).primaryAction)
        assertEquals(CloudStreamPluginAction.Reinstall, cloudStreamPluginPresentation(unverified, true).primaryAction)
        assertEquals(CloudStreamPluginAction.Retry, cloudStreamPluginPresentation(broken, true).primaryAction)
        assertNull(cloudStreamPluginPresentation(enabled, true).primaryAction)
        assertEquals(CloudStreamPluginState.Error, cloudStreamPluginPresentation(broken, true).state)
        assertEquals(CloudStreamPluginState.Disabled, cloudStreamPluginPresentation(disabled, true).state)
        assertEquals(CloudStreamPluginState.NotInstalled, cloudStreamPluginPresentation(available, true).state)
    }

    @Test
    fun securityWarningGatesInstallButKeepsTheActionVisible() {
        val presentation = cloudStreamPluginPresentation(available, securityWarningAccepted = false)
        assertFalse(presentation.canInstall)
        assertEquals(listOf(CloudStreamPluginBlocker.SecurityWarning), presentation.installBlockers)
        assertEquals(CloudStreamPluginAction.Install, presentation.primaryAction)
    }

    @Test
    fun downOrIncompatiblePluginsCannotInstallOrToggle() {
        val down = plugin("Down", status = CloudStreamPluginStatus.Down)
        val p = cloudStreamPluginPresentation(down, true)
        assertFalse(p.canToggle)
        assertTrue(CloudStreamPluginBlocker.Down in p.toggleBlockers)
        val incompatible = plugin("Dex", runtime = CloudStreamRuntimeKind.UnsupportedAndroidDex, installedVersion = null, enabled = false)
        val q = cloudStreamPluginPresentation(incompatible, true)
        assertEquals(CloudStreamPluginState.Incompatible, q.state)
        assertNull(q.primaryAction)
        assertTrue(cloudStreamBulkInstallTargets(listOf(down, incompatible)).isEmpty())
    }

    @Test
    fun enabledButNotRunnableIsAProblemAndDelistedHasNoUpdate() {
        val downButEnabled = plugin("DownOn", status = CloudStreamPluginStatus.Down)
        assertTrue(downButEnabled.enabled && !downButEnabled.isRunnable)
        assertTrue(downButEnabled.hasProblem)
        assertEquals(CloudStreamPluginState.Unavailable, cloudStreamPluginPresentation(downButEnabled, true).state)
        val delisted = plugin("Gone", version = 5, installedVersion = 1).copy(delisted = true)
        assertFalse(delisted.hasUpdate)
        assertFalse(delisted.hasProblem)
        assertTrue(cloudStreamUpdateTargets(listOf(delisted)).isEmpty())
    }

    @Test
    fun notInstalledPluginsCannotBeToggled() {
        val p = cloudStreamPluginPresentation(available, true)
        assertFalse(p.canToggle)
        assertEquals(listOf(CloudStreamPluginBlocker.NotInstalled), p.toggleBlockers)
    }

    @Test
    fun updateAndBulkTargets() {
        assertEquals(listOf("Gamma"), cloudStreamUpdateTargets(all).map { it.metadata.name })
        // Bulk install covers not-installed, outdated, unverified and installed-but-not-runnable.
        assertEquals(
            setOf("Beta", "Gamma", "Epsilon", "Zeta"),
            cloudStreamBulkInstallTargets(all).map { it.metadata.name }.toSet(),
        )
    }

    @Test
    fun homeSourceCandidatesAndTapBehaviour() {
        val candidates = cloudStreamHomeSourceCandidates(all, category = null, query = "")
        assertFalse(available in candidates, "not-installed plugins are not Home sources")
        assertTrue(disabled in candidates)
        assertEquals(listOf(disabled), cloudStreamHomeSourceCandidates(all, CloudStreamCategory.Anime, ""))
        assertEquals(listOf(enabled), cloudStreamHomeSourceCandidates(all, null, "alph"))

        assertEquals(CloudStreamHomeSourceTap.Select, cloudStreamHomeSourceTap(enabled, true))
        assertEquals(CloudStreamHomeSourceTap.EnableAndSelect, cloudStreamHomeSourceTap(disabled, true))
        assertEquals(CloudStreamHomeSourceTap.OpenDetails, cloudStreamHomeSourceTap(unverified, true))
    }

    @Test
    fun classifiesRepositoryInput() {
        assertEquals(CloudStreamRepositoryInputKind.Blank, classifyCloudStreamRepositoryInput("   "))
        assertEquals(CloudStreamRepositoryInputKind.Discovery, classifyCloudStreamRepositoryInput("megarepo"))
        assertEquals(CloudStreamRepositoryInputKind.Discovery, classifyCloudStreamRepositoryInput("MegaProvider"))
        assertEquals(CloudStreamRepositoryInputKind.ShortCode, classifyCloudStreamRepositoryInput("cspr"))
        assertEquals(CloudStreamRepositoryInputKind.Url, classifyCloudStreamRepositoryInput(" https://x.example/repo.json "))
        assertEquals(CloudStreamRepositoryInputKind.Invalid, classifyCloudStreamRepositoryInput("two words"))
        assertTrue(isCloudStreamDiscoveryInput(CLOUDSTREAM_DISCOVERY_INPUT))
    }

    @Test
    fun removalSnapshotSeparatesEnabledFromDisabled() {
        val snapshot = cloudStreamRepositoryRemovalSnapshot(repoA, "A", all)
        assertEquals(
            setOf(enabled, update, broken).map { it.metadata.id.value }.toSet(),
            snapshot.enabledPluginIds.toSet(),
        )
        assertEquals(listOf(disabled.metadata.id.value), snapshot.disabledInstalledPluginIds)
    }

    @Test
    fun formatsFileSizes() {
        assertEquals("1 KB", formatCloudStreamFileSize(1_000))
        assertEquals("999 KB", formatCloudStreamFileSize(999_499))
        assertEquals("1.0 MB", formatCloudStreamFileSize(999_500))
        assertEquals("2.5 MB", formatCloudStreamFileSize(2_500_000))
    }

    @Test
    fun snapshotFacetCountsIgnoreTheirOwnFacet() {
        val state = CloudStreamUiState(
            repositories = listOf(repository(repoA, "Repo A"), repository(repoB, "Repo B")),
            plugins = all,
            hideNsfw = false,
        )
        val filter = CloudStreamHubFilter(status = CloudStreamStatusFilter.Updates, category = CloudStreamCategory.Live)
        val snapshot = buildCloudStreamHubSnapshot(state, filter, CloudStreamSort.Recommended, null, "", selectedHomeProviderId = null)
        assertTrue(snapshot.visibleExtensions.isEmpty())
        // Status chips are counted within the Live category, category chips within Updates.
        assertEquals(1, snapshot.statusCounts.all)
        assertEquals(1, snapshot.statusCounts.errors)
        assertEquals(listOf(CloudStreamCategory.Movies), snapshot.categoryCounts.map { it.category })
        assertEquals(5, snapshot.installedCount)
        assertEquals(listOf("Repo A", "Repo B"), snapshot.homeGroups.map { it.displayName })
        assertNull(snapshot.homeSelection.checkedProviderId)
        assertEquals(listOf("en", "tr"), snapshot.languages)
    }

    @Test
    fun nsfwFilterHidesNsfwPluginsFromListsCountsAndCategories() {
        val state = CloudStreamUiState(
            repositories = listOf(repository(repoA, "Repo A"), repository(repoB, "Repo B")),
            plugins = all,
        )
        assertTrue(state.hideNsfw, "NSFW extensions are hidden by default")
        val snapshot = buildCloudStreamHubSnapshot(state, CloudStreamHubFilter(), CloudStreamSort.Recommended, null, "", null)
        assertEquals(1, snapshot.hiddenNsfwCount)
        assertTrue(snapshot.visibleExtensions.none { it.metadata.name == "Zeta" })
        assertEquals(all.size - 1, snapshot.statusCounts.all)
        assertEquals(4, snapshot.installedCount)
        assertTrue(snapshot.categoryCounts.none { it.category == CloudStreamCategory.Nsfw })
        assertTrue(snapshot.bulkTargets.none { it.metadata.name == "Zeta" })
        assertEquals(1, cloudStreamHiddenNsfwCount(state, repoB))
        assertEquals(0, cloudStreamHiddenNsfwCount(state, repoA))
        assertTrue(cloudStreamRepositoryPlugins(state, repoB, CloudStreamHubFilter(), CloudStreamSort.Recommended).none { it.metadata.name == "Zeta" })

        val shown = buildCloudStreamHubSnapshot(state.copy(hideNsfw = false), CloudStreamHubFilter(), CloudStreamSort.Recommended, null, "", null)
        assertEquals(0, shown.hiddenNsfwCount)
        assertTrue(shown.visibleExtensions.any { it.metadata.name == "Zeta" })
    }

    @Test
    fun classifiesRepositoryFailures() {
        assertEquals(
            CloudStreamRepositoryFailureKind.Offline,
            cloudStreamRepositoryFailureKind("Unable to resolve host \"raw.githubusercontent.com\": No address associated with hostname"),
        )
        assertEquals(CloudStreamRepositoryFailureKind.Offline, cloudStreamRepositoryFailureKind("timeout"))
        assertEquals(
            CloudStreamRepositoryFailureKind.NotARepository,
            cloudStreamRepositoryFailureKind("Unexpected JSON token at offset 0: Expected start of the object '{'"),
        )
        assertEquals(CloudStreamRepositoryFailureKind.Other, cloudStreamRepositoryFailureKind("HTTP 404"))
        assertEquals(CloudStreamRepositoryFailureKind.Other, cloudStreamRepositoryFailureKind(null))
    }

    @Test
    fun snapshotHomeSelectionFallsBackWhenSelectedSourceIsNotRunnable() {
        val state = CloudStreamUiState(plugins = all, hideNsfw = false)
        val selected = buildCloudStreamHubSnapshot(state, CloudStreamHubFilter(), CloudStreamSort.Recommended, null, "", enabled.metadata.id.value)
        assertEquals(enabled.metadata.id.value, selected.homeSelection.checkedProviderId)
        val stale = buildCloudStreamHubSnapshot(state, CloudStreamHubFilter(), CloudStreamSort.Recommended, null, "", disabled.metadata.id.value)
        assertNull(stale.homeSelection.checkedProviderId)
        assertTrue(stale.homeSelection.isStale)
    }

    @Test
    fun pendingDiscoveredRepositoriesExcludeAddedOnes() {
        val state = CloudStreamUiState(
            repositories = listOf(repository(repoA, "A")),
            discoveredRepositories = listOf(repository(repoA, "A").manifest, repository(repoB, "B").manifest),
        )
        assertEquals(listOf(repoB), cloudStreamPendingDiscoveredRepositories(state).map { it.sourceUrl })
    }

    private fun repository(url: String, name: String) = CloudStreamRepositoryItem(
        manifest = CloudStreamRepositoryManifest(
            sourceUrl = url,
            name = name,
            description = null,
            iconUrl = null,
            manifestVersion = 1,
            pluginListUrls = emptyList(),
        ),
    )

    private fun plugin(
        name: String,
        repositoryUrl: String = repoA,
        version: Int = 1,
        installedVersion: Int? = 1,
        enabled: Boolean = true,
        verified: Boolean = true,
        errorMessage: String? = null,
        status: CloudStreamPluginStatus = CloudStreamPluginStatus.Ok,
        runtime: CloudStreamRuntimeKind = CloudStreamRuntimeKind.PrecompiledCrossPlatformAdapter,
        types: List<CloudStreamTvType> = listOf(CloudStreamTvType.Movie),
        language: String? = null,
        installedAt: Long = 0L,
    ): CloudStreamPluginItem = CloudStreamPluginItem(
        metadata = CloudStreamPluginMetadata(
            id = CloudStreamPluginId(repositoryUrl, internalName = name),
            repositoryManifestUrl = repositoryUrl,
            packageUrl = "$repositoryUrl/$name.cs3",
            status = status,
            version = version,
            name = name,
            internalName = name,
            authors = emptyList(),
            description = null,
            fileSize = null,
            projectUrl = null,
            language = language,
            tvTypes = types,
            rawTvTypes = types.map { it.name },
            iconUrl = null,
            apiVersion = 1,
            fileHash = null,
        ),
        compatibility = CloudStreamCompatibility(
            runtimeKind = runtime,
            platformSupport = if (runtime == CloudStreamRuntimeKind.PrecompiledCrossPlatformAdapter) {
                CloudStreamPlatformSupport.AndroidAndIos
            } else {
                CloudStreamPlatformSupport.AndroidOnly
            },
            reason = "",
        ),
        installedVersion = installedVersion,
        installedAtEpochMs = installedAt,
        enabled = enabled,
        verified = verified,
        errorMessage = errorMessage,
    )
}
