package dev.tripmory.core.data.security

import java.util.Base64
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AesGcmSecretCipherTest {
    private val key: SecretKey = generateKey()
    private val cipher = AesGcmSecretCipher(SecretKeyProvider { key })

    @Test
    fun encryptsAndDecryptsWithRandomNonce() {
        val first = cipher.encrypt("amap-secret")
        val second = cipher.encrypt("amap-secret")

        assertNotEquals("amap-secret", first)
        assertNotEquals(first, second)
        assertEquals("amap-secret", cipher.decrypt(first))
        assertEquals("amap-secret", cipher.decrypt(second))
    }

    @Test
    fun decryptReturnsNullForWrongKey() {
        val payload = cipher.encrypt("amap-secret")
        val wrongKeyCipher = AesGcmSecretCipher(SecretKeyProvider { generateKey() })

        assertNull(wrongKeyCipher.decrypt(payload))
    }

    @Test
    fun decryptReturnsNullForTamperedOrMalformedPayload() {
        val payload = cipher.encrypt("amap-secret")
        val bytes = Base64.getDecoder().decode(payload)
        bytes[bytes.lastIndex] = (bytes[bytes.lastIndex].toInt() xor 0x01).toByte()
        val tampered = Base64.getEncoder().encodeToString(bytes)

        assertNull(cipher.decrypt(tampered))
        assertNull(cipher.decrypt("not-a-valid-envelope"))
        assertNull(cipher.decrypt(""))
    }

    private fun generateKey(): SecretKey =
        KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
}
