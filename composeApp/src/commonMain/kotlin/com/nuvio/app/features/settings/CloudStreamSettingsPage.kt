package com.nuvio.app.features.settings

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.MutableState
import com.nuvio.app.features.cloudstream.CloudStreamUiState
import com.nuvio.app.features.streams.StreamSourcePreferencesUiState

/**
 * Everything the CloudStream settings section needs, collected and held by
 * [ProvideMewSettingsHost] so the section can emit lazy items into the settings
 * LazyColumn instead of composing every repository/plugin card up front.
 * The MutableState holders carry the form/filter state (rememberSaveable-backed
 * in the provider, matching the section's previous behavior).
 */
internal class CloudStreamSettingsContentParams(
    val uiState: CloudStreamUiState,
    val selectedAppLanguage: AppLanguage,
    val sourcePreferences: StreamSourcePreferencesUiState,
    val repositoryUrl: MutableState<String>,
    val editingRepositoryUrl: MutableState<String?>,
    val isAddingRepository: MutableState<Boolean>,
    val query: MutableState<String>,
    val selectedLanguage: MutableState<String?>,
    val selectedType: MutableState<String?>,
    val message: MutableState<String?>,
    val bulkInstallMessage: MutableState<String?>,
    val isBulkInstalling: MutableState<Boolean>,
    val selectedRepositoryUrl: MutableState<String?>,
    val selectedPluginId: MutableState<String?>,
)

internal expect fun LazyListScope.cloudStreamSettingsContent(
    params: CloudStreamSettingsContentParams?,
    page: SettingsPage,
    onPageChange: (SettingsPage) -> Unit,
)
