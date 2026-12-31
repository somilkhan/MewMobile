package com.nuvio.app.features.home

import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import com.nuvio.app.features.cloudstream.CloudStreamCompatibility
import com.nuvio.app.features.cloudstream.CloudStreamPlatformSupport
import com.nuvio.app.features.cloudstream.CloudStreamPluginId
import com.nuvio.app.features.cloudstream.CloudStreamPluginItem
import com.nuvio.app.features.cloudstream.CloudStreamPluginMetadata
import com.nuvio.app.features.cloudstream.CloudStreamPluginStatus
import com.nuvio.app.features.cloudstream.CloudStreamRuntimeKind
import com.nuvio.app.features.cloudstream.CloudStreamSearchItem
import com.nuvio.app.features.cloudstream.CloudStreamTvType
import com.nuvio.app.features.settings.NuvioCloudStreamHomeMode

class HomeCloudStreamProviderSelectionTest {
    @Test
    fun keepsSelectedProviderWhenCloudStreamIsTheOnlyDiscoverySource() {
        assertEquals(
            "provider-a",
            effectiveHomeCloudStreamProviderId(
                selectedProviderId = "provider-a",
                hasAddonCatalogs = false,
                mode = NuvioCloudStreamHomeMode.Auto,
            ),
        )
    }

    @Test
    fun hidesCloudStreamHomeCatalogsWhenAddonCatalogsAreAvailable() {
        assertEquals(
            false,
            shouldShowCloudStreamHomeCatalogs(
                hasAddonCatalogs = true,
                tmdbEnabled = true,
                mode = NuvioCloudStreamHomeMode.Auto,
            ),
        )
    }

    @Test
    fun showsCloudStreamHomeCatalogsAsFallbackWhenNoAddonCatalogsAreEnabled() {
        assertEquals(
            true,
            shouldShowCloudStreamHomeCatalogs(
                hasAddonCatalogs = false,
                tmdbEnabled = true,
                mode = NuvioCloudStreamHomeMode.Auto,
            ),
        )
        assertEquals(
            false,
            shouldShowCloudStreamHomeCatalogs(
                hasAddonCatalogs = false,
                tmdbEnabled = false,
                mode = NuvioCloudStreamHomeMode.Auto,
            ),
        )
    }

    @Test
    fun leavesAllProvidersSelectedWhenNoProviderWasChosen() {
        assertEquals(
            null,
            effectiveHomeCloudStreamProviderId(
                selectedProviderId = null,
                hasAddonCatalogs = false,
                mode = NuvioCloudStreamHomeMode.Auto,
            ),
        )
    }

    @Test
    fun cloudStreamSectionKeyKeepsProviderAndFullCategoryIdentity() {
        val provider = "provider-storage-key"
        assertEquals("cloudstream:provider-storage-key:0:Movies", cloudStreamSectionKey(provider, "Movies"))
        assertNotEquals(cloudStreamSectionKey(provider, "Aa"), cloudStreamSectionKey(provider, "BB"))
        assertNotEquals(cloudStreamSectionKey("provider-a", "Movies"), cloudStreamSectionKey("provider-b", "Movies"))
    }
    @Test
    fun mapsEveryNonEmptyRawCatalogCategoryForProvider() {
        val providerId = "cs-provider"
        val sections = buildCloudStreamHomeSections(
            providerStorageKey = "provider-storage-key",
            providerId = providerId,
            providerName = "Example Extension",
            categories = listOf(
                "Movies" to listOf(CloudStreamSearchItem(providerId, "movie-1", "Movie", CloudStreamTvType.Movie)),
                "Series" to listOf(CloudStreamSearchItem(providerId, "series-1", "Series", CloudStreamTvType.TvSeries)),
                "Empty" to emptyList(),
            ),
        )

        assertEquals(2, sections.size)
        assertEquals(listOf("Movies", "Series"), sections.map { it.title })
        assertEquals(listOf("cloudstream:provider-storage-key:0:Movies", "cloudstream:provider-storage-key:1:Series"), sections.map { it.key })
        assertTrue(sections.all { (it.target as com.nuvio.app.features.catalog.CatalogTarget.CloudStream).providerId == providerId })
    }

