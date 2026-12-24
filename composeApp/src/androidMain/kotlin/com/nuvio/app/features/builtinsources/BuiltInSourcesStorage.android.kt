package com.nuvio.app.features.builtinsources

import android.content.Context
import android.content.SharedPreferences
import com.nuvio.app.core.storage.ProfileScopedKey

internal actual object BuiltInSourcesStorage {
    private const val PREFERENCES_NAME = "mew_built_in_sources"
    private const val PAYLOAD_KEY = "preferences"

    private var preferences: SharedPreferences? = null

    fun initialize(context: Context) {
        preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
    }

    actual fun load(): String? = preferences?.getString(ProfileScopedKey.of(PAYLOAD_KEY), null)

    actual fun save(payload: String) {
        preferences?.edit()?.putString(ProfileScopedKey.of(PAYLOAD_KEY), payload)?.apply()
    }
}
