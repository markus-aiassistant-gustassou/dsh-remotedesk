package io.github.markusai.dshremotedesk.security

import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Cifra AES-GCM genérica com IV aleatório por operação.
 *
 * O resultado é IV seguido do texto cifrado com a etiqueta GCM. A classe não
 * sabe onde a chave mora. Quem chama decide a fonte da chave.
 */
class AesGcmCipher(
    private val keyProvider: () -> SecretKey,
) {
    fun encrypt(plaintext: ByteArray): ByteArray {
        // Sem IV do chamador: chaves da Keystore Android exigem IV aleatório
        // gerado pela própria operação de cifragem. IV diferente do que a
        // operacao usou corromperia o payload, entao a ausencia e erro.
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, keyProvider())
        val iv = requireNotNull(cipher.iv) { "A operacao de cifragem nao gerou IV" }
        return iv + cipher.doFinal(plaintext)
    }

    fun decrypt(payload: ByteArray): ByteArray {
        require(payload.size > IV_SIZE_BYTES + TAG_SIZE_BYTES) { "Payload too short" }
        val iv = payload.copyOfRange(0, IV_SIZE_BYTES)
        val ciphertext = payload.copyOfRange(IV_SIZE_BYTES, payload.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, keyProvider(), GCMParameterSpec(TAG_SIZE_BITS, iv))
        return cipher.doFinal(ciphertext)
    }

    private companion object {
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_SIZE_BYTES = 12
        const val TAG_SIZE_BITS = 128
        const val TAG_SIZE_BYTES = TAG_SIZE_BITS / 8
    }
}
