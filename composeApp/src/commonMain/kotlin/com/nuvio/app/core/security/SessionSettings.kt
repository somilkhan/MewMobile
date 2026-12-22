package com.nuvio.app.core.security

import com.russhwolf.settings.Settings

/**
 * Encrypts and decrypts individual session values. Implementations must never
 * return the plaintext of a value they did not encrypt themselves.
 */
internal interface SessionCipher {
    /** Returns null when encryption is unavailable; callers must fail closed. */
    fun encrypt(plaintext: String): String?
    fun decrypt(ciphertext: String): String?
}

/**
 * Stores every string value encrypted while delegating the remaining types to
 * the platform store. Values written by Supabase's default plaintext session
 * manager have no [ENCRYPTED_PREFIX]; they are read once and re-encrypted in
 * place, which keeps existing users signed in for one release.
 */
internal class EncryptedSettings(
    private val store: Settings,
    private val cipher: SessionCipher,
) : Settings by store {
    override fun putString(key: String, value: String) {
        val encrypted = cipher.encrypt(value)
        if (encrypted == null) {
            // Never keep a stale or plaintext credential when encryption fails.
            store.remove(key)
        } else {
            store.putString(key, ENCRYPTED_PREFIX + encrypted)
        }
    }

    override fun getString(key: String, defaultValue: String): String =
        getStringOrNull(key) ?: defaultValue

    override fun getStringOrNull(key: String): String? {
        val stored = store.getStringOrNull(key) ?: return null
        if (stored.startsWith(ENCRYPTED_PREFIX)) {
            return cipher.decrypt(stored.removePrefix(ENCRYPTED_PREFIX))
        }

        // Legacy plaintext value: migrate it in place and still return it.
        val encrypted = cipher.encrypt(stored)
        if (encrypted != null) {
            store.putString(key, ENCRYPTED_PREFIX + encrypted)
        }
        return stored
    }

    internal companion object {
        const val ENCRYPTED_PREFIX = "enc1:"
    }
}

/**
 * Reads a value from the secure store; if it is absent (first run after the
 * upgrade) the legacy plaintext value is copied over and removed.
 */
internal class MigratingSettings(
    private val secure: Settings,
    private val legacy: Settings?,
) : Settings by secure {
    override fun putString(key: String, value: String) {
        secure.putString(key, value)
        // Drop the plaintext copy only once the secure store really holds it.
        if (secure.getStringOrNull(key) == value) {
            legacy?.remove(key)
        }
    }

    override fun getString(key: String, defaultValue: String): String =
        getStringOrNull(key) ?: defaultValue

    override fun getStringOrNull(key: String): String? {
        secure.getStringOrNull(key)?.let { return it }

        val legacyValue = legacy?.getStringOrNull(key) ?: return null
        secure.putString(key, legacyValue)
        // Only drop the plaintext after the secure copy is readable.
        if (secure.getStringOrNull(key) == legacyValue) {
            legacy.remove(key)
        }
        return legacyValue
    }

    override fun hasKey(key: String): Boolean =
        secure.hasKey(key) || legacy?.hasKey(key) == true

    override fun remove(key: String) {
        secure.remove(key)
        legacy?.remove(key)
    }
}
