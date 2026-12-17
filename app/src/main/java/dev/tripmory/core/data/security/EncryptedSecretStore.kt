package dev.tripmory.core.data.security

import javax.inject.Inject

/**
 * Encrypts secrets before persistence and removes unreadable ciphertext (for
 * example after a Keystore key reset) instead of crashing the app.
 */
class EncryptedSecretStore @Inject constructor(
    private val storage: SecretStorage,
    private val cipher: SecretCipher,
) : SecretStore {
    override suspend fun get(secretId: SecretId): String? {
        val payload = storage.read(secretId.storageKey) ?: return null
        val plaintext = try {
            cipher.decrypt(payload)
        } catch (_: Exception) {
            null
        }
        if (plaintext == null) {
            storage.remove(secretId.storageKey)
            return null
        }
        return plaintext
    }

    override suspend fun put(secretId: SecretId, value: String) {
        val normalized = value.trim()
        if (normalized.isEmpty()) {
            storage.remove(secretId.storageKey)
            return
        }
        storage.write(secretId.storageKey, cipher.encrypt(normalized))
    }

    override suspend fun clear(secretId: SecretId) {
        storage.remove(secretId.storageKey)
    }
}