    @Test
    fun pickerSelectionFallsBackToAllExtensionsWithoutSelection() {
        val selection = resolveCloudStreamPickerSelection(
            runnableProviders = listOf(runnableProvider("Alpha"), runnableProvider("Beta")),
            selectedProviderId = null,
        )

        assertEquals(CLOUDSTREAM_ALL_EXTENSIONS_LABEL, selection.label)
        assertNull(selection.checkedProviderId)
        assertNull(selection.effectiveProviderId)
        assertFalse(selection.isStale)
    }

    @Test
    fun pickerSelectionUsesRunnableProviderForValidSelection() {
        val alpha = runnableProvider("Alpha")
        val selection = resolveCloudStreamPickerSelection(
            runnableProviders = listOf(alpha, runnableProvider("Beta")),
            selectedProviderId = alpha.metadata.id.value,
        )

        assertEquals("Alpha", selection.label)
        assertEquals(alpha.metadata.id.value, selection.checkedProviderId)
        assertEquals(alpha.metadata.id.value, selection.effectiveProviderId)
        assertFalse(selection.isStale)
    }

    @Test
    fun pickerSelectionDisplaysStaleSelectionAsAllExtensions() {
        val selection = resolveCloudStreamPickerSelection(
            runnableProviders = listOf(runnableProvider("Alpha")),
            selectedProviderId = "https://example.com/repo.json#Removed",
        )

        // The label and the checked row agree: stale means "all", not "All sources with no check".
        assertEquals(CLOUDSTREAM_ALL_EXTENSIONS_LABEL, selection.label)
        assertNull(selection.checkedProviderId)
        assertNull(selection.effectiveProviderId)
        assertTrue(selection.isStale)
    }

    @Test
    fun pickerSelectionWithOneProviderStaysOnAllUntilPicked() {
        val only = runnableProvider("Only")

        val all = resolveCloudStreamPickerSelection(listOf(only), selectedProviderId = null)
        assertEquals(CLOUDSTREAM_ALL_EXTENSIONS_LABEL, all.label)
        assertNull(all.checkedProviderId)

        val picked = resolveCloudStreamPickerSelection(listOf(only), selectedProviderId = only.metadata.id.value)
        assertEquals("Only", picked.label)
        assertEquals(only.metadata.id.value, picked.checkedProviderId)
    }

    @Test
    fun pickerSelectionWithNoProvidersIsAlwaysAllExtensions() {
        val noSelection = resolveCloudStreamPickerSelection(emptyList(), selectedProviderId = null)
        assertEquals(CLOUDSTREAM_ALL_EXTENSIONS_LABEL, noSelection.label)
        assertNull(noSelection.checkedProviderId)
        assertFalse(noSelection.isStale)

        val staleSelection = resolveCloudStreamPickerSelection(
            emptyList(),
            selectedProviderId = "https://example.com/repo.json#Gone",
        )
        assertEquals(CLOUDSTREAM_ALL_EXTENSIONS_LABEL, staleSelection.label)
        assertNull(staleSelection.checkedProviderId)
        assertTrue(staleSelection.isStale)
    }

    @Test
    fun selectHomeCloudStreamPluginsFallsBackToAllProvidersForStaleSelection() {
        val alpha = runnableProvider("Alpha")
        val beta = runnableProvider("Beta")
        val providers = listOf(alpha, beta)

        assertEquals(
            providers,
            selectHomeCloudStreamPlugins(
                plugins = providers,
                hasAddonCatalogs = false,
                selectedProviderId = "https://example.com/repo.json#Removed",
                mode = NuvioCloudStreamHomeMode.Auto,
            ),
        )
        assertEquals(
            listOf(alpha),
            selectHomeCloudStreamPlugins(
                plugins = providers,
                hasAddonCatalogs = false,
                selectedProviderId = alpha.metadata.id.value,
                mode = NuvioCloudStreamHomeMode.Auto,
            ),
        )
        assertEquals(
            emptyList(),
            selectHomeCloudStreamPlugins(
                plugins = emptyList(),
                hasAddonCatalogs = false,
                selectedProviderId = "https://example.com/repo.json#Removed",
                mode = NuvioCloudStreamHomeMode.Auto,
            ),
        )
        assertEquals(
            emptyList(),
            selectHomeCloudStreamPlugins(
                plugins = providers,
                hasAddonCatalogs = true,
                selectedProviderId = alpha.metadata.id.value,
                mode = NuvioCloudStreamHomeMode.Auto,
            ),
        )
    }

