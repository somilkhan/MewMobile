package com.nuvio.app.features.settings

import androidx.compose.foundation.lazy.LazyListScope
import com.nuvio.app.features.plugins.cloudstream.ui.CloudStreamHubController
import com.nuvio.app.features.plugins.cloudstream.ui.CloudStreamHubModel

/**
 * Everything the CloudStream settings pages need, collected by [ProvideMewSettingsHost]
 * so the section can emit lazy items into the settings LazyColumn. The same hub
 * model/controller types back the Home "Browse source" sheet.
 */
internal class CloudStreamSettingsContentParams(
    val model: CloudStreamHubModel,
    val controller: CloudStreamHubController,
    val selectedRepositoryUrl: String?,
    val selectedPluginId: String?,
)

internal expect fun LazyListScope.cloudStreamSettingsContent(
    params: CloudStreamSettingsContentParams?,
    page: SettingsPage,
    onPageChange: (SettingsPage) -> Unit,
)
