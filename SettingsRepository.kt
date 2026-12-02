package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ai.ApiKeysBundle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "pandu_settings")

enum class WakeWordPreset(val label: String) {
    HEY_PANDU("Hey Pandu"),
    SUNO_PANDU("Suno Pandu"),
    CUSTOM("Custom Wake Word")
}

enum class VoiceFallbackMode(val label: String) {
    AUTO_SWITCH("Auto Switch - Recommended"),
    ELEVENLABS_ONLY("ElevenLabs Only"),
    EDGE_ONLY("Edge Only - Free Unlimited")
}

enum class VoicePersona(val label: String) {
    MALE_TADDI("Male Taddi"),
    FEMALE_SOFT("Female Soft")
}

data class PanduSettings(
    val assistantName: String = "Pandu",
    val userName: String = "Bhai",
    val darkMode: Boolean = false,
    val wakeWordEnabled: Boolean = false,
    val wakeWordPreset: WakeWordPreset = WakeWordPreset.HEY_PANDU,
    val customWakeWord: String = "Hey Pandu",
    val floatingEnabled: Boolean = false,
    val geminiKey: String = "",
    val groqKey: String = "",
    val openRouterKey: String = "",
    val huggingFaceKey: String = "",
    val elevenLabsKey: String = "",
    val elevenLabsRemaining: Int = 7500,
    val elevenLabsLimit: Int = 10000,
    val voiceFallbackMode: VoiceFallbackMode = VoiceFallbackMode.AUTO_SWITCH,
    val voicePersona: VoicePersona = VoicePersona.MALE_TADDI,
    val voiceStability: Float = 0.5f,
    val voiceStyle: Float = 0.6f
) {
    fun toApiKeysBundle(): ApiKeysBundle = ApiKeysBundle(
        geminiKey = geminiKey,
        groqKey = groqKey,
        openRouterKey = openRouterKey,
        huggingFaceKey = huggingFaceKey,
        elevenLabsKey = elevenLabsKey
    )

    fun activeWakePhrases(): List<String> {
        val cleanName = assistantName.trim().ifEmpty { "Pandu" }.lowercase()
        val list = mutableListOf(
            "hey $cleanName",
            "suno $cleanName",
            "ok $cleanName",
            "hello $cleanName"
        )
        when (wakeWordPreset) {
            WakeWordPreset.HEY_PANDU -> list.add("hey pandu")
            WakeWordPreset.SUNO_PANDU -> list.add("suno pandu")
            WakeWordPreset.CUSTOM -> {
                val custom = customWakeWord.trim().lowercase()
                if (custom.isNotEmpty()) list.add(0, custom)
            }
        }
        return list.distinct()
    }

    fun elevenLabsPercentRemaining(): Float {
        if (elevenLabsLimit <= 0) return 0f
        return (elevenLabsRemaining.toFloat() / elevenLabsLimit.toFloat()).coerceIn(0f, 1f)
    }
}

class SettingsRepository(private val context: Context) {

    private object Keys {
        val ASSISTANT_NAME = stringPreferencesKey("assistant_name")
        val USER_NAME = stringPreferencesKey("user_name")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val WAKE_WORD_ENABLED = booleanPreferencesKey("wake_word_enabled")
        val WAKE_WORD_PRESET = stringPreferencesKey("wake_word_preset")
        val CUSTOM_WAKE_WORD = stringPreferencesKey("custom_wake_word")
        val FLOATING_ENABLED = booleanPreferencesKey("floating_enabled")
        val GEMINI_KEY = stringPreferencesKey("gemini_key")
        val GROQ_KEY = stringPreferencesKey("groq_key")
        val OPENROUTER_KEY = stringPreferencesKey("openrouter_key")
        val HUGGINGFACE_KEY = stringPreferencesKey("huggingface_key")
        val ELEVENLABS_KEY = stringPreferencesKey("elevenlabs_key")
        val ELEVENLABS_REMAINING = intPreferencesKey("elevenlabs_remaining")
        val ELEVENLABS_LIMIT = intPreferencesKey("elevenlabs_limit")
        val VOICE_FALLBACK_MODE = stringPreferencesKey("voice_fallback_mode")
        val VOICE_PERSONA = stringPreferencesKey("voice_persona")
        val VOICE_STABILITY = floatPreferencesKey("voice_stability")
        val VOICE_STYLE = floatPreferencesKey("voice_style")
    }

