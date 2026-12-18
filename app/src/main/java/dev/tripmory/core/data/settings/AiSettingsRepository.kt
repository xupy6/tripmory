package dev.tripmory.core.data.settings

import dev.tripmory.core.data.security.SecretId
import dev.tripmory.core.data.security.SecretStore
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Stores the optional DeepSeek API key; nothing is sent until a key exists. */
@Singleton
class AiSettingsRepository @Inject constructor(
    private val secretStore: SecretStore,
) {
    private val _apiKeyConfigured = MutableStateFlow<Boolean?>(null)
    val apiKeyConfigured: StateFlow<Boolean?> = _apiKeyConfigured.asStateFlow()

    suspend fun refreshApiKeyConfigured() {
        _apiKeyConfigured.value = !secretStore.get(SecretId.LLM_API_KEY).isNullOrBlank()
    }

    suspend fun apiKey(): String? =
        secretStore.get(SecretId.LLM_API_KEY)?.takeIf { it.isNotBlank() }

    suspend fun saveApiKey(raw: String) {
        val normalized = raw.trim()
        require(AiKeyFormat.isValid(normalized)) { "invalid_ai_key_format" }
        secretStore.put(SecretId.LLM_API_KEY, normalized)
        _apiKeyConfigured.value = true
    }

    suspend fun clearApiKey() {
        secretStore.clear(SecretId.LLM_API_KEY)
        _apiKeyConfigured.value = false
    }
}

object AiKeyFormat {
    fun isValid(raw: String): Boolean {
        val value = raw.trim()
        return value.length in 16..256 && value.none { it.isWhitespace() }
    }
}
