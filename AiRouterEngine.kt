package com.example.ai

import android.util.Base64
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
import java.util.concurrent.TimeUnit

class AiRouterEngine {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val _providerStatus = MutableStateFlow(
        mapOf(
            AiProvider.GEMINI to ProviderDotState.NO_KEY,
            AiProvider.GROQ to ProviderDotState.NO_KEY,
            AiProvider.OPENROUTER to ProviderDotState.NO_KEY,
            AiProvider.HUGGINGFACE to ProviderDotState.NO_KEY
        )
    )
    val providerStatus: StateFlow<Map<AiProvider, ProviderDotState>> = _providerStatus.asStateFlow()

    private val busyUntil = mutableMapOf<AiProvider, Long>()

    fun refreshKeyAvailability(keys: ApiKeysBundle) {
        val now = System.currentTimeMillis()
        fun statusFor(provider: AiProvider, key: String): ProviderDotState {
            if (key.isBlank()) return ProviderDotState.NO_KEY
            val busyExpiry = busyUntil[provider] ?: 0L
            return if (now < busyExpiry) ProviderDotState.BUSY else ProviderDotState.READY
        }
        _providerStatus.value = mapOf(
            AiProvider.GEMINI to statusFor(AiProvider.GEMINI, keys.effectiveGeminiKey()),
            AiProvider.GROQ to statusFor(AiProvider.GROQ, keys.effectiveGroqKey()),
            AiProvider.OPENROUTER to statusFor(AiProvider.OPENROUTER, keys.effectiveOpenRouterKey()),
            AiProvider.HUGGINGFACE to statusFor(AiProvider.HUGGINGFACE, keys.effectiveHuggingFaceKey())
        )
    }

    private fun markStatus(provider: AiProvider, state: ProviderDotState) {
        if (state == ProviderDotState.BUSY) {
            busyUntil[provider] = System.currentTimeMillis() + 60_000L
        } else if (state == ProviderDotState.READY) {
            busyUntil.remove(provider)
        }
        _providerStatus.value = _providerStatus.value.toMutableMap().apply {
            this[provider] = state
        }
    }

    suspend fun generateReply(
        prompt: String,
        systemPrompt: String,
        keys: ApiKeysBundle,
        history: List<Pair<String, String>> = emptyList(),
        imageJpegBytes: ByteArray? = null
    ): AiReplyResult? = withContext(Dispatchers.IO) {
        refreshKeyAvailability(keys)
        val notices = mutableListOf<String>()
        val order = listOf(
            AiProvider.GEMINI to keys.effectiveGeminiKey(),
            AiProvider.GROQ to keys.effectiveGroqKey(),
            AiProvider.OPENROUTER to keys.effectiveOpenRouterKey(),
            AiProvider.HUGGINGFACE to keys.effectiveHuggingFaceKey()
        )

        var lastFailedProvider: AiProvider? = null

        for ((provider, apiKey) in order) {
            if (apiKey.isBlank()) {
                markStatus(provider, ProviderDotState.NO_KEY)
                continue
            }

            try {
                val text = when (provider) {
                    AiProvider.GEMINI -> callGemini(apiKey, systemPrompt, prompt, history, imageJpegBytes)
                    AiProvider.GROQ -> callOpenAiCompatible(
                        url = "https://api.groq.com/openai/v1/chat/completions",
                        apiKey = apiKey,
                        model = "llama-3.1-8b-instant",
                        systemPrompt = systemPrompt,
                        prompt = prompt,
                        history = history
                    )
                    AiProvider.OPENROUTER -> callOpenAiCompatible(
                        url = "https://openrouter.ai/api/v1/chat/completions",
                        apiKey = apiKey,
                        model = "meta-llama/llama-3.2-3b-instruct:free",
                        systemPrompt = systemPrompt,
                        prompt = prompt,
                        history = history,
                        extraHeaders = mapOf(
                            "HTTP-Referer" to "https://pandumobile.app",
                            "X-Title" to "PANDU MOBILE"
                        )
                    )
                    AiProvider.HUGGINGFACE -> callOpenAiCompatible(
                        url = "https://router.huggingface.co/v1/chat/completions",
                        apiKey = apiKey,
                        model = "mistralai/Mistral-7B-Instruct-v0.3",
                        systemPrompt = systemPrompt,
                        prompt = prompt,
                        history = history
                    )
                }

                markStatus(provider, ProviderDotState.READY)
                if (lastFailedProvider != null) {
                    val prevShort = when (lastFailedProvider) {
                        AiProvider.GEMINI -> "Gemini"
                        AiProvider.GROQ -> "Groq"
                        AiProvider.OPENROUTER -> "OpenRouter"
                        AiProvider.HUGGINGFACE -> "HuggingFace"
                    }
                    val curShort = when (provider) {
                        AiProvider.GEMINI -> "Gemini"
                        AiProvider.GROQ -> "Groq"
                        AiProvider.OPENROUTER -> "OpenRouter"
                        AiProvider.HUGGINGFACE -> "HuggingFace"
                    }
                    notices.add("$prevShort busy tha, $curShort se jawab de raha hu")
                }

                return@withContext AiReplyResult(
                    text = text.trim(),
                    providerUsed = provider,
                    switchNotices = notices,
                    emotion = detectEmotion(text),
                    isOffline = false
                )
            } catch (e: Exception) {
                markStatus(provider, ProviderDotState.BUSY)
                lastFailedProvider = provider
            }
        }
        null
    }

