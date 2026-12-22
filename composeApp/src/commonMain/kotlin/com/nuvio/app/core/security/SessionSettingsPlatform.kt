package com.nuvio.app.core.security

import com.russhwolf.settings.Settings

/**
 * Secure storage for the Supabase auth session. Android encrypts values with
 * an Android Keystore key; Apple platforms keep them in the Keychain.
 */
internal expect object PlatformSessionSettings {
    fun settings(): Settings
}