    @Test
    fun pickerSearchAppearsOnlyWhenTheProviderListGetsLong() {
        assertFalse(shouldShowCloudStreamPickerSearch(0))
        assertFalse(shouldShowCloudStreamPickerSearch(CLOUDSTREAM_PICKER_SEARCH_MIN_PROVIDERS))
        assertTrue(shouldShowCloudStreamPickerSearch(CLOUDSTREAM_PICKER_SEARCH_MIN_PROVIDERS + 1))
    }

    @Test
    fun pickerMenuFiltersProviderNamesCaseInsensitivelyAndKeepsRegistryOrder() {
        val providers = listOf(
            runnableProvider("Alpha"),
            runnableProvider("Beta"),
            runnableProvider("Alphabet"),
        )

        assertEquals(
            listOf("Alpha", "Beta", "Alphabet"),
            buildCloudStreamPickerMenuProviders(providers, query = "", selectedProviderId = null)
                .map { it.name },
        )
        assertEquals(
            listOf("Alpha", "Alphabet"),
            buildCloudStreamPickerMenuProviders(providers, query = "  ALP ", selectedProviderId = null)
                .map { it.name },
        )
        assertTrue(
            buildCloudStreamPickerMenuProviders(providers, query = "zzz", selectedProviderId = null)
                .isEmpty(),
        )
    }

    @Test
    fun pickerMenuMarksOnlyTheAppliedProviderRow() {
        val alpha = runnableProvider("Alpha")
        val beta = runnableProvider("Beta")

        val rows = buildCloudStreamPickerMenuProviders(
            runnableProviders = listOf(alpha, beta),
            query = "",
            selectedProviderId = beta.metadata.id.value,
        )

        assertEquals(listOf(false, true), rows.map { it.isSelected })
        assertEquals(beta.metadata.id.value, rows.single { it.isSelected }.id)
    }

    @Test
    fun pickerScrollIndexKeepsAllExtensionsAsRowZero() {
        val alpha = runnableProvider("Alpha")
        val beta = runnableProvider("Beta")

        assertEquals(0, cloudStreamPickerSelectedRowIndex(pickerEntries(listOf(alpha, beta))))
        // All extensions, repository header, Alpha, Beta.
        assertEquals(
            3,
            cloudStreamPickerSelectedRowIndex(
                pickerEntries(listOf(alpha, beta), selectedProviderId = beta.metadata.id.value),
            ),
        )
        // Stale selection is not in the filtered list: fall back to the top row.
        assertEquals(
            0,
            cloudStreamPickerSelectedRowIndex(
                pickerEntries(
                    listOf(alpha),
                    selectedProviderId = "https://example.com/repo.json#Gone",
                ),
            ),
        )
    }

    @Test
    fun pickerGroupsProvidersByRepositoryAndSortsSectionsByName() {
        val zetaAlpha = runnableProvider("Alpha", repositoryUrl = "https://zeta.example/repo.json")
        val alphaBeta = runnableProvider("Beta", repositoryUrl = "https://alpha.example/repo.json")
        val zetaGamma = runnableProvider("Gamma", repositoryUrl = "https://zeta.example/repo.json")

        val groups = buildCloudStreamPickerMenuGroups(
            providers = buildCloudStreamPickerMenuProviders(
                runnableProviders = listOf(zetaAlpha, alphaBeta, zetaGamma),
                query = "",
                selectedProviderId = null,
            ),
            repositoryNames = mapOf(
                "https://zeta.example/repo.json" to "Zeta Repo",
                "https://alpha.example/repo.json" to "Alpha Repo",
            ),
        )

        assertEquals(listOf("Alpha Repo", "Zeta Repo"), groups.map { it.displayName })
        // Registry order is kept inside a repository group.
        assertEquals(listOf("Alpha", "Gamma"), groups[1].providers.map { it.name })

        // All extensions stays first, then one header per repository before its rows.
        assertEquals(
            listOf(
                "all_extensions",
                "repository:https://alpha.example/repo.json",
                alphaBeta.metadata.id.value,
                "repository:https://zeta.example/repo.json",
                zetaAlpha.metadata.id.value,
                zetaGamma.metadata.id.value,
            ),
            buildCloudStreamPickerMenuEntries(groups).map { it.key },
        )
    }

