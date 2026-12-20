package io.github.markusai.dshremotedesk

import io.github.markusai.dshremotedesk.security.AesGcmCipher
import java.nio.charset.StandardCharsets
import javax.crypto.spec.SecretKeySpec
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test

class AesGcmCipherTest {
    private val key = SecretKeySpec(ByteArray(32) { it.toByte() }, "AES")
    private val cipher = AesGcmCipher { key }

    @Test
    fun encryptThenDecryptReturnsOriginal() {
        val plaintext = "segredo de teste".toByteArray(StandardCharsets.UTF_8)

        val payload = cipher.encrypt(plaintext)

        assertArrayEquals(plaintext, cipher.decrypt(payload))
        assertFalse(payload.contentEquals(plaintext))
    }

    @Test
    fun tamperedPayloadFailsDecryption() {
        val payload = cipher.encrypt("segredo".toByteArray(StandardCharsets.UTF_8))
        val tampered = payload.copyOf()
        tampered[tampered.lastIndex] = (tampered[tampered.lastIndex].toInt() xor 1).toByte()

        assertThrows(Exception::class.java) { cipher.decrypt(tampered) }
    }

    @Test
    fun shortPayloadIsRejected() {
        assertThrows(Exception::class.java) { cipher.decrypt(ByteArray(4)) }
    }
}
