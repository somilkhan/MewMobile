package com.nuvio.app.features.details

import android.content.Context
import android.content.SharedPreferences

internal actual object MewCloudStreamAddonMetadataStorage {
    private var preferences: SharedPreferences? = null

    fun initialize(context: Context) {
        preferences = context.getSharedPreferences(
            MewCloudStreamAddonMetadataStorageFormat.PREFERENCES_NAME,
            Context.MODE_PRIVATE,
        )
    }

    actual fun loadEnabled(): Boolean? {
        val prefs = preferences ?: return null
        val key = MewCloudStreamAddonMetadataStorageFormat.ENABLED_KEY
        return if (prefs.contains(key)) prefs.getBoolean(key, false) else null
    }

    actual fun saveEnabled(enabled: Boolean) {
        preferences
            ?.edit()
            ?.putBoolean(MewCloudStreamAddonMetadataStorageFormat.ENABLED_KEY, enabled)
            ?.apply()
    }
}
