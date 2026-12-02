package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AiProvider
import com.example.ai.ProviderDotState
import com.example.data.local.PanduSettings
import com.example.data.local.VoiceFallbackMode
import com.example.data.local.VoicePersona
import com.example.data.local.WakeWordPreset
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.RedstoneRed

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: PanduSettings,
    providerStatus: Map<AiProvider, ProviderDotState>,
    isFloatingGranted: Boolean,
    isFloatingRunning: Boolean,
    onRequestOverlayOrToggle: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onSaveAssistantName: (String) -> Unit,
    onSaveUserName: (String) -> Unit,
    onSetDarkMode: (Boolean) -> Unit,
    onSetWakeWordEnabled: (Boolean) -> Unit,
    onSetWakeWordConfig: (WakeWordPreset, String) -> Unit,
    onSaveApiKeys: (String, String, String, String, String) -> Unit,
    onRefreshElevenQuota: () -> Unit,
    onUpdateVoiceSettings: (VoiceFallbackMode, VoicePersona, Float, Float) -> Unit
) {
    var assistantNameDraft by remember(settings.assistantName) { mutableStateOf(settings.assistantName) }
    var userNameDraft by remember(settings.userName) { mutableStateOf(settings.userName) }
    var customWakeDraft by remember(settings.customWakeWord) { mutableStateOf(settings.customWakeWord) }

    var geminiKey by remember(settings.geminiKey) { mutableStateOf(settings.geminiKey) }
    var groqKey by remember(settings.groqKey) { mutableStateOf(settings.groqKey) }
    var openRouterKey by remember(settings.openRouterKey) { mutableStateOf(settings.openRouterKey) }
    var huggingFaceKey by remember(settings.huggingFaceKey) { mutableStateOf(settings.huggingFaceKey) }
    var elevenLabsKey by remember(settings.elevenLabsKey) { mutableStateOf(settings.elevenLabsKey) }

    var stabilityDraft by remember(settings.voiceStability) { mutableFloatStateOf(settings.voiceStability) }
    var styleDraft by remember(settings.voiceStyle) { mutableFloatStateOf(settings.voiceStyle) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Floating Steve & System Permissions
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Floating Steve & Phone Control", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onRequestOverlayOrToggle,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_allow_floating_btn")
                    ) {
                        Text(
                            when {
                                !isFloatingGranted -> "Allow Floating"
                                isFloatingRunning -> "Stop Floating Steve"
                                else -> "Start Floating Steve"
                            }
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenAccessibilitySettings,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Accessibility Scroll")
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Dark Mode (Minecraft Night)")
                    Switch(
                        checked = settings.darkMode,
                        onCheckedChange = onSetDarkMode
                    )
                }
            }
        }

        // 2. Assistant Ka Naam Badlo
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Assistant Ka Naam Badlo", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Pandu", "Jarvis", "Babu", "Chhotu", "Boss").forEach { preset ->
                        FilterChip(
                            selected = assistantNameDraft.equals(preset, ignoreCase = true),
                            onClick = {
                                assistantNameDraft = preset
                                onSaveAssistantName(preset)
                            },
                            label = { Text(preset) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = assistantNameDraft,
                        onValueChange = { assistantNameDraft = it },
                        label = { Text("Custom Assistant Name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = { onSaveAssistantName(assistantNameDraft) }) {
                        Text("Save")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = userNameDraft,
                        onValueChange = { userNameDraft = it },
                        label = { Text("Aapka Naam (Memory)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = { onSaveUserName(userNameDraft) }) {
                        Text("Save")
                    }
                }
            }
        }

        // 3. Wake Word Settings
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Wake Word (Always Listening)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Switch(
                        checked = settings.wakeWordEnabled,
                        onCheckedChange = onSetWakeWordEnabled
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    WakeWordPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = settings.wakeWordPreset == preset,
                            onClick = { onSetWakeWordConfig(preset, customWakeDraft) },
                            label = { Text(preset.label) }
                        )
                    }
                }
                if (settings.wakeWordPreset == WakeWordPreset.CUSTOM) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = customWakeDraft,
                            onValueChange = { customWakeDraft = it },
                            label = { Text("Custom Wake Word Likho") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = { onSetWakeWordConfig(WakeWordPreset.CUSTOM, customWakeDraft) }) {
                            Text("Set")
                        }
                    }
                }
            }
        }

        // 4. Multi-Model AI Router (4 API Key Boxes + Status Dots)
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Smart AI Multi-Model Router (4 Keys)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "Auto Switch Order: 1. Gemini -> 2. Groq -> 3. OpenRouter -> 4. HuggingFace",
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                ApiKeyBox(
                    label = "1. Gemini API Key (Gemini 2.0 Flash)",
                    value = geminiKey,
                    status = providerStatus[AiProvider.GEMINI] ?: ProviderDotState.NO_KEY,
                    onValueChange = { geminiKey = it }
                )
                ApiKeyBox(
                    label = "2. Groq API Key (Llama 3.1 8B Free)",
                    value = groqKey,
                    status = providerStatus[AiProvider.GROQ] ?: ProviderDotState.NO_KEY,
                    onValueChange = { groqKey = it }
                )
                ApiKeyBox(
                    label = "3. OpenRouter API Key (Free Llama/Mistral)",
                    value = openRouterKey,
                    status = providerStatus[AiProvider.OPENROUTER] ?: ProviderDotState.NO_KEY,
                    onValueChange = { openRouterKey = it }
                )
                ApiKeyBox(
                    label = "4. HuggingFace API Key (Mistral/Phi-3)",
                    value = huggingFaceKey,
                    status = providerStatus[AiProvider.HUGGINGFACE] ?: ProviderDotState.NO_KEY,
                    onValueChange = { huggingFaceKey = it }
                )
            }
        }

        // 5. Voice Engine + ElevenLabs Token Manager
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Voice Engine & Token Manager", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                ApiKeyBox(
                    label = "ElevenLabs API Key (Human Voice)",
                    value = elevenLabsKey,
                    status = if (elevenLabsKey.isNotBlank()) ProviderDotState.READY else ProviderDotState.NO_KEY,
                    onValueChange = { elevenLabsKey = it }
                )

                val pct = settings.elevenLabsPercentRemaining()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ElevenLabs Token Kitna Bacha - ${settings.elevenLabsRemaining}/${settings.elevenLabsLimit}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (pct < 0.10f) RedstoneRed else MaterialTheme.colorScheme.onSurface
                    )
                    OutlinedButton(onClick = onRefreshElevenQuota) {
                        Text("Check", fontSize = 11.sp)
                    }
                }
                LinearProgressIndicator(
                    progress = { pct },
                    color = if (pct < 0.10f) RedstoneRed else EmeraldGreen,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
                if (pct < 0.10f) {
                    Text(
                        text = "Warning: 10% se kam token bache hain, Pandu Edge TTS pe switch kar lega!",
                        fontSize = 11.sp,
                        color = GoldAccent
                    )
                }

                Text("Voice Mode:", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    VoiceFallbackMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.voiceFallbackMode == mode,
                            onClick = { onUpdateVoiceSettings(mode, settings.voicePersona, stabilityDraft, styleDraft) },
                            label = { Text(mode.label, fontSize = 11.sp) }
                        )
                    }
                }

                Text("Voice Character:", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VoicePersona.entries.forEach { persona ->
                        FilterChip(
                            selected = settings.voicePersona == persona,
                            onClick = { onUpdateVoiceSettings(settings.voiceFallbackMode, persona, stabilityDraft, styleDraft) },
                            label = { Text(persona.label) }
                        )
                    }
                }

                Text("Stability: ${String.format("%.2f", stabilityDraft)}", fontSize = 12.sp)
                Slider(
                    value = stabilityDraft,
                    onValueChange = { stabilityDraft = it },
                    onValueChangeFinished = {
                        onUpdateVoiceSettings(settings.voiceFallbackMode, settings.voicePersona, stabilityDraft, styleDraft)
                    },
                    valueRange = 0f..1f
                )

                Text("Style / Emotion: ${String.format("%.2f", styleDraft)}", fontSize = 12.sp)
                Slider(
                    value = styleDraft,
                    onValueChange = { styleDraft = it },
                    onValueChangeFinished = {
                        onUpdateVoiceSettings(settings.voiceFallbackMode, settings.voicePersona, stabilityDraft, styleDraft)
                    },
                    valueRange = 0f..1f
                )

                Button(
                    onClick = {
                        onSaveApiKeys(geminiKey, groqKey, openRouterKey, huggingFaceKey, elevenLabsKey)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_all_keys_button")
                ) {
                    Text("Save All API Keys")
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun ApiKeyBox(
    label: String,
    value: String,
    status: ProviderDotState,
    onValueChange: (String) -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    val dotColor = when (status) {
        ProviderDotState.READY -> EmeraldGreen
        ProviderDotState.BUSY -> RedstoneRed
        ProviderDotState.NO_KEY -> Color.Gray.copy(alpha = 0.6f)
    }
    val statusText = when (status) {
        ProviderDotState.READY -> "Chal raha"
        ProviderDotState.BUSY -> "Busy"
        ProviderDotState.NO_KEY -> "No Key"
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(Modifier.width(6.dp))
            Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text(statusText, fontSize = 11.sp, color = dotColor, fontWeight = FontWeight.Bold)
        }
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { visible = !visible }) {
                    Icon(
                        imageVector = if (visible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = "Toggle key visibility"
                    )
                }
            },
            placeholder = { Text("Paste key here...") },
            modifier = Modifier.fillMaxWidth()
        )
    }
}
