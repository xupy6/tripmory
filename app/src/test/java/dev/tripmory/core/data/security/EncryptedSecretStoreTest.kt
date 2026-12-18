package dev.tripmory.core.data.security

import javax.crypto.KeyGenerator
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EncryptedSecretStoreTest {
    private val storage = FakeSecretStorage()
    private val key = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
    private val store = EncryptedSecretStore(
        storage = storage,
        cipher = AesGcmSecretCipher(SecretKeyProvider { key }),
    )

    @Test
    fun storesOnlyCiphertextAndRoundTrips() = runBlocking {
        store.put(SecretId.AMAP_API_KEY, "  amap-secret  ")

        val stored = storage.values[SecretId.AMAP_API_KEY.storageKey]
        assertTrue(stored != null)
        assertFalse(stored!!.contains("amap-secret"))
        assertEquals("amap-secret", store.get(SecretId.AMAP_API_KEY))
    }

    @Test
    fun clearsUnreadableCiphertextInsteadOfFailing() = runBlocking {
        storage.write(SecretId.AMAP_API_KEY.storageKey, "corrupted")

        assertNull(store.get(SecretId.AMAP_API_KEY))
        assertFalse(SecretId.AMAP_API_KEY.storageKey in storage.values)
    }

    @Test
    fun clearRemovesTheStoredSecret() = runBlocking {
        store.put(SecretId.AMAP_API_KEY, "amap-secret")
        store.clear(SecretId.AMAP_API_KEY)

        assertNull(store.get(SecretId.AMAP_API_KEY))
        assertTrue(storage.values.isEmpty())
    }

    private class FakeSecretStorage : SecretStorage {
        val values = mutableMapOf<String, String>()

        override suspend fun read(storageKey: String): String? = values[storageKey]

        override suspend fun write(storageKey: String, payload: String) {
            values[storageKey] = payload
        }

        override suspend fun remove(storageKey: String) {
            values.remove(storageKey)
        }
    }
}
