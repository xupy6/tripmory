package dev.tripmory.core.data.security

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import dev.tripmory.core.data.settings.SecretsDataStore
import javax.inject.Inject
import kotlinx.coroutines.flow.first

class DataStoreSecretStorage @Inject constructor(
    @SecretsDataStore private val dataStore: DataStore<Preferences>,
) : SecretStorage {
    override suspend fun read(storageKey: String): String? {
        val key = stringPreferencesKey(storageKey)
        return dataStore.data.first()[key]
    }

    override suspend fun write(storageKey: String, payload: String) {
        val key = stringPreferencesKey(storageKey)
        dataStore.edit { preferences -> preferences[key] = payload }
    }

    override suspend fun remove(storageKey: String) {
        val key = stringPreferencesKey(storageKey)
        dataStore.edit { preferences -> preferences.remove(key) }
    }
}
