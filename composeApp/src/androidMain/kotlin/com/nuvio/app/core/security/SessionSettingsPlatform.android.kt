package com.nuvio.app.core.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.russhwolf.settings.Settings
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

actual object PlatformSessionSettings {
    /**
     * Backed by the same no-arg settings store the Supabase SDK used by
     * default, so the first read migrates the existing plaintext session.
     */
    actual fun settings(): Settings =
        EncryptedSettings(Settings(), KeystoreSessionCipher())
}

/**
 * AES-GCM with a non-exportable Android Keystore key, following the pattern
 * used for stored server credentials.
 */
internal class KeystoreSessionCipher : SessionCipher {
    override fun encrypt(plaintext: String): String? = runCatching {
        val cipher = Cipher.getInstance(CIPHER)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        cipher.updateAAD(KEY_ALIAS.encodeToByteArray())
        val ciphertext = cipher.doFinal(plaintext.encodeToByteArray())
        "${encode(cipher.iv)}.${encode(ciphertext)}"
    }.getOrNull()

    override fun decrypt(ciphertext: String): String? = runCatching {
        val parts = ciphertext.split('.', limit = 2)
        require(parts.size == 2)
        val cipher = Cipher.getInstance(CIPHER)
        cipher.init(
            Cipher.DECRYPT_MODE,
            secretKey(),
            GCMParameterSpec(GCM_TAG_BITS, decode(parts[0])),
        )
        cipher.updateAAD(KEY_ALIAS.encodeToByteArray())
        cipher.doFinal(decode(parts[1])).decodeToString()
    }.getOrNull()

    private fun secretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE).run {
            init(
                KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
                )
                    .setKeySize(256)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setRandomizedEncryptionRequired(true)
                    .build(),
            )
            generateKey()
        }
    }

    private fun encode(value: ByteArray): String = Base64.encodeToString(value, Base64.NO_WRAP)

    private fun decode(value: String): ByteArray = Base64.decode(value, Base64.NO_WRAP)

    private companion object {
        const val KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "com.mew.mobile.supabase.session.v1"
        const val CIPHER = "AES/GCM/NoPadding"
        const val GCM_TAG_BITS = 128
    }
}
