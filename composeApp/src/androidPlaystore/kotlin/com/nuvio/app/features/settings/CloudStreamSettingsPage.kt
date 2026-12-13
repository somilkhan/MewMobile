package com.nuvio.app.features.settings

import androidx.compose.foundation.lazy.LazyListScope

internal actual fun LazyListScope.cloudStreamSettingsContent(
    params: CloudStreamSettingsContentParams?,
    onPageChange: (SettingsPage) -> Unit,
) = Unit
