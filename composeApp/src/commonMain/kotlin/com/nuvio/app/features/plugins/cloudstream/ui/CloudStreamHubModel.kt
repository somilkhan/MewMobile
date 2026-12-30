package com.nuvio.app.features.plugins.cloudstream.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.nuvio.app.features.cloudstream.CloudStreamPluginItem
import com.nuvio.app.features.cloudstream.CloudStreamRepository
import com.nuvio.app.features.cloudstream.CloudStreamUiState
import com.nuvio.app.features.home.HomeRepository
import com.nuvio.app.features.plugins.cloudstream.cloudStreamHubVisiblePlugins
import com.nuvio.app.features.plugins.cloudstream.CloudStreamHubSnapshot
import com.nuvio.app.features.plugins.cloudstream.buildCloudStreamHubSnapshot
import com.nuvio.app.features.plugins.cloudstream.cloudStreamPluginPresentation
import com.nuvio.app.features.settings.NuvioCloudStreamHomeMode
import com.nuvio.app.features.settings.NuvioEnhancedSettingsRepository
import com.nuvio.app.features.settings.ThemeSettingsRepository
import com.nuvio.app.features.streams.StreamSourcePreferencesRepository
import com.nuvio.app.features.streams.cloudStreamAddonId

/** Read model rendered by the hub composables; rebuilt when any input changes. */
@Immutable
internal class CloudStreamHubModel(
    val state: CloudStreamUiState,
    val copy: CloudStreamHubCopy,
    val snapshot: CloudStreamHubSnapshot,
    val pinnedSourceIds: Set<String>,
    val homeMode: NuvioCloudStreamHomeMode,
) {
    /** Label of the source driving Home ("All extensions" or the plugin name). */
    val activeHomeLabel: String
        get() = if (snapshot.homeSelection.checkedProviderId == null) copy.allExtensions else snapshot.homeSelection.label

    fun repositoryName(url: String): String =
        com.nuvio.app.features.home.cloudStreamPickerRepositoryDisplayName(url, snapshot.repositoryNames[url])

    fun presentation(plugin: CloudStreamPluginItem) =
        cloudStreamPluginPresentation(plugin, state.securityWarningAccepted)

    fun isPinned(plugin: CloudStreamPluginItem): Boolean =
        cloudStreamAddonId(plugin.metadata.id.value) in pinnedSourceIds

    /** [state] plugins minus those the NSFW filter hides. */
    val visiblePlugins: List<CloudStreamPluginItem> by lazy { cloudStreamHubVisiblePlugins(state) }

    fun plugin(id: String): CloudStreamPluginItem? = state.plugins.firstOrNull { it.metadata.id.value == id }
}

@Composable
internal fun rememberCloudStreamHubModel(controller: CloudStreamHubController): CloudStreamHubModel {
    val state by remember {
        CloudStreamRepository.initializeInBackground()
        CloudStreamRepository.uiState
    }.collectAsState()
    val language by remember {
        ThemeSettingsRepository.ensureLoaded()
        ThemeSettingsRepository.selectedAppLanguage
    }.collectAsState()
    val sourcePreferences by remember {
        StreamSourcePreferencesRepository.ensureLoaded()
        StreamSourcePreferencesRepository.uiState
    }.collectAsState()
    val enhancedSettings by remember {
        NuvioEnhancedSettingsRepository.ensureLoaded()
        NuvioEnhancedSettingsRepository.uiState
    }.collectAsState()
    val selectedHomeProviderId by HomeRepository.selectedCloudStreamProviderId.collectAsState()
    val copy = remember(language) { CloudStreamHubCopy.forLanguage(language) }
    SideEffect { controller.copy = copy }
    val filter = controller.filter
    val sort = controller.sort
    val homeCategory = controller.homeCategory
    val homeQuery = controller.homeQuery
    val snapshot = remember(state, filter, sort, homeCategory, homeQuery, selectedHomeProviderId) {
        buildCloudStreamHubSnapshot(
            state = state,
            filter = filter,
            sort = sort,
            homeCategory = homeCategory,
            homeQuery = homeQuery,
            selectedHomeProviderId = selectedHomeProviderId,
        )
    }
    val pinned = remember(sourcePreferences) { sourcePreferences.pinnedSources.map { it.id }.toSet() }
    return remember(state, copy, snapshot, pinned, enhancedSettings.cloudStreamOnHome) {
        CloudStreamHubModel(
            state = state,
            copy = copy,
            snapshot = snapshot,
            pinnedSourceIds = pinned,
            homeMode = enhancedSettings.cloudStreamOnHome,
        )
    }
}
