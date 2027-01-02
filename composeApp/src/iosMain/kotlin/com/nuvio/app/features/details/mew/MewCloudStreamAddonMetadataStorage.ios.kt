package com.nuvio.app.features.details

import platform.Foundation.NSUserDefaults

internal actual object MewCloudStreamAddonMetadataStorage {
    actual fun loadEnabled(): Boolean? {
        val defaults = NSUserDefaults.standardUserDefaults
        val key = MewCloudStreamAddonMetadataStorageFormat.ENABLED_KEY
        return if (defaults.objectForKey(key) != null) defaults.boolForKey(key) else null
    }

    actual fun saveEnabled(enabled: Boolean) {
        NSUserDefaults.standardUserDefaults.setBool(
            enabled,
            forKey = MewCloudStreamAddonMetadataStorageFormat.ENABLED_KEY,
        )
    }
}
