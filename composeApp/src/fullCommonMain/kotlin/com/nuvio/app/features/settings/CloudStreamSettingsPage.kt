package com.nuvio.app.features.settings

import androidx.compose.foundation.lazy.LazyListScope
import com.nuvio.app.features.plugins.cloudStreamSettingsItems

internal actual fun LazyListScope.cloudStreamSettingsContent(
    params: CloudStreamSettingsContentParams?,
    onPageChange: (SettingsPage) -> Unit,
) {
    val resolvedParams = params ?: return
    cloudStreamSettingsItems(resolvedParams, onPageChange)
}
