package dev.tripmory.core.data.security

import java.security.GeneralSecurityException
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject

/**
 * AES-256-GCM envelope shared by the Android Keystore key and JVM tests.
 * Envelope layout: version(1) | ivLength(1) | iv | ciphertext.
 */
class AesGcmSecretCipher @Inject constructor(
    private val keyProvider: SecretKeyProvider,
) : SecretCipher {
    override fun encrypt(plaintext: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, keyProvider.getOrCreateKey())
        val iv = cipher.iv
        require(iv.size in 1..MAX_IV_LENGTH) { "unexpected IV length" }

        val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        val envelope = ByteArray(HEADER_SIZE + iv.size + ciphertext.size)
        envelope[0] = VERSION
        envelope[1] = iv.size.toByte()
        System.arraycopy(iv, 0, envelope, HEADER_SIZE, iv.size)
        System.arraycopy(ciphertext, 0, envelope, HEADER_SIZE + iv.size, ciphertext.size)
        return Base64.getEncoder().encodeToString(envelope)
    }

    override fun decrypt(payload: String): String? {
        return try {
            val envelope = Base64.getDecoder().decode(payload)
            if (envelope.size <= HEADER_SIZE || envelope[0] != VERSION) return null

            val ivLength = envelope[1].toInt() and 0xff
            if (ivLength !in 1..MAX_IV_LENGTH) return null
            if (envelope.size <= HEADER_SIZE + ivLength) return null

            val iv = envelope.copyOfRange(HEADER_SIZE, HEADER_SIZE + ivLength)
            val ciphertext = envelope.copyOfRange(HEADER_SIZE + ivLength, envelope.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(
                Cipher.DECRYPT_MODE,
                keyProvider.getOrCreateKey(),
                GCMParameterSpec(TAG_LENGTH_BITS, iv),
            )
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        } catch (_: GeneralSecurityException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    private companion object {
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val TAG_LENGTH_BITS = 128
        const val HEADER_SIZE = 2
        const val MAX_IV_LENGTH = 255
        val VERSION: Byte = 1
    }
}
