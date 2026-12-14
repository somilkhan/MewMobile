package com.nuvio.app.features.home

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

class HomeCloudStreamProviderSelectionTest {
    @Test
    fun keepsSelectedProviderWhenCloudStreamIsTheOnlyDiscoverySource() {
        assertEquals(
            "provider-a",
            effectiveHomeCloudStreamProviderId(
                selectedProviderId = "provider-a",
                hasAddonCatalogs = false,
            ),
        )
    }

    @Test
    fun hidesCloudStreamHomeCatalogsWhenAddonCatalogsAreAvailable() {
        assertEquals(
            false,
            shouldShowCloudStreamHomeCatalogs(hasAddonCatalogs = true, tmdbEnabled = true),
        )
    }

    @Test
    fun showsCloudStreamHomeCatalogsAsFallbackWhenNoAddonCatalogsAreEnabled() {
        assertEquals(
            true,
            shouldShowCloudStreamHomeCatalogs(hasAddonCatalogs = false, tmdbEnabled = true),
        )
        assertEquals(
            false,
            shouldShowCloudStreamHomeCatalogs(hasAddonCatalogs = false, tmdbEnabled = false),
        )
    }

    @Test
    fun leavesAllProvidersSelectedWhenNoProviderWasChosen() {
        assertEquals(
            null,
            effectiveHomeCloudStreamProviderId(
                selectedProviderId = null,
                hasAddonCatalogs = false,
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
            ),
        )
        assertEquals(
            listOf(alpha),
            selectHomeCloudStreamPlugins(
                plugins = providers,
                hasAddonCatalogs = false,
                selectedProviderId = alpha.metadata.id.value,
            ),
        )
        assertEquals(
            emptyList(),
            selectHomeCloudStreamPlugins(
                plugins = emptyList(),
                hasAddonCatalogs = false,
                selectedProviderId = "https://example.com/repo.json#Removed",
            ),
        )
        assertEquals(
            emptyList(),
            selectHomeCloudStreamPlugins(
                plugins = providers,
                hasAddonCatalogs = true,
                selectedProviderId = alpha.metadata.id.value,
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
        val noSelection = buildCloudStreamPickerMenuProviders(
            runnableProviders = listOf(alpha, beta),
            query = "",
            selectedProviderId = null,
        )
        val betaSelected = buildCloudStreamPickerMenuProviders(
            runnableProviders = listOf(alpha, beta),
            query = "",
            selectedProviderId = beta.metadata.id.value,
        )

        assertEquals(0, cloudStreamPickerSelectedRowIndex(noSelection))
        assertEquals(2, cloudStreamPickerSelectedRowIndex(betaSelected))
        // Stale selection is not in the filtered list: fall back to the top row.
        assertEquals(
            0,
            cloudStreamPickerSelectedRowIndex(
                buildCloudStreamPickerMenuProviders(
                    runnableProviders = listOf(alpha),
                    query = "",
                    selectedProviderId = "https://example.com/repo.json#Gone",
                ),
            ),
        )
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
                hasActiveAddons = false,
                runnableProviderCount = 1,
                discoveryAllowed = true,
            ),
        )
        // Discovery off: the picker would be a dead control, so it is hidden.
        assertFalse(
            shouldShowCloudStreamHomeProviderPicker(
                hasActiveAddons = false,
                runnableProviderCount = 1,
                discoveryAllowed = false,
            ),
        )
        assertFalse(
            shouldShowCloudStreamHomeProviderPicker(
                hasActiveAddons = true,
                runnableProviderCount = 1,
                discoveryAllowed = true,
            ),
        )
        assertFalse(
            shouldShowCloudStreamHomeProviderPicker(
                hasActiveAddons = false,
                runnableProviderCount = 0,
                discoveryAllowed = true,
            ),
        )
    }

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
