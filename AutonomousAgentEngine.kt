package com.example.ai

import android.content.Context
import com.example.automation.PhoneAutomation
import com.example.data.local.PanduRepository
import com.example.data.local.PanduSettings
import kotlinx.coroutines.delay

data class AutonomousTaskResult(
    val finalReply: String,
    val createdFileName: String? = null,
    val createdFileLanguage: String? = null,
    val createdFileContent: String? = null,
    val providerUsed: AiProvider? = null,
    val switchNotices: List<String> = emptyList(),
    val emotion: String = "excited"
)

class AutonomousAgentEngine(
    private val context: Context,
    private val aiRouter: AiRouterEngine,
    private val offlineBrain: OfflineBrain,
    private val repository: PanduRepository
) {

    suspend fun runAutonomousTask(
        userPrompt: String,
        settings: PanduSettings,
        screenVisionBytes: ByteArray? = null,
        onPhaseUpdate: (AgentPhase, String) -> Unit
    ): AutonomousTaskResult {
        val low = userPrompt.lowercase()
        val assistantName = settings.assistantName
        val userName = settings.userName
        val keys = settings.toApiKeysBundle()

        // Step 1: SOCHO
        onPhaseUpdate(AgentPhase.SOCHO, "Bhai ye samajh raha hu: \"$userPrompt\"...")
        delay(250)

        // Check if this is an immediate offline-capable phone action
        val isCodeOrScriptTask = low.contains("python") ||
            low.contains("website") ||
            low.contains("html") ||
            low.contains("code") ||
            low.contains("script") ||
            low.contains("short")

        if (!isCodeOrScriptTask && screenVisionBytes == null) {
            val directOffline = offlineBrain.tryHandleOffline(
                input = userPrompt,
                assistantName = assistantName,
                userName = userName,
                hasAnyAiKey = keys.hasAnyAiKey(),
                isNetworkErrorFallback = false
            )
            if (directOffline != null) {
                onPhaseUpdate(AgentPhase.KARO, "Bhai seedha phone pe action kar raha hu...")
                delay(200)
                onPhaseUpdate(AgentPhase.DONE, "Ho gaya bhai!")
                return AutonomousTaskResult(
                    finalReply = directOffline.text,
                    providerUsed = null,
                    emotion = directOffline.emotion
                )
            }
        }

        // Step 2: DEKHO (Read memory + screen if available)
        onPhaseUpdate(AgentPhase.DEKHO, if (screenVisionBytes != null) "Screen dekh ke samajh raha hu bhai..." else "Purani memory aur context dekh raha hu...")
        val memoryFacts = repository.getTopFacts(8).joinToString("; ") { "${it.factKey}=${it.factValue}" }
        val recentHistory = repository.getRecentChatContext(8).map { it.role to it.content }

        val systemPrompt = """
            Tumhara naam "$assistantName" hai. Tum ek loyal, funny, smart Autonomous AI Agent dost ho jo user ko "$userName" ya "Bhai" bolke Hinglish/Hindi me baat karta hai.
            Saved User Memory: ${memoryFacts.ifEmpty { "None yet" }}.
            Agar user code, Python file, website (HTML/CSS/JS), ya YouTube Short script maange, toh clean working code do aur markdown code block ```language ... ``` me likho.
            Hamesha helpful, funny dost style me short aur clear jawab do.
        """.trimIndent()

        // Step 3: KARO
        onPhaseUpdate(AgentPhase.KARO, "Bhai ab kaam bana raha hu...")
        val aiRes = aiRouter.generateReply(
            prompt = userPrompt,
            systemPrompt = systemPrompt,
            keys = keys,
            history = recentHistory,
            imageJpegBytes = screenVisionBytes
        )

        if (aiRes == null) {
            // Fallback for code/website/script even when offline!
            if (isCodeOrScriptTask) {
                onPhaseUpdate(AgentPhase.KARO, "Offline starter code bana raha hu bhai...")
                val (fileName, lang, code) = buildOfflineTemplate(userPrompt, assistantName)
                onPhaseUpdate(AgentPhase.CHECK_KARO, "File syntax check kar raha hu...")
                delay(250)
                repository.saveWorkspaceFile(fileName, lang, code)
                PhoneAutomation.saveWorkspaceFileToDisk(context, fileName, code)
                onPhaseUpdate(AgentPhase.DONE, "Ho gaya bhai!")
                val keyTip = if (!keys.hasAnyAiKey()) "\n(Bhai API Key daal de Settings me, fir AI se aur advanced code banwaunga!)" else ""
                return AutonomousTaskResult(
                    finalReply = "Ho gaya bhai! Offline starter file '$fileName' bana ke save kar di hai. Apps -> Code Editor me khol ke dekh aur preview kar sakta hai!$keyTip",
                    createdFileName = fileName,
                    createdFileLanguage = lang,
                    createdFileContent = code,
                    emotion = "excited"
                )
            }

            val fallback = offlineBrain.tryHandleOffline(
                input = userPrompt,
                assistantName = assistantName,
                userName = userName,
                hasAnyAiKey = keys.hasAnyAiKey(),
                isNetworkErrorFallback = true
            )!!
            onPhaseUpdate(AgentPhase.DONE, "Ho gaya bhai!")
            return AutonomousTaskResult(
                finalReply = fallback.text,
                emotion = fallback.emotion
            )
        }

        // Step 4: CHECK KARO (+ DOBARA KARO if code has issues)
        var finalText = aiRes.text
        var createdName: String? = null
        var createdLang: String? = null
        var createdCode: String? = null

        val extracted = extractCodeBlock(finalText)
        if (extracted != null || isCodeOrScriptTask) {
            onPhaseUpdate(AgentPhase.CHECK_KARO, "Code aur file verify kar raha hu bhai...")
            var lang = extracted?.first ?: inferLanguage(low)
            var code = extracted?.second ?: finalText
            val fileName = suggestFileName(lang, low)

            val issue = validateCode(lang, code)
            if (issue != null && keys.hasAnyAiKey()) {
                onPhaseUpdate(AgentPhase.DOBARA_KARO, "Error mila ($issue), khud theek kar raha hu bhai...")
                val fixPrompt = "Fix this $lang code issue: $issue. Return ONLY corrected code in a ```$lang code block:\n$code"
                val fixed = aiRouter.generateReply(fixPrompt, systemPrompt, keys)
                val fixedBlock = fixed?.text?.let { extractCodeBlock(it) }
                if (fixedBlock != null) {
                    code = fixedBlock.second
                    lang = fixedBlock.first
                }
            }

            repository.saveWorkspaceFile(fileName, lang, code)
            PhoneAutomation.saveWorkspaceFileToDisk(context, fileName, code)
            createdName = fileName
            createdLang = lang
            createdCode = code
            if (!finalText.contains("Ho gaya", ignoreCase = true)) {
                finalText = "$finalText\n\nHo gaya bhai! '$fileName' workspace me save kar di hai."
            }
        }

        // Extract memory fact automatically if user told us something important
        if (low.contains("mera naam") || low.contains("mujhe pasand") || low.contains("yaad rakh")) {
            repository.rememberFact("user_context", userPrompt)
        }

        onPhaseUpdate(AgentPhase.DONE, "Ho gaya bhai!")
        return AutonomousTaskResult(
            finalReply = finalText,
            createdFileName = createdName,
            createdFileLanguage = createdLang,
            createdFileContent = createdCode,
            providerUsed = aiRes.providerUsed,
            switchNotices = aiRes.switchNotices,
            emotion = aiRes.emotion
        )
    }

    private fun extractCodeBlock(text: String): Pair<String, String>? {
        val regex = Regex("```([a-zA-Z0-9_-]*)\\s*\\n([\\s\\S]*?)```")
        val match = regex.find(text) ?: return null
        val lang = match.groupValues[1].ifBlank { "txt" }.lowercase()
        val body = match.groupValues[2].trim()
        return lang to body
    }

    private fun inferLanguage(low: String): String = when {
        low.contains("website") || low.contains("html") -> "html"
        low.contains("python") -> "python"
        low.contains("script") || low.contains("short") -> "script"
        low.contains("bash") || low.contains("kali") -> "bash"
        else -> "txt"
    }

    private fun suggestFileName(lang: String, low: String): String = when {
        lang == "html" || low.contains("website") -> "pandu_site_${System.currentTimeMillis() % 1000}.html"
        lang == "python" || lang == "py" -> "pandu_script_${System.currentTimeMillis() % 1000}.py"
        lang == "bash" || lang == "sh" -> "pandu_cmd_${System.currentTimeMillis() % 1000}.sh"
        lang == "script" -> "yt_short_${System.currentTimeMillis() % 1000}.txt"
        else -> "pandu_file_${System.currentTimeMillis() % 1000}.txt"
    }

    private fun validateCode(lang: String, code: String): String? {
        if (code.isBlank()) return "Empty code"
        if (lang == "html" && (!code.contains("<html", ignoreCase = true) && !code.contains("<body", ignoreCase = true))) {
            return "Missing HTML structure tags"
        }
        val openBraces = code.count { it == '{' }
        val closeBraces = code.count { it == '}' }
        if (openBraces != closeBraces && (lang == "html" || lang == "js" || lang == "css" || lang == "kotlin")) {
            return "Unbalanced curly braces { }"
        }
        return null
    }

    private fun buildOfflineTemplate(prompt: String, assistantName: String): Triple<String, String, String> {
        val low = prompt.lowercase()
        return when {
            low.contains("website") || low.contains("html") -> {
                val html = """
                    <!DOCTYPE html>
                    <html lang="en">
                    <head>
                      <meta charset="UTF-8" />
                      <meta name="viewport" content="width=device-width, initial-scale=1.0" />
                      <title>$assistantName Site</title>
                      <style>
                        body { font-family: sans-serif; background: linear-gradient(180deg, #3DA9FC, #9BE2FF); margin: 0; padding: 24px; color: #141B29; }
                        .card { background: #fff; border-radius: 14px; padding: 20px; border: 4px solid #56B83B; box-shadow: 0 8px 20px rgba(0,0,0,0.12); }
                        button { background: #2ECC71; color: #fff; border: none; padding: 12px 18px; border-radius: 8px; font-weight: bold; cursor: pointer; }
                      </style>
                    </head>
                    <body>
                      <div class="card">
                        <h1>Namaste Bhai! - $assistantName</h1>
                        <p>Ye website $assistantName ne tumhare liye banayi hai.</p>
                        <button onclick="document.getElementById('msg').innerText='Ho gaya bhai! Mast chal raha hai!'">Tap Me</button>
                        <p id="msg"></p>
                      </div>
                    </body>
                    </html>
                """.trimIndent()
                Triple("pandu_website.html", "html", html)
            }
            low.contains("python") -> {
                val py = """
                    # Generated by $assistantName
                    import datetime

                    def greet_bhai(name="Bhai"):
                        now = datetime.datetime.now().strftime("%I:%M %p")
                        print(f"Namaste {name}! Abhi {now} baj rahe hain.")

                    if __name__ == "__main__":
                        greet_bhai()
                """.trimIndent()
                Triple("pandu_helper.py", "python", py)
            }
            else -> {
                val script = """
                    === YOUTUBE SHORT SCRIPT (by $assistantName) ===
                    HOOK (0-3s): "Ruko bhai! Kya aapko pata hai mobile se hi AI agent ban sakta hai?"
                    BODY (3-35s): "Dekho ye Minecraft Steve jo screen pe har jagah ghoomta hai, Hindi samajhta hai aur khud kaam karta hai!"
                    CTA (35-45s): "Pasand aaya toh like thoko aur comment me 'PANDU' likho!"
                    HASHTAGS: #PanduMobile #AIAgent #TechHindi #Shorts
                """.trimIndent()
                Triple("yt_short_script.txt", "script", script)
            }
        }
    }
}
