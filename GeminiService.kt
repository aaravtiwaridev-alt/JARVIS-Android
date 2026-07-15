package com.example.data

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

/* Conversation turn shape used across the whole app (IntentAnalyzer,
   ConversationContextManager, etc). Kept provider-agnostic; each backend
   below converts it into its own wire format at call time. */
@JsonClass(generateAdapter = true)
data class GeminiPart(
    @Json(name = "text") val text: String
)

@JsonClass(generateAdapter = true)
data class GeminiContent(
    @Json(name = "parts") val parts: List<GeminiPart>,
    @Json(name = "role") val role: String? = null
)

/* -------------------------------------------------------------------
   MULTI-PROVIDER AI CONFIG
   User picks any of: Gemini, OpenAI, Claude (Anthropic), or a Custom
   OpenAI-compatible endpoint (OpenRouter, Groq, local Ollama/LM Studio).
   No provider is hardcoded — config is entered live in Settings and
   stored via JarvisPreferences (DataStore), not compiled in via
   BuildConfig like the old Gemini-only version.
------------------------------------------------------------------- */
data class AIProviderConfig(
    val provider: String = "gemini", // gemini | openai | claude | custom
    val apiKey: String = "",
    val model: String = "",
    val baseUrl: String = ""
)

data class ProviderMeta(val label: String, val defaultModel: String, val defaultBaseUrl: String)

object ProviderDefaults {
    val map = linkedMapOf(
        "gemini" to ProviderMeta("Gemini", "gemini-2.0-flash", "https://generativelanguage.googleapis.com"),
        "openai" to ProviderMeta("OpenAI", "gpt-4o-mini", "https://api.openai.com"),
        "claude" to ProviderMeta("Claude (Anthropic)", "claude-3-5-haiku-latest", "https://api.anthropic.com"),
        "custom" to ProviderMeta("Custom (OpenAI-compatible)", "", "")
    )
}

/** Thrown internally to carry the HTTP status code out of a blocking OkHttp call. */
private class HttpStatusException(val code: Int, msg: String) : Exception(msg)

object AIProviderStatus {
    private val _status = MutableStateFlow("NOT CONFIGURED")
    val status: StateFlow<String> = _status.asStateFlow()

    @Volatile
    var currentConfig: AIProviderConfig = AIProviderConfig()
        private set

    fun updateConfig(config: AIProviderConfig) {
        currentConfig = config
        _status.value = if (isConfigured()) {
            if (_status.value == "NOT CONFIGURED") "CONNECTED" else _status.value
        } else "NOT CONFIGURED"
    }

    fun isConfigured(): Boolean {
        val cfg = currentConfig
        return if (cfg.provider == "custom") cfg.baseUrl.isNotBlank() else cfg.apiKey.isNotBlank()
    }

    fun markConnected() { _status.value = "CONNECTED" }
    fun markAuthError() { _status.value = "AUTHENTICATION ERROR" }
}

object MultiAIService {
    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()
    private val JSON = "application/json; charset=utf-8".toMediaType()

    suspend fun generateResponse(prompt: String, systemPrompt: String, history: List<GeminiContent>): String {
        if (!AIProviderStatus.isConfigured()) {
            return "Local Mode Active. Configure an AI provider & API key in Settings."
        }
        val cfg = AIProviderStatus.currentConfig
        return try {
            val result = withContext(Dispatchers.IO) {
                when (cfg.provider) {
                    "gemini" -> callGemini(cfg, prompt, systemPrompt, history)
                    "claude" -> callClaude(cfg, prompt, systemPrompt, history)
                    else -> callOpenAICompatible(cfg, prompt, systemPrompt, history)
                }
            }
            AIProviderStatus.markConnected()
            result
        } catch (e: HttpStatusException) {
            if (e.code == 401 || e.code == 403) {
                AIProviderStatus.markAuthError()
                "Error ${e.code}: Invalid API Key. Please update it in Settings."
            } else when (e.code) {
                400 -> "Error 400: Bad Request. Please check the prompt or request format."
                429 -> "Error 429: Rate limit exceeded. Please wait a moment before trying again."
                else -> "HTTP Error ${e.code}: ${e.message}"
            }
        } catch (e: IOException) {
            "Network error: Please check your internet connection and try again."
        } catch (e: Exception) {
            "Error communicating with the AI provider: ${e.localizedMessage}"
        }
    }

    private fun execute(request: Request): JSONObject {
        client.newCall(request).execute().use { resp ->
            val bodyStr = resp.body?.string() ?: "{}"
            if (!resp.isSuccessful) throw HttpStatusException(resp.code, resp.message)
            return JSONObject(bodyStr)
        }
    }

