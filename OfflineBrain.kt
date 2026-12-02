package com.example.ai

import android.content.Context
import com.example.automation.PhoneAutomation
import com.example.data.local.PanduRepository
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class OfflineBrain(
    private val context: Context,
    private val repository: PanduRepository
) {
    suspend fun tryHandleOffline(
        input: String,
        assistantName: String,
        userName: String,
        hasAnyAiKey: Boolean,
        isNetworkErrorFallback: Boolean = false
    ): AiReplyResult? {
        val text = input.trim()
        val low = text.lowercase()

        // 1. Time / Date
        if (low.contains("time kya") || low.contains("kitne baje") || low.contains("what time") || low == "time") {
            val timeStr = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
            return offlineResult("Bhai abhi $timeStr baj rahe hain! Time pe kaam niptao.", "happy")
        }
        if (low.contains("date kya") || low.contains("aaj kya date") || low.contains("aaj kaun sa din") || low.contains("today date")) {
            val dateStr = SimpleDateFormat("EEEE, dd MMMM yyyy", Locale("hi", "IN")).format(Date())
            return offlineResult("Bhai aaj $dateStr hai!", "happy")
        }

        // 2. App Launchers (Direct Zero-AI Execution)
        if (low.contains("whatsapp")) {
            val msgMatch = Regex("(?:bol|likh|bhej|message)\\s+(.+)$", RegexOption.IGNORE_CASE).find(text)
            val msg = msgMatch?.groupValues?.getOrNull(1)
            val res = PhoneAutomation.openWhatsApp(context, message = msg)
            return offlineResult(res, "excited")
        }
        if (low.contains("youtube") && !low.contains("short script") && !low.contains("script")) {
            val playMatch = Regex("(?:chala|chalao|play|search)\\s+(.+)$", RegexOption.IGNORE_CASE).find(text)
            val query = playMatch?.groupValues?.getOrNull(1)
                ?.replace("youtube", "", ignoreCase = true)
                ?.replace("pe", "", ignoreCase = true)
                ?.trim()
            val res = PhoneAutomation.openYouTube(context, query?.ifBlank { null })
            return offlineResult(res, "excited")
        }
        if (low.contains("instagram") || low.contains("insta kholo")) {
            return offlineResult(PhoneAutomation.openInstagram(context), "excited")
        }
        if (low.contains("termux") || low.contains("kali")) {
            val cmd = if (low.contains("update")) "pkg update && pkg upgrade -y" else "whoami && uname -a"
            return offlineResult(PhoneAutomation.openTermuxCommand(context, cmd), "excited")
        }

        // 3. Alarm
        if (low.contains("alarm")) {
            val numMatch = Regex("(\\d{1,2})(?::(\\d{2}))?").find(low)
            val rawHour = numMatch?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 7
            val minute = numMatch?.groupValues?.getOrNull(2)?.toIntOrNull() ?: 0
            val hour = when {
                low.contains("shaam") || low.contains("raat") || low.contains("pm") -> if (rawHour < 12) rawHour + 12 else rawHour
                else -> rawHour
            }
            val res = PhoneAutomation.setAlarm(context, hour, minute, "$assistantName Alarm")
            repository.addReminder("Alarm $hour:${minute.toString().padStart(2, '0')}", "Alarm")
            return offlineResult(res, "excited")
        }

        // 4. Scroll Up / Down
        if (low.contains("scroll up") || low.contains("upar scroll")) {
            return offlineResult(PhoneAutomation.scrollScreen(up = true), "happy")
        }
        if (low.contains("scroll down") || low.contains("neeche scroll")) {
            return offlineResult(PhoneAutomation.scrollScreen(up = false), "happy")
        }

        // 5. Remember Name or Fact
        val nameMatch = Regex("mera naam (.+?)(?: hai|$)", RegexOption.IGNORE_CASE).find(text)
        if (nameMatch != null) {
            val newName = nameMatch.groupValues[1].trim()
            repository.rememberFact("user_name", newName)
            return offlineResult("Samajh gaya $newName bhai! Ab se tera naam dimag me lock kar liya.", "funny")
        }

        if (low.startsWith("note banao") || low.startsWith("yaad rakhna") || low.startsWith("save note")) {
            val body = text.substringAfter(" ", "").trim().ifEmpty { text }
            val fileName = "note_${System.currentTimeMillis() % 10000}.txt"
            repository.saveWorkspaceFile(fileName, "note", body)
            repository.rememberFact("note", body)
            PhoneAutomation.saveWorkspaceFileToDisk(context, fileName, body)
            return offlineResult("Ho gaya bhai! Note '$fileName' me save kar diya.", "excited")
        }

        // 6. Yesterday / Memory Recall
        if (low.contains("kal tune kya") || low.contains("kal kya") || low.contains("pichli baat") || low.contains("yaad hai")) {
            val yesterdayMsgs = repository.getYesterdaysMessages()
            val facts = repository.getTopFacts(5)
            val reply = buildString {
                append("Haan $userName bhai, sab yaad hai! ")
                if (yesterdayMsgs.isNotEmpty()) {
                    append("Kal apni ${yesterdayMsgs.size} baatein hui thin, last me baat thi: \"${yesterdayMsgs.last().content.take(90)}\". ")
                } else {
                    append("Kal ki chat history clean thi, par meri memory me ye baatein saved hain: ")
                }
                if (facts.isNotEmpty()) {
                    append(facts.joinToString(" | ") { "${it.factKey}: ${it.factValue}" })
                } else {
                    append("Abhi tak koi special note nahi bola hai tune, bol de mai yaad rakh lunga!")
                }
            }
            return offlineResult(reply, "happy")
        }

        // 7. Greetings
        if (low in listOf("hi", "hello", "hey", "namaste", "hii", "hlo") ||
            low.contains("kaise ho") || low.contains("kya haal")
        ) {
            val jokes = listOf(
                "Namaste $userName bhai! Mai $assistantName hu, ekdum kadak aur full charge! Batao aaj kya toofan machana hai?",
                "Aur $userName bhai kya haal chal! Coffee pi ya bina fuel ke hi shuru ho gaye? Hukum karo!",
                "Haan bhai $userName! $assistantName hazir hai — WhatsApp kholna ho, code likhna ho ya alarm lagana ho, bol daal!"
            )
            val suffix = if (!hasAnyAiKey) "\n\n(Tip: Bhai Setting me API Key daal de, fir full power me aa jaunga!)" else ""
            return offlineResult(jokes.random() + suffix, "funny")
        }

        // 8. If network failed or no AI key configured, return guaranteed Offline Brain response
        if (isNetworkErrorFallback || !hasAnyAiKey) {
            val reason = if (!hasAnyAiKey) {
                "Bhai API Key daal de, fir full power me aa jaunga! Abhi mai Offline Brain se madad kar raha hu — tum mujhse Time, Date, WhatsApp/YouTube/Insta kholne, Alarm lagane, Note save karne, ya Website/Python starter file banane ko bol sakte ho."
            } else {
                "Bhai abhi saare AI servers busy hain ya internet slow hai, par mai ruka nahi! Offline mode me App kholna, Alarm, Note, Time/Date sab chalu hai."
            }
            return offlineResult(reason, "calm")
        }

        return null
    }

    private fun offlineResult(text: String, emotion: String) = AiReplyResult(
        text = text,
        providerUsed = null,
        emotion = emotion,
        isOffline = true
    )
}