    @Test
    fun pickerRepositoryHeaderFallsBackToUrlHost() {
        assertEquals(
            "example.com",
            cloudStreamPickerRepositoryDisplayName(
                repositoryManifestUrl = "https://example.com/repo.json",
                repositoryName = null,
            ),
        )
        assertEquals(
            "example.com",
            cloudStreamPickerRepositoryDisplayName(
                repositoryManifestUrl = "https://example.com/repo.json",
                repositoryName = "  ",
            ),
        )
        assertEquals(
            "My Repo",
            cloudStreamPickerRepositoryDisplayName(
                repositoryManifestUrl = "https://example.com/repo.json",
                repositoryName = " My Repo ",
            ),
        )
        assertEquals(
            "cdn.example.com",
            cloudStreamRepositoryUrlHost("https://user@cdn.example.com:8443/repo.json"),
        )
        assertEquals("", cloudStreamRepositoryUrlHost(""))
    }

    @Test
    fun pickerMenuHeightFollowsAvailableSpaceWithinUsableBounds() {
        val medium = cloudStreamPickerMenuMaxHeight(300.dp)
        assertTrue(medium < 320.dp)
        assertTrue(medium >= 200.dp)
        assertEquals(200.dp, cloudStreamPickerMenuMaxHeight(50.dp))
        assertEquals(480.dp, cloudStreamPickerMenuMaxHeight(2_000.dp))
    }

    @Test
    fun homeEmptyCardOnlyForASelectedProviderThatProducedNothing() {
        assertTrue(
            shouldShowCloudStreamHomeEmptyCard(
                pickerVisible = true,
                selectedProviderName = "Alpha",
                cloudStreamSectionCount = 0,
                isLoading = false,
            ),
        )
        // While the shelves load, the picker spinner is the honest state.
        assertFalse(
            shouldShowCloudStreamHomeEmptyCard(
                pickerVisible = true,
                selectedProviderName = "Alpha",
                cloudStreamSectionCount = 0,
                isLoading = true,
            ),
        )
        assertFalse(
            shouldShowCloudStreamHomeEmptyCard(
                pickerVisible = true,
                selectedProviderName = "Alpha",
                cloudStreamSectionCount = 2,
                isLoading = false,
            ),
        )
        // "All extensions": one empty provider among many is not an empty Home.
        assertFalse(
            shouldShowCloudStreamHomeEmptyCard(
                pickerVisible = true,
                selectedProviderName = null,
                cloudStreamSectionCount = 0,
                isLoading = false,
            ),
        )
        assertFalse(
            shouldShowCloudStreamHomeEmptyCard(
                pickerVisible = false,
                selectedProviderName = "Alpha",
                cloudStreamSectionCount = 0,
                isLoading = false,
            ),
        )
    }

    @Test
    fun providerPickerRequiresDiscoveryAndRunnableProviders() {        assertTrue(
            shouldShowCloudStreamHomeProviderPicker(
                hasAddonCatalogs = false,
                runnableProviderCount = 1,
                discoveryAllowed = true,
                mode = NuvioCloudStreamHomeMode.Auto,
            ),
        )
        // Discovery off: the picker would be a dead control, so it is hidden.
        assertFalse(
            shouldShowCloudStreamHomeProviderPicker(
                hasAddonCatalogs = false,
                runnableProviderCount = 1,
                discoveryAllowed = false,
                mode = NuvioCloudStreamHomeMode.Auto,
            ),
        )
        assertFalse(
            shouldShowCloudStreamHomeProviderPicker(
                hasAddonCatalogs = true,
                runnableProviderCount = 1,
                discoveryAllowed = true,
                mode = NuvioCloudStreamHomeMode.Auto,
            ),
        )
        assertFalse(
            shouldShowCloudStreamHomeProviderPicker(
                hasAddonCatalogs = false,
                runnableProviderCount = 0,
                discoveryAllowed = true,
                mode = NuvioCloudStreamHomeMode.Auto,
            ),
        )
    }