    private fun callGemini(
        apiKey: String,
        systemPrompt: String,
        prompt: String,
        history: List<Pair<String, String>>,
        imageJpegBytes: ByteArray?
    ): String {
        val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=$apiKey"
        val contents = JSONArray()

        history.takeLast(8).forEach { (role, msg) ->
            val geminiRole = if (role == "user") "user" else "model"
            contents.put(
                JSONObject().apply {
                    put("role", geminiRole)
                    put("parts", JSONArray().put(JSONObject().put("text", msg)))
                }
            )
        }

        val userParts = JSONArray().put(JSONObject().put("text", prompt))
        if (imageJpegBytes != null && imageJpegBytes.isNotEmpty()) {
            val b64 = Base64.encodeToString(imageJpegBytes, Base64.NO_WRAP)
            userParts.put(
                JSONObject().put(
                    "inline_data",
                    JSONObject().apply {
                        put("mime_type", "image/jpeg")
                        put("data", b64)
                    }
                )
            )
        }
        contents.put(
            JSONObject().apply {
                put("role", "user")
                put("parts", userParts)
            }
        )

        val payload = JSONObject().apply {
            put(
                "system_instruction",
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt)))
            )
            put("contents", contents)
            put(
                "generationConfig",
                JSONObject().apply {
                    put("temperature", 0.75)
                    put("maxOutputTokens", 1400)
                }
            )
        }

        val request = Request.Builder()
            .url(url)
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        client.newCall(request).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("Gemini HTTP ${resp.code}: $body")
            }
            val json = JSONObject(body)
            val candidates = json.optJSONArray("candidates")
                ?: throw IllegalStateException("No candidates")
            val content = candidates.getJSONObject(0).getJSONObject("content")
            val parts = content.getJSONArray("parts")
            return parts.getJSONObject(0).getString("text")
        }
    }

    private fun callOpenAiCompatible(
        url: String,
        apiKey: String,
        model: String,
        systemPrompt: String,
        prompt: String,
        history: List<Pair<String, String>>,
        extraHeaders: Map<String, String> = emptyMap()
    ): String {
        val messages = JSONArray()
        messages.put(JSONObject().put("role", "system").put("content", systemPrompt))
        history.takeLast(8).forEach { (role, msg) ->
            val mappedRole = if (role == "user") "user" else "assistant"
            messages.put(JSONObject().put("role", mappedRole).put("content", msg))
        }
        messages.put(JSONObject().put("role", "user").put("content", prompt))

        val payload = JSONObject().apply {
            put("model", model)
            put("messages", messages)
            put("temperature", 0.75)
            put("max_tokens", 1200)
        }

        val reqBuilder = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
        extraHeaders.forEach { (k, v) -> reqBuilder.addHeader(k, v) }

        val request = reqBuilder
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        client.newCall(request).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("HTTP ${resp.code}: $body")
            }
            val json = JSONObject(body)
            val choices = json.getJSONArray("choices")
            return choices.getJSONObject(0).getJSONObject("message").getString("content")
        }
    }

    private fun detectEmotion(text: String): String {
        val low = text.lowercase()
        return when {
            low.contains("haha") || low.contains("lol") || low.contains("mast") || low.contains("😂") -> "funny"
            low.contains("ho gaya") || low.contains("ready") || low.contains("zabardast") -> "excited"
            low.contains("error") || low.contains("sorry") || low.contains("careful") -> "serious"
            else -> "happy"
        }
    }
}
