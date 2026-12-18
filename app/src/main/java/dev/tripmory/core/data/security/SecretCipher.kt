package dev.tripmory.core.data.security

import javax.crypto.SecretKey

interface SecretCipher {
    /**
     * Returns an opaque encoded envelope. Implementations use a random nonce
     * per call so the same plaintext produces different ciphertext.
     */
    fun encrypt(plaintext: String): String

    /**
     * Returns null for a malformed, tampered, or undecryptable envelope.
     */
    fun decrypt(payload: String): String?
}

fun interface SecretKeyProvider {
    fun getOrCreateKey(): SecretKey
}
