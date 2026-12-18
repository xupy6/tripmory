package dev.tripmory.core.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * Non-sensitive user settings. API keys are never stored here; see SecretStore.
 */
@Singleton
class UserSettingsRepository @Inject constructor(
    @SettingsDataStore private val dataStore: DataStore<Preferences>,
) {
    val amapConsent: Flow<Boolean> = dataStore.data
        .map { preferences -> preferences[AMAP_CONSENT] ?: false }
        .distinctUntilChanged()

    val aiConsent: Flow<Boolean> = dataStore.data
        .map { preferences -> preferences[AI_CONSENT] ?: false }
        .distinctUntilChanged()

    val amapLastEnrichmentError: Flow<String?> = dataStore.data
        .map { preferences -> preferences[AMAP_LAST_ENRICHMENT_ERROR] }
        .distinctUntilChanged()

    suspend fun isAmapConsentGranted(): Boolean = amapConsent.first()

    suspend fun isAiConsentGranted(): Boolean = aiConsent.first()

    suspend fun setAiConsent(agreed: Boolean) {
        dataStore.edit { preferences -> preferences[AI_CONSENT] = agreed }
    }

    suspend fun setAmapConsent(agreed: Boolean) {
        dataStore.edit { preferences -> preferences[AMAP_CONSENT] = agreed }
    }

    suspend fun setAmapLastEnrichmentError(kind: String?) {
        dataStore.edit { preferences ->
            if (kind == null) {
                preferences.remove(AMAP_LAST_ENRICHMENT_ERROR)
            } else {
                preferences[AMAP_LAST_ENRICHMENT_ERROR] = kind
            }
        }
    }

    private companion object {
        val AMAP_CONSENT = booleanPreferencesKey("amap_consent")
        val AI_CONSENT = booleanPreferencesKey("ai_consent")
        val AMAP_LAST_ENRICHMENT_ERROR =
            stringPreferencesKey("amap_last_enrichment_error")
    }
}
