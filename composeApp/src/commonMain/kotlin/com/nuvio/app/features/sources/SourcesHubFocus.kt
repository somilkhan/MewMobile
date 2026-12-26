package com.nuvio.app.features.sources

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class SourceEcosystemSection {
    RECOMMENDED,
    ADDONS,
    PLUGINS,
    CLOUDSTREAM,
}

/**
 * Process-local focus request for the Sources hub.
 * Set before navigating to SettingsPage.Sources so legacy routes/search
 * can land on the right section. Consumed by the screen after applying.
 */
object SourcesHubFocus {
    private val _requestedSection = MutableStateFlow<SourceEcosystemSection?>(null)
    val requestedSection: StateFlow<SourceEcosystemSection?> = _requestedSection.asStateFlow()

    fun request(section: SourceEcosystemSection?) {
        _requestedSection.value = section
    }

    fun clear() {
        _requestedSection.value = null
    }
}