    val settingsFlow: Flow<PanduSettings> = context.dataStore.data.map { prefs ->
        PanduSettings(
            assistantName = prefs[Keys.ASSISTANT_NAME] ?: "Pandu",
            userName = prefs[Keys.USER_NAME] ?: "Bhai",
            darkMode = prefs[Keys.DARK_MODE] ?: false,
            wakeWordEnabled = prefs[Keys.WAKE_WORD_ENABLED] ?: false,
            wakeWordPreset = prefs[Keys.WAKE_WORD_PRESET]?.let {
                runCatching { WakeWordPreset.valueOf(it) }.getOrNull()
            } ?: WakeWordPreset.HEY_PANDU,
            customWakeWord = prefs[Keys.CUSTOM_WAKE_WORD] ?: "Hey Pandu",
            floatingEnabled = prefs[Keys.FLOATING_ENABLED] ?: false,
            geminiKey = prefs[Keys.GEMINI_KEY] ?: "",
            groqKey = prefs[Keys.GROQ_KEY] ?: "",
            openRouterKey = prefs[Keys.OPENROUTER_KEY] ?: "",
            huggingFaceKey = prefs[Keys.HUGGINGFACE_KEY] ?: "",
            elevenLabsKey = prefs[Keys.ELEVENLABS_KEY] ?: "",
            elevenLabsRemaining = prefs[Keys.ELEVENLABS_REMAINING] ?: 7500,
            elevenLabsLimit = prefs[Keys.ELEVENLABS_LIMIT] ?: 10000,
            voiceFallbackMode = prefs[Keys.VOICE_FALLBACK_MODE]?.let {
                runCatching { VoiceFallbackMode.valueOf(it) }.getOrNull()
            } ?: VoiceFallbackMode.AUTO_SWITCH,
            voicePersona = prefs[Keys.VOICE_PERSONA]?.let {
                runCatching { VoicePersona.valueOf(it) }.getOrNull()
            } ?: VoicePersona.MALE_TADDI,
            voiceStability = prefs[Keys.VOICE_STABILITY] ?: 0.5f,
            voiceStyle = prefs[Keys.VOICE_STYLE] ?: 0.6f
        )
    }

    suspend fun updateAssistantName(name: String) {
        val sanitized = name.trim().ifEmpty { "Pandu" }
        context.dataStore.edit { it[Keys.ASSISTANT_NAME] = sanitized }
    }

    suspend fun updateUserName(name: String) {
        val sanitized = name.trim().ifEmpty { "Bhai" }
        context.dataStore.edit { it[Keys.USER_NAME] = sanitized }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun setWakeWordEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.WAKE_WORD_ENABLED] = enabled }
    }

    suspend fun setWakeWordConfig(preset: WakeWordPreset, customWord: String) {
        context.dataStore.edit {
            it[Keys.WAKE_WORD_PRESET] = preset.name
            it[Keys.CUSTOM_WAKE_WORD] = customWord
        }
    }

    suspend fun setFloatingEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.FLOATING_ENABLED] = enabled }
    }

    suspend fun saveApiKeys(
        gemini: String,
        groq: String,
        openRouter: String,
        huggingFace: String,
        elevenLabs: String
    ) {
        context.dataStore.edit {
            it[Keys.GEMINI_KEY] = gemini.trim()
            it[Keys.GROQ_KEY] = groq.trim()
            it[Keys.OPENROUTER_KEY] = openRouter.trim()
            it[Keys.HUGGINGFACE_KEY] = huggingFace.trim()
            it[Keys.ELEVENLABS_KEY] = elevenLabs.trim()
        }
    }

    suspend fun updateElevenLabsQuota(remaining: Int, limit: Int) {
        context.dataStore.edit {
            it[Keys.ELEVENLABS_REMAINING] = remaining.coerceAtLeast(0)
            it[Keys.ELEVENLABS_LIMIT] = limit.coerceAtLeast(1)
        }
    }

    suspend fun decrementElevenLabsTokens(charsUsed: Int) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.ELEVENLABS_REMAINING] ?: 7500
            prefs[Keys.ELEVENLABS_REMAINING] = (current - charsUsed).coerceAtLeast(0)
        }
    }

    suspend fun updateVoiceSettings(
        mode: VoiceFallbackMode,
        persona: VoicePersona,
        stability: Float,
        style: Float
    ) {
        context.dataStore.edit {
            it[Keys.VOICE_FALLBACK_MODE] = mode.name
            it[Keys.VOICE_PERSONA] = persona.name
            it[Keys.VOICE_STABILITY] = stability.coerceIn(0f, 1f)
            it[Keys.VOICE_STYLE] = style.coerceIn(0f, 1f)
        }
    }
}
