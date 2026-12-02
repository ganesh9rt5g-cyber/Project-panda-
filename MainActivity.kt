package com.example

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.service.FloatingAction
import com.example.service.FloatingSteveService
import com.example.service.ScreenVisionService
import com.example.ui.AppToolRoute
import com.example.ui.MainTab
import com.example.ui.PanduViewModel
import com.example.ui.components.MinecraftWorldBackground
import com.example.ui.components.PanduTopBar
import com.example.ui.screens.AppsHubScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VoiceAgentScreen
import com.example.ui.theme.PanduMobileTheme
import com.example.voice.ListeningMode

class MainActivity : ComponentActivity() {

    private val viewModel: PanduViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntentAction(intent)
        setContent {
            PanduMobileApp(viewModel = viewModel)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntentAction(intent)
    }

    private fun handleIntentAction(intent: Intent?) {
        val actionName = intent?.getStringExtra(FloatingSteveService.EXTRA_FLOATING_ACTION) ?: return
        when (runCatching { FloatingAction.valueOf(actionName) }.getOrNull()) {
            FloatingAction.OPEN_CHAT -> viewModel.selectTab(MainTab.CHAT)
            FloatingAction.START_VOICE -> {
                viewModel.selectTab(MainTab.BOLO)
                viewModel.startVoiceCommandNow()
            }
            FloatingAction.OPEN_APPS -> viewModel.openAppTool(AppToolRoute.HUB)
            null -> Unit
        }
    }
}

