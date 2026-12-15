package com.nuvio.app.features.tutorial

import android.content.Context
import android.content.SharedPreferences

internal actual object MewTutorialPreferencesStorage {
    private var preferences: SharedPreferences? = null

    fun initialize(context: Context) {
        preferences = context.getSharedPreferences(
            MewTutorialStorageFormat.PREFERENCES_NAME,
            Context.MODE_PRIVATE,
        )
    }

    actual fun load(profileId: Int): String? =
        preferences?.getString(MewTutorialStorageFormat.seenToursKey(profileId), null)

    actual fun save(profileId: Int, payload: String) {
        preferences
            ?.edit()
            ?.putString(MewTutorialStorageFormat.seenToursKey(profileId), payload)
            ?.apply()
    }
}
