package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ai.AgentPhase
import com.example.data.local.PanduSettings
import com.example.ui.components.AnimatedSteveAvatar
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.RedstoneRed
import com.example.ui.theme.SteveCyan
import com.example.voice.ListeningMode

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VoiceAgentScreen(
    settings: PanduSettings,
    listeningMode: ListeningMode,
    partialSpeech: String,
    isSpeaking: Boolean,
    activeVoiceTier: String,
    agentPhase: AgentPhase,
    agentStatusText: String,
    isVisionActive: Boolean,
    onMicTap: () -> Unit,
    onStopVoice: () -> Unit,
    onToggleWakeWord: (Boolean) -> Unit,
    onToggleVision: () -> Unit,
    onQuickPrompt: (String) -> Unit
) {
    val isListening = listeningMode != ListeningMode.SLEEP_OFF
    val infinite = rememberInfiniteTransition(label = "micPulse")
    val pulseScale by infinite.animateFloat(
        initialValue = 1f,
        targetValue = if (listeningMode == ListeningMode.ACTIVE_COMMAND) 1.12f else 1.02f,
        animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
        label = "pulse"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Hero Minecraft World Stage + Interactive Steve
        Card(
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_pandu_world_banner_1796188089771),
                    contentDescription = "Minecraft World Stage",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.15f), Color.Black.copy(alpha = 0.62f))
                            )
                        )
                )

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${settings.assistantName} Autonomous",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (partialSpeech.isNotEmpty()) "\"$partialSpeech\"" else agentStatusText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFEAF6FF),
                            maxLines = 3
                        )
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            color = Color.Black.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "Voice: $activeVoiceTier",
                                color = GoldAccent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    AnimatedSteveAvatar(
                        isSpeaking = isSpeaking,
                        isGlowing = listeningMode == ListeningMode.ACTIVE_COMMAND || settings.wakeWordEnabled,
                        isListening = isListening,
                        modifier = Modifier
                            .size(width = 86.dp, height = 134.dp)
                            .testTag("hero_steve_avatar")
                    )
                }
            }
        }

        // Autonomous Agent Loop Stepper: SOCHO -> DEKHO -> KARO -> CHECK KARO
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "AUTONOMOUS TASK LOOP",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(8.dp))
                val phases = listOf(
                    AgentPhase.SOCHO,
                    AgentPhase.DEKHO,
                    AgentPhase.KARO,
                    AgentPhase.CHECK_KARO,
                    AgentPhase.DONE
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    phases.forEach { phase ->
                        val active = agentPhase == phase
                        val passed = agentPhase.ordinal >= phase.ordinal && agentPhase != AgentPhase.IDLE
                        val bg = when {
                            active -> EmeraldGreen
                            passed -> SteveCyan
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                        val fg = if (active || passed) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(bg)
                                .padding(vertical = 6.dp, horizontal = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = phase.label.replace(" HO GAYA BHAI!", "DONE"),
                                color = fg,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Wake Word & Vision Mode Quick Switches
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = settings.wakeWordEnabled,
                onClick = { onToggleWakeWord(!settings.wakeWordEnabled) },
                label = {
                    Text(
                        if (settings.wakeWordEnabled) "Wake: ${settings.activeWakePhrases().first()}" else "Wake Word OFF",
                        fontSize = 12.sp
                    )
                },
                leadingIcon = {
                    Icon(Icons.Default.Hearing, contentDescription = "Wake Word", modifier = Modifier.size(16.dp))
                },
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("wake_word_chip")
            )
            FilterChip(
                selected = isVisionActive,
                onClick = onToggleVision,
                label = {
                    Text(if (isVisionActive) "Vision 2s ON" else "Screen Vision", fontSize = 12.sp)
                },
                leadingIcon = {
                    Icon(Icons.Default.Visibility, contentDescription = "Screen Vision", modifier = Modifier.size(16.dp))
                },
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("vision_mode_chip")
            )
        }

        // Big Round Mic Button (Bolo)
        Spacer(Modifier.height(4.dp))
        Box(contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size(104.dp)
                    .scale(pulseScale)
                    .clip(CircleShape)
                    .background(
                        if (listeningMode == ListeningMode.ACTIVE_COMMAND) RedstoneRed.copy(alpha = 0.25f)
                        else EmeraldGreen.copy(alpha = 0.22f)
                    )
            )
            Surface(
                shape = CircleShape,
                color = if (listeningMode == ListeningMode.ACTIVE_COMMAND) RedstoneRed else EmeraldGreen,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .size(84.dp)
                    .border(3.dp, Color.White, CircleShape)
                    .clickable {
                        if (listeningMode == ListeningMode.ACTIVE_COMMAND) onStopVoice() else onMicTap()
                    }
                    .testTag("big_mic_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (listeningMode == ListeningMode.ACTIVE_COMMAND) Icons.Default.Stop else Icons.Default.Mic,
                        contentDescription = "Bolo Mic Button",
                        tint = Color.White,
                        modifier = Modifier.size(38.dp)
                    )
                }
            }
        }
        Text(
            text = when (listeningMode) {
                ListeningMode.ACTIVE_COMMAND -> "Sun raha hu bhai... Bolo! (10s auto-sleep)"
                ListeningMode.WAKE_WORD_WATCH -> "Always Listening: Bolo '${settings.activeWakePhrases().first()}'"
                ListeningMode.SLEEP_OFF -> "Bolo button dabao (Hindi + Hinglish)"
            },
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        // Quick Voice Command Suggestions
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                "Mere liye website bana de",
                "Python code likh ke file bana de",
                "Time kya hai",
                "YouTube Short script banao",
                "WhatsApp kholo"
            ).forEach { sample ->
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .clickable { onQuickPrompt(sample) }
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                ) {
                    Text(
                        text = sample,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}
