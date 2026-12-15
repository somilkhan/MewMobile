package com.nuvio.app.features.tutorial

import platform.Foundation.NSUserDefaults

internal actual object MewTutorialPreferencesStorage {
    actual fun load(profileId: Int): String? =
        NSUserDefaults.standardUserDefaults.stringForKey(MewTutorialStorageFormat.seenToursKey(profileId))

    actual fun save(profileId: Int, payload: String) {
        NSUserDefaults.standardUserDefaults.setObject(
            payload,
            forKey = MewTutorialStorageFormat.seenToursKey(profileId),
        )
    }
}
