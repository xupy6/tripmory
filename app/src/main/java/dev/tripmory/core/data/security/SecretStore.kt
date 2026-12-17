package dev.tripmory.core.data.security

enum class SecretId(val storageKey: String) {
    AMAP_API_KEY("amap_api_key"),
    LLM_API_KEY("llm_api_key"),
}

/**
 * Small encrypted secret boundary. Implementations must never log values.
 */
interface SecretStore {
    suspend fun get(secretId: SecretId): String?

    suspend fun put(secretId: SecretId, value: String)

    suspend fun clear(secretId: SecretId)
}