    @Test
    fun cloudStreamOnHomeModesDriveShelves() {
        // Always: CloudStream shelves may share Home with add-on catalogs, but
        // TMDB discovery still has to be allowed.
        assertTrue(
            shouldShowCloudStreamHomeCatalogs(
                hasAddonCatalogs = true,
                tmdbEnabled = true,
                mode = NuvioCloudStreamHomeMode.Always,
            ),
        )
        assertTrue(
            shouldShowCloudStreamHomeCatalogs(
                hasAddonCatalogs = false,
                tmdbEnabled = true,
                mode = NuvioCloudStreamHomeMode.Always,
            ),
        )
        assertFalse(
            shouldShowCloudStreamHomeCatalogs(
                hasAddonCatalogs = true,
                tmdbEnabled = false,
                mode = NuvioCloudStreamHomeMode.Always,
            ),
        )
        // Auto: the previous fallback behaviour.
        assertFalse(
            shouldShowCloudStreamHomeCatalogs(
                hasAddonCatalogs = true,
                tmdbEnabled = true,
                mode = NuvioCloudStreamHomeMode.Auto,
            ),
        )
        assertTrue(
            shouldShowCloudStreamHomeCatalogs(
                hasAddonCatalogs = false,
                tmdbEnabled = true,
                mode = NuvioCloudStreamHomeMode.Auto,
            ),
        )
        // Off: no CloudStream shelves at all.
        assertFalse(
            shouldShowCloudStreamHomeCatalogs(
                hasAddonCatalogs = false,
                tmdbEnabled = true,
                mode = NuvioCloudStreamHomeMode.Off,
            ),
        )
        assertFalse(
            shouldShowCloudStreamHomeCatalogs(
                hasAddonCatalogs = true,
                tmdbEnabled = true,
                mode = NuvioCloudStreamHomeMode.Off,
            ),
        )
    }

    @Test
    fun cloudStreamOnHomeModesDrivePickerGate() {
        // Always ignores add-on catalogs but still needs a runnable provider and discovery.
        assertTrue(
            shouldShowCloudStreamHomeProviderPicker(
                hasAddonCatalogs = true,
                runnableProviderCount = 1,
                discoveryAllowed = true,
                mode = NuvioCloudStreamHomeMode.Always,
            ),
        )
        assertFalse(
            shouldShowCloudStreamHomeProviderPicker(
                hasAddonCatalogs = true,
                runnableProviderCount = 0,
                discoveryAllowed = true,
                mode = NuvioCloudStreamHomeMode.Always,
            ),
        )
        assertFalse(
            shouldShowCloudStreamHomeProviderPicker(
                hasAddonCatalogs = true,
                runnableProviderCount = 1,
                discoveryAllowed = false,
                mode = NuvioCloudStreamHomeMode.Always,
            ),
        )
        // Auto: add-on catalogs hide the pill.
        assertFalse(
            shouldShowCloudStreamHomeProviderPicker(
                hasAddonCatalogs = true,
                runnableProviderCount = 1,
                discoveryAllowed = true,
                mode = NuvioCloudStreamHomeMode.Auto,
            ),
        )
        assertTrue(
            shouldShowCloudStreamHomeProviderPicker(
                hasAddonCatalogs = false,
                runnableProviderCount = 1,
                discoveryAllowed = true,
                mode = NuvioCloudStreamHomeMode.Auto,
            ),
        )
        // Off: never.
        assertFalse(
            shouldShowCloudStreamHomeProviderPicker(
                hasAddonCatalogs = false,
                runnableProviderCount = 1,
                discoveryAllowed = true,
                mode = NuvioCloudStreamHomeMode.Off,
            ),
        )
    }

