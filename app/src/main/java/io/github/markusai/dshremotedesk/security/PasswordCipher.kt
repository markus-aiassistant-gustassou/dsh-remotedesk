package io.github.markusai.dshremotedesk.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.nio.charset.StandardCharsets
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

interface PasswordCipher {
    fun encrypt(plaintext: String): String

    fun decrypt(stored: String): String?
}

class AesGcmPasswordCipher(
    private val cipher: AesGcmCipher,
) : PasswordCipher {
    override fun encrypt(plaintext: String): String {
        if (plaintext.isEmpty()) return ""
        val payload = cipher.encrypt(plaintext.toByteArray(StandardCharsets.UTF_8))
        return Base64.encodeToString(payload, Base64.NO_WRAP)
    }

    override fun decrypt(stored: String): String? {
        if (stored.isEmpty()) return ""
        return try {
            val payload = Base64.decode(stored, Base64.NO_WRAP)
            String(cipher.decrypt(payload), StandardCharsets.UTF_8)
        } catch (e: Exception) {
            null
        }
    }
}

object AndroidKeystorePasswordCipher {
    private const val KEY_ALIAS = "dsh_remotedesk_password_v1"

    @Volatile private var cachedKey: SecretKey? = null

    fun create(): PasswordCipher {
        val cipher = AesGcmCipher { getOrCreateKey() }
        return AesGcmPasswordCipher(cipher)
    }

    private fun getOrCreateKey(): SecretKey {
        cachedKey?.let { return it }
        return synchronized(this) {
            cachedKey?.let { return it }
            val key = loadOrCreateKey()
            cachedKey = key
            key
        }
    }

    private fun loadOrCreateKey(): SecretKey {
        val store = java.security.KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = store.getEntry(KEY_ALIAS, null) as? java.security.KeyStore.SecretKeyEntry
        existing?.let { return it.secretKey }

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }
}
