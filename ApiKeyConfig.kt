/**
 * ============================================================================
 * PANDU MOBILE — API KEY CONFIGURATION GUIDE
 * ============================================================================
 * API Keys kaha dalni hai? (2 aasan tarike):
 *
 * 1) APP KE ANDAR SETTINGS SCREEN ME (Recommended for Phone APK Users):
 *    App kholo -> [Setting] tab -> "AI API Keys" aur "Voice Engine" section me
 *    apni keys paste karke Save karo:
 *      - Gemini Key      (Google AI Studio: aistudio.google.com)
 *      - Groq Key        (console.groq.com - Free & Super Fast)
 *      - OpenRouter Key  (openrouter.ai - Free Llama/Mistral models)
 *      - HuggingFace Key (huggingface.co/settings/tokens)
 *      - ElevenLabs Key  (elevenlabs.io - Human Voice)
 *
 * 2) BUILD TIME (.env / AI Studio Secrets Panel):
 *    Optional default keys `.env` file ya AI Studio Secrets panel me daal sakte ho:
 *      GEMINI_API_KEY, GROQ_API_KEY, OPENROUTER_API_KEY, HUGGINGFACE_API_KEY, ELEVENLABS_API_KEY
 *    Jo `BuildConfig.*` ke through automatically inject ho jayengi.
 *
 * Agar koi API Key nahi dali hai, tab bhi PANDU MOBILE Offline Brain +
 * Edge/Google/Phone Voice ke saath kaam karega!
 * ============================================================================
 */
package com.example.ai

import com.example.BuildConfig

data class ApiKeysBundle(
    val geminiKey: String = "",
    val groqKey: String = "",
    val openRouterKey: String = "",
    val huggingFaceKey: String = "",
    val elevenLabsKey: String = ""
) {
    private fun cleanOrDefault(userVal: String, buildVal: String): String {
        val u = userVal.trim()
        if (u.isNotEmpty()) return u
        val b = buildVal.trim()
        return if (b.startsWith("MY_") || b.startsWith("YOUR_")) "" else b
    }

    fun effectiveGeminiKey(): String = cleanOrDefault(geminiKey, BuildConfig.GEMINI_API_KEY)

    fun effectiveGroqKey(): String = cleanOrDefault(groqKey, BuildConfig.GROQ_API_KEY)

    fun effectiveOpenRouterKey(): String = cleanOrDefault(openRouterKey, BuildConfig.OPENROUTER_API_KEY)

    fun effectiveHuggingFaceKey(): String = cleanOrDefault(huggingFaceKey, BuildConfig.HUGGINGFACE_API_KEY)

    fun effectiveElevenLabsKey(): String = cleanOrDefault(elevenLabsKey, BuildConfig.ELEVENLABS_API_KEY)

    fun hasAnyAiKey(): Boolean =
        effectiveGeminiKey().isNotEmpty() ||
            effectiveGroqKey().isNotEmpty() ||
            effectiveOpenRouterKey().isNotEmpty() ||
            effectiveHuggingFaceKey().isNotEmpty()
}
