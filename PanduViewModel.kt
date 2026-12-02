package com.example.ui

import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.PanduApp
import com.example.ai.AgentPhase
import com.example.ai.AiProvider
import com.example.ai.ProviderDotState
import com.example.automation.PhoneAutomation
import com.example.data.local.ChatMessageEntity
import com.example.data.local.MemoryFactEntity
import com.example.data.local.PanduSettings
import com.example.data.local.ReminderEntity
import com.example.data.local.VoiceFallbackMode
import com.example.data.local.VoicePersona
import com.example.data.local.WakeWordPreset
import com.example.data.local.WorkspaceFileEntity
import com.example.service.FloatingAction
import com.example.service.FloatingSteveBus
import com.example.service.FloatingSteveService
import com.example.service.ScreenVisionBus
import com.example.service.ScreenVisionService
import com.example.voice.ListeningMode
import com.example.voice.WakeWordManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

enum class MainTab {
    BOLO,
    CHAT,
    APPS,
    SETTING
}

enum class AppToolRoute {
    HUB,
    WHATSAPP,
    YOUTUBE,
    CODE_EDITOR,
    NOTES_MEMORY,
    ALARM_REMINDER,
    YT_SHORT_SCRIPT,
    KALI_TERMUX,
    PHOTO_EDITOR
}

class PanduViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as PanduApp
    private val settingsRepo = app.settingsRepository
    private val panduRepo = app.panduRepository
    private val aiRouter = app.aiRouterEngine
    private val agentEngine = app.agentEngine
    private val voiceEngine = app.voiceEngine

    val settings: StateFlow<PanduSettings> = settingsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PanduSettings())

    val messages: StateFlow<List<ChatMessageEntity>> = panduRepo.messages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val memoryFacts: StateFlow<List<MemoryFactEntity>> = panduRepo.memoryFacts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val workspaceFiles: StateFlow<List<WorkspaceFileEntity>> = panduRepo.workspaceFiles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reminders: StateFlow<List<ReminderEntity>> = panduRepo.reminders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val providerStatus: StateFlow<Map<AiProvider, ProviderDotState>> = aiRouter.providerStatus
    val isSpeaking: StateFlow<Boolean> = voiceEngine.isSpeaking
    val activeVoiceTier: StateFlow<String> = voiceEngine.activeTier
    val isFloatingRunning: StateFlow<Boolean> = FloatingSteveBus.isRunning
    val isVisionActive: StateFlow<Boolean> = ScreenVisionBus.isVisionActive

    private val _selectedTab = MutableStateFlow(MainTab.BOLO)
    val selectedTab: StateFlow<MainTab> = _selectedTab.asStateFlow()

    private val _appToolRoute = MutableStateFlow(AppToolRoute.HUB)
    val appToolRoute: StateFlow<AppToolRoute> = _appToolRoute.asStateFlow()

    private val _agentPhase = MutableStateFlow(AgentPhase.IDLE)
    val agentPhase: StateFlow<AgentPhase> = _agentPhase.asStateFlow()

    private val _agentStatusText = MutableStateFlow("Ready hu bhai!")
    val agentStatusText: StateFlow<String> = _agentStatusText.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _selectedEditorFileId = MutableStateFlow<Long?>(null)
    val selectedEditorFileId: StateFlow<Long?> = _selectedEditorFileId.asStateFlow()

    private val _pendingAttachmentUri = MutableStateFlow<Uri?>(null)
    val pendingAttachmentUri: StateFlow<Uri?> = _pendingAttachmentUri.asStateFlow()

    val wakeWordManager = WakeWordManager(
        context = application,
        onWakeWordTriggered = {
            FloatingSteveBus.triggerJump()
            FloatingSteveBus.setGlowing(true)
            viewModelScope.launch {
                val s = settingsRepo.settingsFlow.first()
                voiceEngine.speak(
                    rawText = "Haan bhai bolo! Sun raha hu.",
                    settings = s,
                    emotion = "excited"
                )
            }
        },
        onCommandRecognized = { spoken ->
            FloatingSteveBus.setGlowing(false)
            if (spoken.isNotBlank()) {
                sendUserCommand(spoken)
            }
        },
        onSleepTimeout = {
            FloatingSteveBus.setGlowing(false)
            _agentStatusText.value = "10s chup raha, Sleep Mode me gaya bhai."
        }
    )

    val listeningMode: StateFlow<ListeningMode> = wakeWordManager.mode
    val partialSpeech: StateFlow<String> = wakeWordManager.partialText

    init {
        viewModelScope.launch {
            settingsRepo.settingsFlow.collect { s ->
                aiRouter.refreshKeyAvailability(s.toApiKeysBundle())
                wakeWordManager.updateWakePhrases(s.activeWakePhrases(), s.wakeWordEnabled)
            }
        }
        viewModelScope.launch {
            listeningMode.collect { mode ->
                FloatingSteveBus.setListening(mode != ListeningMode.SLEEP_OFF)
            }
        }
        viewModelScope.launch {
            FloatingSteveBus.uiActions.collect { action ->
                when (action) {
                    FloatingAction.OPEN_CHAT -> _selectedTab.value = MainTab.CHAT
                    FloatingAction.START_VOICE -> {
                        _selectedTab.value = MainTab.BOLO
                        wakeWordManager.startActiveCommandListening()
                    }
                    FloatingAction.OPEN_APPS -> {
                        _selectedTab.value = MainTab.APPS
                        _appToolRoute.value = AppToolRoute.HUB
                    }
                }
            }
        }
        seedWelcomeIfEmpty()
    }

    private fun seedWelcomeIfEmpty() {
        viewModelScope.launch {
            val existing = panduRepo.getRecentChatContext(1)
            if (existing.isEmpty()) {
                val s = settingsRepo.settingsFlow.first()
                val tip = if (!s.toApiKeysBundle().hasAnyAiKey()) {
                    "Namaste Bhai! Mai ${s.assistantName} hu. Abhi Offline Brain ON hai — time, apps, alarm, notes, starter code sab chalega! Setting me API Key daal de, fir full power me aa jaunga!"
                } else {
                    "Namaste Bhai! Mai ${s.assistantName} hu, ekdum full power Autonomous Agent! Bolo kya kaam karwana hai?"
                }
                panduRepo.addMessage("assistant", tip, providerLabel = "System", emotion = "happy")
            }
        }
    }

    fun selectTab(tab: MainTab) {
        _selectedTab.value = tab
    }

    fun openAppTool(route: AppToolRoute) {
        _selectedTab.value = MainTab.APPS
        _appToolRoute.value = route
    }

    fun setPendingAttachment(uri: Uri?) {
        _pendingAttachmentUri.value = uri
    }

    fun selectEditorFile(id: Long?) {
        _selectedEditorFileId.value = id
    }

    fun startVoiceCommandNow() {
        FloatingSteveBus.triggerJump()
        FloatingSteveBus.setGlowing(true)
        wakeWordManager.startActiveCommandListening()
    }

    fun stopVoiceListening() {
        FloatingSteveBus.setGlowing(false)
        wakeWordManager.stopAll()
    }

    fun sendUserCommand(rawText: String) {
        val text = rawText.trim()
        val attachUri = _pendingAttachmentUri.value
        if (text.isEmpty() && attachUri == null) return

        val prompt = text.ifEmpty { "Bhai is image ko dekh ke batao kya hai aur kya kar sakte hain." }
        _pendingAttachmentUri.value = null

        viewModelScope.launch {
            _isBusy.value = true
            val currentSettings = settingsRepo.settingsFlow.first()

            panduRepo.addMessage(
                role = "user",
                content = prompt,
                attachmentUri = attachUri?.toString()
            )

            // Grab attachment bytes or latest 2-sec screen vision frame
            val visionBytes: ByteArray? = when {
                attachUri != null -> decodeUriToJpeg(attachUri)
                ScreenVisionBus.isVisionActive.value -> ScreenVisionBus.latestFrameJpeg.value
                else -> null
            }

            val result = agentEngine.runAutonomousTask(
                userPrompt = prompt,
                settings = currentSettings,
                screenVisionBytes = visionBytes,
                onPhaseUpdate = { phase, msg ->
                    _agentPhase.value = phase
                    _agentStatusText.value = msg
                }
            )

            result.switchNotices.forEach { notice ->
                panduRepo.addMessage(role = "notice", content = notice)
            }

            panduRepo.addMessage(
                role = "assistant",
                content = result.finalReply,
                providerLabel = result.providerUsed?.displayName ?: "Offline Brain",
                emotion = result.emotion
            )

            if (result.createdFileName != null) {
                val saved = panduRepo.workspaceFiles.first().firstOrNull { it.fileName == result.createdFileName }
                _selectedEditorFileId.value = saved?.id
            }

            _isBusy.value = false
            voiceEngine.speak(
                rawText = result.finalReply,
                settings = currentSettings,
                emotion = result.emotion,
                onNotice = { notice ->
                    viewModelScope.launch {
                        panduRepo.addMessage(role = "notice", content = notice)
                    }
                }
            )
        }
    }

    fun speakMessage(text: String, emotion: String) {
        viewModelScope.launch {
            val s = settingsRepo.settingsFlow.first()
            voiceEngine.speak(text, s, emotion) { notice ->
                viewModelScope.launch {
                    panduRepo.addMessage(role = "notice", content = notice)
                }
            }
        }
    }

    fun stopSpeaking() = voiceEngine.stopSpeaking()

    fun toggleFloatingSteve(enable: Boolean) {
        viewModelScope.launch {
            settingsRepo.setFloatingEnabled(enable)
            if (enable && Settings.canDrawOverlays(app)) {
                FloatingSteveService.start(app)
            } else {
                FloatingSteveService.stop(app)
            }
        }
    }

    fun handleOverlayPermissionReturned() {
        if (Settings.canDrawOverlays(app)) {
            toggleFloatingSteve(true)
        }
    }

    fun updateAssistantName(name: String) {
        viewModelScope.launch {
            settingsRepo.updateAssistantName(name)
            val clean = name.trim().ifEmpty { "Pandu" }
            panduRepo.addMessage("notice", "Assistant ka naam ab '$clean' set ho gaya hai bhai!")
        }
    }

    fun updateUserName(name: String) {
        viewModelScope.launch {
            settingsRepo.updateUserName(name)
            panduRepo.rememberFact("user_name", name.trim())
        }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setDarkMode(enabled) }
    }

    fun setWakeWordEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setWakeWordEnabled(enabled) }
    }

    fun setWakeWordConfig(preset: WakeWordPreset, customWord: String) {
        viewModelScope.launch { settingsRepo.setWakeWordConfig(preset, customWord) }
    }

    fun saveApiKeys(
        gemini: String,
        groq: String,
        openRouter: String,
        huggingFace: String,
        elevenLabs: String
    ) {
        viewModelScope.launch {
            settingsRepo.saveApiKeys(gemini, groq, openRouter, huggingFace, elevenLabs)
            if (elevenLabs.isNotBlank()) {
                voiceEngine.refreshElevenLabsQuota(elevenLabs)
            }
            panduRepo.addMessage("notice", "API Keys phone me save ho gayi bhai! Status dots update ho gaye.")
        }
    }

    fun refreshElevenLabsQuota() {
        viewModelScope.launch {
            val key = settings.value.toApiKeysBundle().effectiveElevenLabsKey()
            voiceEngine.refreshElevenLabsQuota(key)
        }
    }

    fun updateVoiceSettings(
        mode: VoiceFallbackMode,
        persona: VoicePersona,
        stability: Float,
        style: Float
    ) {
        viewModelScope.launch {
            settingsRepo.updateVoiceSettings(mode, persona, stability, style)
        }
    }

    fun saveWorkspaceFile(fileName: String, language: String, content: String) {
        viewModelScope.launch {
            val id = panduRepo.saveWorkspaceFile(fileName, language, content)
            PhoneAutomation.saveWorkspaceFileToDisk(app, fileName, content)
            _selectedEditorFileId.value = id
        }
    }

    fun deleteWorkspaceFile(id: Long) {
        viewModelScope.launch { panduRepo.deleteWorkspaceFile(id) }
    }

    fun addNoteOrMemory(key: String, value: String) {
        viewModelScope.launch {
            panduRepo.rememberFact(key, value)
        }
    }

    fun deleteMemoryFact(id: Long) {
        viewModelScope.launch { panduRepo.deleteFact(id) }
    }

    fun addReminder(title: String, timeLabel: String) {
        viewModelScope.launch { panduRepo.addReminder(title, timeLabel) }
    }

    fun toggleReminder(reminder: ReminderEntity) {
        viewModelScope.launch { panduRepo.toggleReminder(reminder) }
    }

    fun deleteReminder(id: Long) {
        viewModelScope.launch { panduRepo.deleteReminder(id) }
    }

    fun clearChat() {
        viewModelScope.launch { panduRepo.clearChat() }
    }

    fun stopScreenVision() {
        ScreenVisionService.stop(app)
    }

    fun openAccessibilitySettings() {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        app.startActivity(intent)
    }

    private suspend fun decodeUriToJpeg(uri: Uri): ByteArray? = withContext(Dispatchers.IO) {
        runCatching {
            app.contentResolver.openInputStream(uri)?.use { stream ->
                val bmp = BitmapFactory.decodeStream(stream) ?: return@use null
                val scaled = Bitmap.createScaledBitmap(
                    bmp,
                    bmp.width.coerceAtMost(720),
                    (bmp.height * (bmp.width.coerceAtMost(720).toFloat() / bmp.width.coerceAtLeast(1))).toInt().coerceAtLeast(1),
                    true
                )
                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, 70, out)
                if (scaled !== bmp) bmp.recycle()
                bmp.recycle()
                out.toByteArray()
            }
        }.getOrNull()
    }

    override fun onCleared() {
        super.onCleared()
        wakeWordManager.stopAll()
    }
}
