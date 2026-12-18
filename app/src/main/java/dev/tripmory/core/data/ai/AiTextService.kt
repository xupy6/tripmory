package dev.tripmory.core.data.ai

/** Text generation boundary. Callers must only send data after explicit consent. */
fun interface AiTextService {
    suspend fun generate(prompt: String): String?
}

/**
 * Free, keyless text generation via Pollinations' anonymous tier. The same
 * network may receive only about one reply per 45 seconds, so failures are
 * normal; callers fall back to the offline copy in [dev.tripmory.core.domain.insights.TravelSummaryCopy].
 */
@javax.inject.Singleton
class PollinationsTextService @javax.inject.Inject constructor() : AiTextService {
    override suspend fun generate(prompt: String): String? = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        var connection: java.net.HttpURLConnection? = null
        try {
            val url = java.net.URL("https://text.pollinations.ai/openai")
            connection = (url.openConnection() as java.net.HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 35_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("User-Agent", "Tripmory/0.1 (+https://github.com/xupy6/tripmory)")
                setRequestProperty("Referer", "https://github.com/xupy6/tripmory")
            }
            val payload = org.json.JSONObject()
                .put("model", "openai")
                .put("messages", org.json.JSONArray()
                    .put(org.json.JSONObject().put("role", "system").put("content", "你是一个克制、温柔的旅行回忆文案助手。"))
                    .put(org.json.JSONObject().put("role", "user").put("content", prompt)))
                .put("referrer", "tripmory")
            connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            if (code != 200) return@withContext null
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val content = org.json.JSONObject(body)
                .optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content")
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?: return@withContext null
            content.replace(Regex("^[\\\"“”]+|[\\\"“”]+$"), "").take(MAX_CHARS)
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    private companion object {
        const val MAX_CHARS = 700
    }
}
