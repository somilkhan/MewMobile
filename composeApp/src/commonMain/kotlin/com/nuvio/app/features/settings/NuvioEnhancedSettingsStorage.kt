package com.nuvio.app.features.settings

internal expect object NuvioEnhancedSettingsStorage {
    fun loadPayload(): String?
    fun savePayload(payload: String)

    /** Mew Studio blob (`mew_studio_payload`), scoped to an explicit profile so debounced writes land correctly. */
    fun loadStudioPayload(profileId: Int): String?
    fun saveStudioPayload(profileId: Int, payload: String)
}
