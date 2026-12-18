package dev.tripmory.core.data.security

/**
 * Persistence for opaque encrypted envelopes. Kept separate from the cipher so
 * tests can exercise encryption and failure behavior without Android Keystore.
 */
interface SecretStorage {
    suspend fun read(storageKey: String): String?

    suspend fun write(storageKey: String, payload: String)

    suspend fun remove(storageKey: String)
}
