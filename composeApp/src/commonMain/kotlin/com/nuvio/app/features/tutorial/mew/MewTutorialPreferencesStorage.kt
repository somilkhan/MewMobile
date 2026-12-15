package com.nuvio.app.features.tutorial

// Mew: platform preferences behind MewTutorialStorage. The payload format and the
// profile-scoped key live in MewTutorialStorageFormat, so each platform only reads and
// writes one string per profile.

internal expect object MewTutorialPreferencesStorage {
    fun load(profileId: Int): String?
    fun save(profileId: Int, payload: String)
}

/** [MewTutorialStorage] over the platform preferences, used by [MewTutorials]. */
internal object MewTutorialPlatformStorage : MewTutorialStorage {
    override fun load(profileId: Int): String? = MewTutorialPreferencesStorage.load(profileId)

    override fun save(profileId: Int, payload: String) = MewTutorialPreferencesStorage.save(profileId, payload)
}
