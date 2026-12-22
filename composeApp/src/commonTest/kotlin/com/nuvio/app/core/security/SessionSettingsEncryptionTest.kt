package com.nuvio.app.core.security

import com.russhwolf.settings.Settings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SessionSettingsEncryptionTest {
    /** Minimal in-memory [Settings] so the test runs on every target. */
    private class FakeSettings(
        private val values: MutableMap<String, Any> = mutableMapOf(),
    ) : Settings {
        constructor(vararg entries: Pair<String, String>) : this(
            mutableMapOf<String, Any>().apply {
                entries.forEach { (key, value) -> put(key, value) }
            },
        )

        override val keys: Set<String> get() = values.keys
        override val size: Int get() = values.size

        override fun clear() = values.clear()
        override fun remove(key: String) { values.remove(key) }
        override fun hasKey(key: String): Boolean = values.containsKey(key)

        override fun putInt(key: String, value: Int) { values[key] = value }
        override fun getInt(key: String, defaultValue: Int): Int = values[key] as? Int ?: defaultValue
        override fun getIntOrNull(key: String): Int? = values[key] as? Int

        override fun putLong(key: String, value: Long) { values[key] = value }
        override fun getLong(key: String, defaultValue: Long): Long = values[key] as? Long ?: defaultValue
        override fun getLongOrNull(key: String): Long? = values[key] as? Long

        override fun putString(key: String, value: String) { values[key] = value }
        override fun getString(key: String, defaultValue: String): String =
            values[key] as? String ?: defaultValue
        override fun getStringOrNull(key: String): String? = values[key] as? String

        override fun putFloat(key: String, value: Float) { values[key] = value }
        override fun getFloat(key: String, defaultValue: Float): Float = values[key] as? Float ?: defaultValue
        override fun getFloatOrNull(key: String): Float? = values[key] as? Float

        override fun putDouble(key: String, value: Double) { values[key] = value }
        override fun getDouble(key: String, defaultValue: Double): Double =
            values[key] as? Double ?: defaultValue
        override fun getDoubleOrNull(key: String): Double? = values[key] as? Double

        override fun putBoolean(key: String, value: Boolean) { values[key] = value }
        override fun getBoolean(key: String, defaultValue: Boolean): Boolean =
            values[key] as? Boolean ?: defaultValue
        override fun getBooleanOrNull(key: String): Boolean? = values[key] as? Boolean
    }

    private class FakeCipher : SessionCipher {
        var failEncryption = false
        var failDecryption = false

        override fun encrypt(plaintext: String): String? =
            if (failEncryption) null else "enc:${plaintext.reversed()}"

        override fun decrypt(ciphertext: String): String? {
            if (failDecryption || !ciphertext.startsWith("enc:")) return null
            return ciphertext.removePrefix("enc:").reversed()
        }
    }

    private val sessionKey = "sb-https:--api-nuvio-tv-session"
    private val sessionJson = """{"access_token":"secret-token","refresh_token":"secret-refresh"}"""

    @Test
    fun `string values are stored encrypted and read back`() {
        val store = FakeSettings()
        val settings = EncryptedSettings(store, FakeCipher())

        settings.putString(sessionKey, sessionJson)

        val stored = store.getStringOrNull(sessionKey)!!
        assertTrue(stored.startsWith(EncryptedSettings.ENCRYPTED_PREFIX))
        assertFalse(stored.contains("secret-token"))
        assertEquals(sessionJson, settings.getString(sessionKey, ""))
        assertEquals(sessionJson, settings.getStringOrNull(sessionKey))
    }

    @Test
    fun `legacy plaintext value is re-encrypted in place`() {
        val store = FakeSettings(sessionKey to sessionJson)
        val settings = EncryptedSettings(store, FakeCipher())

        assertEquals(sessionJson, settings.getStringOrNull(sessionKey))

        val stored = store.getStringOrNull(sessionKey)!!
        assertTrue(stored.startsWith(EncryptedSettings.ENCRYPTED_PREFIX))
        assertEquals(sessionJson, settings.getStringOrNull(sessionKey))
    }

    @Test
    fun `legacy value is kept when re-encryption fails`() {
        val cipher = FakeCipher().apply { failEncryption = true }
        val store = FakeSettings(sessionKey to sessionJson)
        val settings = EncryptedSettings(store, cipher)

        assertEquals(sessionJson, settings.getStringOrNull(sessionKey))

        assertEquals(sessionJson, store.getStringOrNull(sessionKey))
    }

    @Test
    fun `legacy plaintext session is migrated and removed from the old store`() {
        val secure = FakeSettings()
        val legacy = FakeSettings(sessionKey to sessionJson)
        val settings = MigratingSettings(EncryptedSettings(secure, FakeCipher()), legacy)

        assertEquals(sessionJson, settings.getStringOrNull(sessionKey))

        assertFalse(legacy.hasKey(sessionKey))
        assertTrue(secure.getStringOrNull(sessionKey)?.startsWith(EncryptedSettings.ENCRYPTED_PREFIX) == true)
        assertEquals(sessionJson, settings.getStringOrNull(sessionKey))
    }

    @Test
    fun `legacy value survives when secure write fails`() {
        val cipher = FakeCipher().apply { failEncryption = true }
        val secure = FakeSettings()
        val legacy = FakeSettings(sessionKey to sessionJson)
        val settings = MigratingSettings(EncryptedSettings(secure, cipher), legacy)

        assertEquals(sessionJson, settings.getStringOrNull(sessionKey))

        assertEquals(sessionJson, legacy.getStringOrNull(sessionKey))
        assertFalse(secure.hasKey(sessionKey))
    }

    @Test
    fun `unreadable ciphertext falls back to the legacy value`() {
        val secure = FakeSettings(sessionKey to "${EncryptedSettings.ENCRYPTED_PREFIX}not-a-valid-envelope")
        val legacy = FakeSettings(sessionKey to sessionJson)
        val settings = MigratingSettings(EncryptedSettings(secure, FakeCipher()), legacy)

        assertEquals(sessionJson, settings.getStringOrNull(sessionKey))
    }

    @Test
    fun `failed encryption removes a previously stored value`() {
        val cipher = FakeCipher()
        val store = FakeSettings()
        val settings = EncryptedSettings(store, cipher)
        settings.putString(sessionKey, sessionJson)

        cipher.failEncryption = true
        settings.putString(sessionKey, sessionJson)

        assertFalse(store.hasKey(sessionKey))
        assertNull(settings.getStringOrNull(sessionKey))
    }

    @Test
    fun `remove clears the encrypted and legacy stores`() {
        val secure = FakeSettings()
        val legacy = FakeSettings(sessionKey to sessionJson)
        val settings = MigratingSettings(EncryptedSettings(secure, FakeCipher()), legacy)

        settings.remove(sessionKey)

        assertFalse(secure.hasKey(sessionKey))
        assertFalse(legacy.hasKey(sessionKey))
    }

    @Test
    fun `hasKey sees a legacy-only value`() {
        val legacy = FakeSettings(sessionKey to sessionJson)
        val settings = MigratingSettings(EncryptedSettings(FakeSettings(), FakeCipher()), legacy)

        assertTrue(settings.hasKey(sessionKey))
    }
}
