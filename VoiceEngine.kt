package com.example.voice

import android.content.Context
import android.media.MediaPlayer
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.data.local.PanduSettings
import com.example.data.local.SettingsRepository
import com.example.data.local.VoiceFallbackMode
import com.example.data.local.VoicePersona
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

class VoiceEngine(
    private val context: Context,
    private val settingsRepository: SettingsRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val client = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _activeTier = MutableStateFlow("Ready")
    val activeTier: StateFlow<String> = _activeTier.asStateFlow()

    private var androidTts: TextToSpeech? = null
    private var ttsReady = false
    private var mediaPlayer: MediaPlayer? = null

    init {
        initAndroidTts()
    }

    private fun initAndroidTts() {
        androidTts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val res = androidTts?.setLanguage(Locale("hi", "IN"))
                if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                    androidTts?.language = Locale.US
                }
                ttsReady = true
                androidTts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _isSpeaking.value = true
                    }

                    override fun onDone(utteranceId: String?) {
                        _isSpeaking.value = false
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _isSpeaking.value = false
                    }
                })
            }
        }
    }

    suspend fun refreshElevenLabsQuota(apiKey: String) = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) return@withContext
        try {
            val req = Request.Builder()
                .url("https://api.elevenlabs.io/v1/user/subscription")
                .addHeader("xi-api-key", apiKey.trim())
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val json = JSONObject(resp.body?.string().orEmpty())
                    val used = json.optInt("character_count", 0)
                    val limit = json.optInt("character_limit", 10000).coerceAtLeast(1)
                    val remaining = (limit - used).coerceAtLeast(0)
                    settingsRepository.updateElevenLabsQuota(remaining, limit)
                }
            }
        } catch (_: Exception) {
        }
    }

    suspend fun speak(
        rawText: String,
        settings: PanduSettings,
        emotion: String = "happy",
        onNotice: (String) -> Unit = {}
    ) {
        val cleanText = rawText
            .replace(Regex("```[\\s\\S]*?```"), "Code file tayar hai.")
            .replace(Regex("[*_#`]"), "")
            .trim()
            .take(500)
        if (cleanText.isEmpty()) return

        stopSpeaking()

        val elevenKey = settings.toApiKeysBundle().effectiveElevenLabsKey()
        val lowQuota = settings.elevenLabsPercentRemaining() < 0.10f

        when (settings.voiceFallbackMode) {
            VoiceFallbackMode.ELEVENLABS_ONLY -> {
                if (elevenKey.isNotEmpty()) {
                    if (lowQuota) {
                        onNotice("Bhai token khatam hone wala hai, mai Edge pe ja raha hu")
                    }
                    val ok = playElevenLabs(cleanText, elevenKey, settings)
                    if (ok) return
                    onNotice("ElevenLabs token khatam, Edge pe aa gaya bhai")
                }
            }
            VoiceFallbackMode.EDGE_ONLY -> {
                _activeTier.value = "Edge TTS (Free)"
                if (playEdgeTts(cleanText, settings.voicePersona, emotion)) return
            }
            VoiceFallbackMode.AUTO_SWITCH -> {
                if (elevenKey.isNotEmpty()) {
                    if (lowQuota) {
                        onNotice("Bhai token khatam hone wala hai, mai Edge pe ja raha hu")
                    } else {
                        _activeTier.value = "ElevenLabs Human"
                        val ok = playElevenLabs(cleanText, elevenKey, settings)
                        if (ok) return
                        onNotice("ElevenLabs token khatam, Edge pe aa gaya bhai")
                    }
                }
                _activeTier.value = "Edge TTS (Free)"
                if (playEdgeTts(cleanText, settings.voicePersona, emotion)) return
            }
        }

        // Tier 3 & 4: Google Natural Voice / Offline Android TTS
        _activeTier.value = "Google/Offline Voice"
        playAndroidTts(cleanText, settings.voicePersona, emotion)
    }

    private suspend fun playElevenLabs(
        text: String,
        apiKey: String,
        settings: PanduSettings
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val voiceId = when (settings.voicePersona) {
                VoicePersona.MALE_TADDI -> "pNInz6obpgDQGcFmaJgB" // Deep energetic male
                VoicePersona.FEMALE_SOFT -> "21m00Tcm4TlvDq8ikWAM" // Soft expressive female
            }
            val payload = JSONObject().apply {
                put("text", text)
                put("model_id", "eleven_multilingual_v2")
                put(
                    "voice_settings",
                    JSONObject().apply {
                        put("stability", settings.voiceStability.toDouble())
                        put("similarity_boost", 0.75)
                        put("style", settings.voiceStyle.toDouble())
                        put("use_speaker_boost", true)
                    }
                )
            }
            val req = Request.Builder()
                .url("https://api.elevenlabs.io/v1/text-to-speech/$voiceId")
                .addHeader("xi-api-key", apiKey)
                .addHeader("Accept", "audio/mpeg")
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()

            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext false
                val bytes = resp.body?.bytes() ?: return@withContext false
                if (bytes.isEmpty()) return@withContext false
                settingsRepository.decrementElevenLabsTokens(text.length)
                playMp3Bytes(bytes)
                true
            }
        } catch (_: Exception) {
            false
        }
    }

    private suspend fun playEdgeTts(
        text: String,
        persona: VoicePersona,
        emotion: String
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val voiceName = when (persona) {
                VoicePersona.MALE_TADDI -> "hi-IN-MadhurNeural"
                VoicePersona.FEMALE_SOFT -> "hi-IN-SwaraNeural"
            }
            val pitch = when (emotion) {
                "happy", "excited", "funny" -> "+6Hz"
                "serious", "calm" -> "-4Hz"
                else -> "+0Hz"
            }
            val rate = when (emotion) {
                "excited", "funny" -> "+8%"
                "calm", "serious" -> "-6%"
                else -> "+0%"
            }

            val bytes = fetchEdgeTtsAudio(text, voiceName, pitch, rate) ?: return@withContext false
            if (bytes.isEmpty()) return@withContext false
            playMp3Bytes(bytes)
            true
        } catch (_: Exception) {
            false
        }
    }

    private suspend fun fetchEdgeTtsAudio(
        text: String,
        voiceName: String,
        pitch: String,
        rate: String
    ): ByteArray? = suspendCancellableCoroutine { cont ->
        val connId = UUID.randomUUID().toString().replace("-", "")
        val reqId = UUID.randomUUID().toString().replace("-", "")
        val url =
            "wss://speech.platform.bing.com/consumer/speech/synthesize/readaloud/edge/v1?TrustedClientToken=6A5AA1D4EAFF4E9FB37E23D68491D6F4&ConnectionId=$connId"

        val request = Request.Builder()
            .url(url)
            .addHeader("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/120.0.0.0 Safari/537.36 Edg/120.0.0.0")
            .addHeader("Origin", "chrome-extension://jdiccldimpdaibmpdkjnbmckianbfold")
            .build()

        val audioStream = ByteArrayOutputStream()
        var resumed = false

        val ws = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                val configMsg = "Content-Type:application/json; charset=utf-8\r\nPath:speech.config\r\n\r\n" +
                    """{"context":{"synthesis":{"audio":{"metadataoptions":{"sentenceBoundaryEnabled":"false","wordBoundaryEnabled":"false"},"outputFormat":"audio-24khz-48kbitrate-mono-mp3"}}}}"""
                webSocket.send(configMsg)

                val escaped = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                val ssml = "<speak version='1.0' xmlns='http://www.w3.org/2001/10/synthesis' xml:lang='hi-IN'>" +
                    "<voice name='$voiceName'><prosody pitch='$pitch' rate='$rate'>$escaped</prosody></voice></speak>"
                val ssmlMsg = "X-RequestId:$reqId\r\nContent-Type:application/ssml+xml\r\nPath:ssml\r\n\r\n$ssml"
                webSocket.send(ssmlMsg)
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                if (text.contains("Path:turn.end")) {
                    webSocket.close(1000, "Done")
                    if (!resumed) {
                        resumed = true
                        cont.resume(audioStream.toByteArray())
                    }
                }
            }

            override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                val arr = bytes.toByteArray()
                if (arr.size > 2) {
                    val headerLen = ((arr[0].toInt() and 0xFF) shl 8) or (arr[1].toInt() and 0xFF)
                    val offset = 2 + headerLen
                    if (offset < arr.size) {
                        audioStream.write(arr, offset, arr.size - offset)
                    }
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                if (!resumed) {
                    resumed = true
                    cont.resume(null)
                }
            }
        })

        cont.invokeOnCancellation {
            ws.cancel()
        }
    }

    private suspend fun playMp3Bytes(bytes: ByteArray) = withContext(Dispatchers.Main) {
        val tempFile = File(context.cacheDir, "pandu_tts_${System.currentTimeMillis()}.mp3")
        tempFile.writeBytes(bytes)
        mediaPlayer?.release()
        mediaPlayer = MediaPlayer().apply {
            setDataSource(tempFile.absolutePath)
            setOnCompletionListener {
                _isSpeaking.value = false
                tempFile.delete()
            }
            setOnErrorListener { _, _, _ ->
                _isSpeaking.value = false
                tempFile.delete()
                true
            }
            prepare()
            _isSpeaking.value = true
            start()
        }
    }

    private fun playAndroidTts(text: String, persona: VoicePersona, emotion: String) {
        if (!ttsReady) {
            _isSpeaking.value = false
            return
        }
        scope.launch(Dispatchers.Main) {
            val pitch = when (persona) {
                VoicePersona.MALE_TADDI -> if (emotion == "excited" || emotion == "funny") 0.95f else 0.85f
                VoicePersona.FEMALE_SOFT -> if (emotion == "excited" || emotion == "funny") 1.25f else 1.12f
            }
            val rate = when (emotion) {
                "excited", "funny" -> 1.08f
                "calm", "serious" -> 0.92f
                else -> 1.0f
            }
            androidTts?.setPitch(pitch)
            androidTts?.setSpeechRate(rate)
            val params = Bundle()
            _isSpeaking.value = true
            androidTts?.speak(text, TextToSpeech.QUEUE_FLUSH, params, "pandu_utt_${System.currentTimeMillis()}")
        }
    }

    fun stopSpeaking() {
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
            mediaPlayer = null
        } catch (_: Exception) {
        }
        try {
            androidTts?.stop()
        } catch (_: Exception) {
        }
        _isSpeaking.value = false
    }

    fun shutdown() {
        stopSpeaking()
        androidTts?.shutdown()
    }
}
