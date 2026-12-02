package com.example.ai

enum class AiProvider(val displayName: String, val shortCode: String) {
    GEMINI("Gemini 2.0 Flash", "G"),
    GROQ("Groq Llama 3.1 8B", "Q"),
    OPENROUTER("OpenRouter Free", "O"),
    HUGGINGFACE("HuggingFace Free", "H")
}

enum class ProviderDotState {
    READY,  // Green = Chal raha
    BUSY,   // Red = Busy / Quota / Error
    NO_KEY  // Gray = Key not entered
}

enum class AgentPhase(val label: String) {
    IDLE("Ready"),
    SOCHO("SOCHO"),
    DEKHO("DEKHO"),
    KARO("KARO"),
    CHECK_KARO("CHECK KARO"),
    DOBARA_KARO("DOBARA KARO"),
    DONE("HO GAYA BHAI!")
}

data class AiReplyResult(
    val text: String,
    val providerUsed: AiProvider?,
    val switchNotices: List<String> = emptyList(),
    val emotion: String = "happy",
    val isOffline: Boolean = false
)
