package dev.tripmory.core.data.settings

import dev.tripmory.core.data.security.SecretId
import dev.tripmory.core.data.security.SecretStore
import dev.tripmory.core.domain.amap.AmapKeyFormat
import dev.tripmory.core.domain.amap.GeocodeFailureKind
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * Coordinates the AMap key and privacy consent. A key is usable only when it
 * is stored and the user has agreed to the AMap network disclosure.
 */
@Singleton
class AmapSettingsRepository @Inject constructor(
    private val secretStore: SecretStore,
    private val userSettingsRepository: UserSettingsRepository,
) {
    private val _apiKeyConfigured = MutableStateFlow<Boolean?>(null)
    val apiKeyConfigured: StateFlow<Boolean?> = _apiKeyConfigured.asStateFlow()

    val amapConsent: Flow<Boolean> = userSettingsRepository.amapConsent

    val amapLastError: Flow<GeocodeFailureKind?> =
        userSettingsRepository.amapLastEnrichmentError
            .map { raw -> raw?.let { kind -> runCatching { GeocodeFailureKind.valueOf(kind) }.getOrNull() } }
            .distinctUntilChanged()

    suspend fun refreshApiKeyConfigured() {
        _apiKeyConfigured.value = !secretStore.get(SecretId.AMAP_API_KEY).isNullOrBlank()
    }

    suspend fun apiKey(): String? =
        secretStore.get(SecretId.AMAP_API_KEY)?.takeIf { it.isNotBlank() }

    suspend fun saveApiKey(raw: String) {
        val normalized = raw.trim()
        require(AmapKeyFormat.isValid(normalized)) { "invalid_amap_key_format" }
        secretStore.put(SecretId.AMAP_API_KEY, normalized)
        _apiKeyConfigured.value = true
        recordEnrichmentFailure(null)
    }

    suspend fun clearApiKey() {
        secretStore.clear(SecretId.AMAP_API_KEY)
        _apiKeyConfigured.value = false
        recordEnrichmentFailure(null)
    }

    suspend fun setAmapConsent(agreed: Boolean) {
        userSettingsRepository.setAmapConsent(agreed)
        recordEnrichmentFailure(null)
    }

    suspend fun recordEnrichmentFailure(kind: GeocodeFailureKind?) {
        userSettingsRepository.setAmapLastEnrichmentError(kind?.name)
    }

    /** True when the user allows networked place-name resolution and map tiles. */
    suspend fun isConsentGranted(): Boolean = userSettingsRepository.isAmapConsentGranted()

    /** True when an AMap key is stored and network consent is granted. */
    suspend fun isReady(): Boolean {
        if (!userSettingsRepository.isAmapConsentGranted()) return false
        return apiKey() != null
    }
}
