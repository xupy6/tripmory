package dev.tripmory.core.data.ai

import dev.tripmory.core.data.settings.AiSettingsRepository
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** Text generation boundary. Implementing services may only send data when a key is configured. */
fun interface AiTextService {
    suspend fun generate(prompt: String): String?
}

/**
 * DeepSeek chat completions (OpenAI-compatible). A user-provided DeepSeek API
 * key is stored encrypted via [AiSettingsRepository]; without it the app keeps
 * using the built-in offline copy and never sends trip data.
 */
@Singleton
class DeepSeekTextService @Inject constructor(
    private val aiSettingsRepository: AiSettingsRepository,
) : AiTextService {
    override suspend fun generate(prompt: String): String? = withContext(Dispatchers.IO) {
        val key = aiSettingsRepository.apiKey() ?: return@withContext null
        var connection: HttpURLConnection? = null
        try {
            val url = URL(ENDPOINT)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 60_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Authorization", "Bearer $key")
                setRequestProperty("Accept", "application/json")
            }
            val payload = JSONObject()
                .put("model", MODEL)
                .put("temperature", 0.8)
                .put("max_tokens", 512)
                .put(
                    "messages",
                    JSONArray()
                        .put(JSONObject().put("role", "system").put("content", "你是一个克制、温柔的旅行回忆文案助手。"))
                        .put(JSONObject().put("role", "user").put("content", prompt)),
                )
            connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            if (connection.responseCode != 200) return@withContext null
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val content = JSONObject(body)
                .optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content")
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?: return@withContext null
            content.replace(Regex("^[\\\"“”]+|[\\\"“”]+$"), "").take(MAX_CHARS)
        } catch (e: CancellationException) {
            throw e
        } catch (_: IOException) {
            null
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    private companion object {
        const val ENDPOINT = "https://api.deepseek.com/chat/completions"
        const val MODEL = "deepseek-chat"
        const val MAX_CHARS = 700
    }
}
