package com.nuvio.app.features.details

// Mew: persisted "Use add-on metadata for CloudStream titles" toggle. One global
// boolean (not profile-scoped); null means never set, which reads as OFF.
// See MEW_INTEGRATION.md.

internal expect object MewCloudStreamAddonMetadataStorage {
    fun loadEnabled(): Boolean?
    fun saveEnabled(enabled: Boolean)
}

internal object MewCloudStreamAddonMetadataStorageFormat {
    const val PREFERENCES_NAME = "mew_cloudstream_addon_metadata"
    const val ENABLED_KEY = "mew_cs_addon_metadata_enabled"
}