    private fun callGemini(cfg: AIProviderConfig, prompt: String, systemPrompt: String, history: List<GeminiContent>): String {
        val model = cfg.model.ifBlank { ProviderDefaults.map["gemini"]!!.defaultModel }
        val contents = JSONArray()
        history.forEach { h ->
            contents.put(JSONObject().apply {
                put("role", h.role ?: "user")
                put("parts", JSONArray().put(JSONObject().put("text", h.parts.firstOrNull()?.text ?: "")))
            })
        }
        contents.put(JSONObject().apply {
            put("role", "user")
            put("parts", JSONArray().put(JSONObject().put("text", prompt)))
        })
        val body = JSONObject().apply {
            put("contents", contents)
            put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt))))
            put("generationConfig", JSONObject().put("temperature", 0.7))
        }
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=${cfg.apiKey}"
        val req = Request.Builder().url(url).post(body.toString().toRequestBody(JSON)).build()
        val json = execute(req)
        return json.optJSONArray("candidates")?.optJSONObject(0)
            ?.optJSONObject("content")?.optJSONArray("parts")?.optJSONObject(0)
            ?.optString("text")?.takeIf { it.isNotBlank() }
            ?: "I apologize, but I could not formulate a response."
    }

    private fun callOpenAICompatible(cfg: AIProviderConfig, prompt: String, systemPrompt: String, history: List<GeminiContent>): String {
        val meta = ProviderDefaults.map[cfg.provider] ?: ProviderDefaults.map["custom"]!!
        val baseUrl = (if (cfg.provider == "custom") cfg.baseUrl else meta.defaultBaseUrl).trimEnd('/')
        val model = cfg.model.ifBlank { meta.defaultModel }
        if (baseUrl.isBlank()) return "Custom provider needs a Base URL — set it in Settings."

        val messages = JSONArray()
        messages.put(JSONObject().put("role", "system").put("content", systemPrompt))
        history.forEach { h ->
            messages.put(
                JSONObject()
                    .put("role", if (h.role == "model") "assistant" else "user")
                    .put("content", h.parts.firstOrNull()?.text ?: "")
            )
        }
        messages.put(JSONObject().put("role", "user").put("content", prompt))

        val body = JSONObject().apply {
            put("model", model)
            put("messages", messages)
            put("temperature", 0.7)
        }
        val reqBuilder = Request.Builder()
            .url("$baseUrl/v1/chat/completions")
            .post(body.toString().toRequestBody(JSON))
        if (cfg.apiKey.isNotBlank()) reqBuilder.addHeader("Authorization", "Bearer ${cfg.apiKey}")
        val json = execute(reqBuilder.build())
        return json.optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("message")?.optString("content")
            ?.takeIf { it.isNotBlank() }
            ?: "I apologize, but I could not formulate a response."
    }

    private fun callClaude(cfg: AIProviderConfig, prompt: String, systemPrompt: String, history: List<GeminiContent>): String {
        val model = cfg.model.ifBlank { ProviderDefaults.map["claude"]!!.defaultModel }
        val messages = JSONArray()
        history.forEach { h ->
            messages.put(
                JSONObject()
                    .put("role", if (h.role == "model") "assistant" else "user")
                    .put("content", h.parts.firstOrNull()?.text ?: "")
            )
        }
        messages.put(JSONObject().put("role", "user").put("content", prompt))

        val body = JSONObject().apply {
            put("model", model)
            put("max_tokens", 1024)
            put("system", systemPrompt)
            put("messages", messages)
        }
        val req = Request.Builder()
            .url("https://api.anthropic.com/v1/messages")
            .addHeader("x-api-key", cfg.apiKey)
            .addHeader("anthropic-version", "2023-06-01")
            .post(body.toString().toRequestBody(JSON))
            .build()
        val json = execute(req)
        return json.optJSONArray("content")?.optJSONObject(0)?.optString("text")?.takeIf { it.isNotBlank() }
            ?: "I apologize, but I could not formulate a response."
    }
}

/* Thin compatibility wrapper: keeps the exact same public API
   (geminiStatus / isApiKeyConfigured / generateResponse) that the rest of
   the app (AIComponents.kt, JarvisViewModel.kt, JarvisApp.kt) already
   calls, so nothing downstream needs to change — it's just backed by the
   multi-provider engine above now instead of a single hardcoded Gemini key. */
object GeminiHelper {
    val geminiStatus: StateFlow<String> = AIProviderStatus.status

    fun isApiKeyConfigured(): Boolean = AIProviderStatus.isConfigured()

    suspend fun generateResponse(prompt: String, systemPrompt: String, history: List<GeminiContent>): String {
        return MultiAIService.generateResponse(prompt, systemPrompt, history)
    }
}