@Composable
fun PanduMobileApp(viewModel: PanduViewModel) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val appToolRoute by viewModel.appToolRoute.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val memoryFacts by viewModel.memoryFacts.collectAsStateWithLifecycle()
    val workspaceFiles by viewModel.workspaceFiles.collectAsStateWithLifecycle()
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    val providerStatus by viewModel.providerStatus.collectAsStateWithLifecycle()
    val listeningMode by viewModel.listeningMode.collectAsStateWithLifecycle()
    val partialSpeech by viewModel.partialSpeech.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.isSpeaking.collectAsStateWithLifecycle()
    val activeVoiceTier by viewModel.activeVoiceTier.collectAsStateWithLifecycle()
    val agentPhase by viewModel.agentPhase.collectAsStateWithLifecycle()
    val agentStatusText by viewModel.agentStatusText.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val isFloatingRunning by viewModel.isFloatingRunning.collectAsStateWithLifecycle()
    val isVisionActive by viewModel.isVisionActive.collectAsStateWithLifecycle()
    val selectedEditorFileId by viewModel.selectedEditorFileId.collectAsStateWithLifecycle()
    val pendingAttachmentUri by viewModel.pendingAttachmentUri.collectAsStateWithLifecycle()

    var isOverlayGranted by remember { mutableStateOf(Settings.canDrawOverlays(context)) }

    val overlayLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        isOverlayGranted = Settings.canDrawOverlays(context)
        viewModel.handleOverlayPermissionReturned()
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.startVoiceCommandNow()
        } else {
            Toast.makeText(context, "Mic permission chahiye bolne ke liye bhai!", Toast.LENGTH_SHORT).show()
        }
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    val screenVisionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val data = result.data
        if (result.resultCode == Activity.RESULT_OK && data != null) {
            ScreenVisionService.start(context, result.resultCode, data)
            Toast.makeText(context, "Screen Vision ON! Har 2s me screen dekhunga.", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "Screen Vision cancel hua.", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        isOverlayGranted = Settings.canDrawOverlays(context)
    }

    fun requestOrStartVoice() {
        val hasMic = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasMic) {
            viewModel.startVoiceCommandNow()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun requestOrToggleFloating() {
        isOverlayGranted = Settings.canDrawOverlays(context)
        if (!isOverlayGranted) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${context.packageName}")
            )
            overlayLauncher.launch(intent)
        } else {
            viewModel.toggleFloatingSteve(!isFloatingRunning)
        }
    }

    fun toggleScreenVision() {
        if (isVisionActive) {
            viewModel.stopScreenVision()
        } else {
            val mpm = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            screenVisionLauncher.launch(mpm.createScreenCaptureIntent())
        }
    }

    PanduMobileTheme(darkTheme = settings.darkMode) {
        MinecraftWorldBackground(darkMode = settings.darkMode) {
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.navigationBars,
                topBar = {
                    PanduTopBar(
                        assistantName = settings.assistantName,
                        darkMode = settings.darkMode,
                        providerStatus = providerStatus,
                        isListening = listeningMode != ListeningMode.SLEEP_OFF,
                        isFloatingGranted = isOverlayGranted,
                        isFloatingRunning = isFloatingRunning,
                        onToggleFloating = { requestOrToggleFloating() },
                        onToggleDarkMode = { viewModel.setDarkMode(!settings.darkMode) }
                    )
                },
                bottomBar = {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                        tonalElevation = 6.dp
                    ) {
                        NavigationBarItem(
                            selected = selectedTab == MainTab.BOLO,
                            onClick = { viewModel.selectTab(MainTab.BOLO) },
                            icon = { Icon(Icons.Default.Mic, contentDescription = "Bolo") },
                            label = { Text("Bolo") },
                            modifier = Modifier.testTag("nav_bolo")
                        )
                        NavigationBarItem(
                            selected = selectedTab == MainTab.CHAT,
                            onClick = { viewModel.selectTab(MainTab.CHAT) },
                            icon = { Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = "Chat") },
                            label = { Text("Chat") },
                            modifier = Modifier.testTag("nav_chat")
                        )
                        NavigationBarItem(
                            selected = selectedTab == MainTab.APPS,
                            onClick = { viewModel.openAppTool(AppToolRoute.HUB) },
                            icon = { Icon(Icons.Default.Apps, contentDescription = "Apps") },
                            label = { Text("Apps") },
                            modifier = Modifier.testTag("nav_apps")
                        )
                        NavigationBarItem(
                            selected = selectedTab == MainTab.SETTING,
                            onClick = { viewModel.selectTab(MainTab.SETTING) },
                            icon = { Icon(Icons.Default.Settings, contentDescription = "Setting") },
                            label = { Text("Setting") },
                            modifier = Modifier.testTag("nav_setting")
                        )
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    when (selectedTab) {
                        MainTab.BOLO -> VoiceAgentScreen(
                            settings = settings,
                            listeningMode = listeningMode,
                            partialSpeech = partialSpeech,
                            isSpeaking = isSpeaking,
                            activeVoiceTier = activeVoiceTier,
                            agentPhase = agentPhase,
                            agentStatusText = agentStatusText,
                            isVisionActive = isVisionActive,
                            onMicTap = { requestOrStartVoice() },
                            onStopVoice = { viewModel.stopVoiceListening() },
                            onToggleWakeWord = { enabled ->
                                val hasMic = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (enabled && !hasMic) {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                                viewModel.setWakeWordEnabled(enabled)
                            },
                            onToggleVision = { toggleScreenVision() },
                            onQuickPrompt = { prompt ->
                                viewModel.sendUserCommand(prompt)
                                viewModel.selectTab(MainTab.CHAT)
                            }
                        )
                        MainTab.CHAT -> ChatScreen(
                            assistantName = settings.assistantName,
                            messages = messages,
                            isBusy = isBusy,
                            agentStatusText = agentStatusText,
                            pendingAttachmentUri = pendingAttachmentUri,
                            onSetAttachment = { viewModel.setPendingAttachment(it) },
                            onSendMessage = { viewModel.sendUserCommand(it) },
                            onMicClick = { requestOrStartVoice() },
                            onSpeakMessage = { text, emo -> viewModel.speakMessage(text, emo) },
                            onOpenCodeStudio = { viewModel.openAppTool(AppToolRoute.CODE_EDITOR) },
                            onClearChat = { viewModel.clearChat() }
                        )
                        MainTab.APPS -> AppsHubScreen(
                            route = appToolRoute,
                            workspaceFiles = workspaceFiles,
                            selectedEditorFileId = selectedEditorFileId,
                            memoryFacts = memoryFacts,
                            reminders = reminders,
                            isVisionActive = isVisionActive,
                            onNavigateRoute = { viewModel.openAppTool(it) },
                            onSaveWorkspaceFile = { n, l, c -> viewModel.saveWorkspaceFile(n, l, c) },
                            onDeleteWorkspaceFile = { viewModel.deleteWorkspaceFile(it) },
                            onSelectEditorFile = { viewModel.selectEditorFile(it) },
                            onAddMemory = { k, v -> viewModel.addNoteOrMemory(k, v) },
                            onDeleteMemory = { viewModel.deleteMemoryFact(it) },
                            onAddReminder = { t, l -> viewModel.addReminder(t, l) },
                            onToggleReminder = { viewModel.toggleReminder(it) },
                            onDeleteReminder = { viewModel.deleteReminder(it) },
                            onGenerateViaAgent = { prompt ->
                                viewModel.sendUserCommand(prompt)
                                viewModel.selectTab(MainTab.CHAT)
                            },
                            onToggleVision = { toggleScreenVision() }
                        )
                        MainTab.SETTING -> SettingsScreen(
                            settings = settings,
                            providerStatus = providerStatus,
                            isFloatingGranted = isOverlayGranted,
                            isFloatingRunning = isFloatingRunning,
                            onRequestOverlayOrToggle = { requestOrToggleFloating() },
                            onOpenAccessibilitySettings = { viewModel.openAccessibilitySettings() },
                            onSaveAssistantName = { viewModel.updateAssistantName(it) },
                            onSaveUserName = { viewModel.updateUserName(it) },
                            onSetDarkMode = { viewModel.setDarkMode(it) },
                            onSetWakeWordEnabled = { enabled ->
                                val hasMic = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (enabled && !hasMic) {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                                viewModel.setWakeWordEnabled(enabled)
                            },
                            onSetWakeWordConfig = { preset, custom -> viewModel.setWakeWordConfig(preset, custom) },
                            onSaveApiKeys = { g, q, o, h, e -> viewModel.saveApiKeys(g, q, o, h, e) },
                            onRefreshElevenQuota = { viewModel.refreshElevenLabsQuota() },
                            onUpdateVoiceSettings = { m, p, st, sy -> viewModel.updateVoiceSettings(m, p, st, sy) }
                        )
                    }
                }
            }
        }
    }
}