    @Test
    fun cloudStreamOnHomeModesDriveProviderSelectionAndPluginSelection() {
        val alpha = runnableProvider("Alpha")
        val beta = runnableProvider("Beta")

        // Always keeps the user's provider even when add-on catalogs exist.
        assertEquals(
            alpha.metadata.id.value,
            effectiveHomeCloudStreamProviderId(
                selectedProviderId = alpha.metadata.id.value,
                hasAddonCatalogs = true,
                mode = NuvioCloudStreamHomeMode.Always,
            ),
        )
        assertNull(
            effectiveHomeCloudStreamProviderId(
                selectedProviderId = alpha.metadata.id.value,
                hasAddonCatalogs = true,
                mode = NuvioCloudStreamHomeMode.Auto,
            ),
        )
        assertEquals(
            listOf(alpha),
            selectHomeCloudStreamPlugins(
                plugins = listOf(alpha, beta),
                hasAddonCatalogs = true,
                selectedProviderId = alpha.metadata.id.value,
                mode = NuvioCloudStreamHomeMode.Always,
            ),
        )
        assertEquals(
            emptyList(),
            selectHomeCloudStreamPlugins(
                plugins = listOf(alpha, beta),
                hasAddonCatalogs = false,
                selectedProviderId = alpha.metadata.id.value,
                mode = NuvioCloudStreamHomeMode.Off,
            ),
        )
    }

    /**
     * Regression: Home loaded before the extensions were installed/enabled kept its empty
     * result, so "All extensions" showed "No Home content available". A change in the
     * runnable set must trigger a Home reload.
     */
    @Test
    fun runnableCloudStreamSetChangeRequestsHomeReload() {
        val alpha = runnableProvider("Alpha")
        val beta = runnableProvider("Beta")
        val before = cloudStreamHomeRegistrySignature(registryRevision = 3, plugins = emptyList())
        val after = cloudStreamHomeRegistrySignature(registryRevision = 4, plugins = listOf(alpha, beta))
        assertTrue(shouldRefreshHomeForCloudStreamRegistry(before, after))
        // Disabling a provider changes the set too.
        val disabled = cloudStreamHomeRegistrySignature(4, listOf(alpha, beta.copy(enabled = false)))
        assertTrue(shouldRefreshHomeForCloudStreamRegistry(after, disabled))
        // Same set in another order is the same signature.
        assertFalse(
            shouldRefreshHomeForCloudStreamRegistry(
                after,
                cloudStreamHomeRegistrySignature(4, listOf(beta, alpha)),
            ),
        )
        // Before Home's first load the watcher stays quiet.
        assertFalse(shouldRefreshHomeForCloudStreamRegistry(null, after))
    }

    private fun pickerEntries(
        providers: List<CloudStreamPluginItem>,
        selectedProviderId: String? = null,
        query: String = "",
        repositoryNames: Map<String, String> = emptyMap(),
    ): List<CloudStreamPickerMenuEntry> = buildCloudStreamPickerMenuEntries(
        buildCloudStreamPickerMenuGroups(
            providers = buildCloudStreamPickerMenuProviders(
                runnableProviders = providers,
                query = query,
                selectedProviderId = selectedProviderId,
            ),
            repositoryNames = repositoryNames,
        ),
    )

    private fun runnableProvider(
        name: String,
        repositoryUrl: String = "https://example.com/repo.json",
    ): CloudStreamPluginItem = CloudStreamPluginItem(
        metadata = CloudStreamPluginMetadata(
            id = CloudStreamPluginId(repositoryUrl, internalName = name),
            repositoryManifestUrl = repositoryUrl,
            packageUrl = "$repositoryUrl/$name.cs3",
            status = CloudStreamPluginStatus.Ok,
            version = 1,
            name = name,
            internalName = name,
            authors = emptyList(),
            description = null,
            fileSize = null,
            projectUrl = null,
            language = null,
            tvTypes = listOf(CloudStreamTvType.Movie),
            rawTvTypes = listOf(CloudStreamTvType.Movie.name),
            iconUrl = null,
            apiVersion = 1,
            fileHash = null,
        ),
        compatibility = CloudStreamCompatibility(
            runtimeKind = CloudStreamRuntimeKind.PrecompiledCrossPlatformAdapter,
            platformSupport = CloudStreamPlatformSupport.AndroidAndIos,
            reason = "",
        ),
        installedVersion = 1,
        enabled = true,
        verified = true,
    )
}
