package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AiProvider
import com.example.ai.ProviderDotState
import com.example.ui.theme.DirtBrown
import com.example.ui.theme.DirtDark
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GrassEdge
import com.example.ui.theme.GrassTop
import com.example.ui.theme.NightDirt
import com.example.ui.theme.NightGrassTop
import com.example.ui.theme.RedstoneRed
import com.example.ui.theme.SkyDayBottom
import com.example.ui.theme.SkyDayTop
import com.example.ui.theme.SkyNightBottom
import com.example.ui.theme.SkyNightTop
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun MinecraftWorldBackground(
    darkMode: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "sky")
    val cloudOffset by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(26000, easing = LinearEasing), RepeatMode.Restart),
        label = "clouds"
    )

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val skyBrush = if (darkMode) {
                Brush.verticalGradient(listOf(SkyNightTop, SkyNightBottom))
            } else {
                Brush.verticalGradient(listOf(SkyDayTop, SkyDayBottom))
            }
            drawRect(brush = skyBrush)

            if (darkMode) {
                // Pixel Stars + Moon
                val starColor = Color(0xFFEAF2FF)
                val starPositions = listOf(
                    0.12f to 0.08f, 0.28f to 0.14f, 0.45f to 0.06f,
                    0.67f to 0.12f, 0.85f to 0.09f, 0.22f to 0.24f,
                    0.56f to 0.21f, 0.78f to 0.25f
                )
                starPositions.forEach { (rx, ry) ->
                    drawRect(
                        color = starColor.copy(alpha = 0.85f),
                        topLeft = Offset(size.width * rx, size.height * ry),
                        size = Size(5.dp.toPx(), 5.dp.toPx())
                    )
                }
                drawRect(
                    color = Color(0xFFF6F2D4),
                    topLeft = Offset(size.width * 0.80f, size.height * 0.07f),
                    size = Size(34.dp.toPx(), 34.dp.toPx())
                )
            } else {
                // Voxel Sun + Drifting Pixel Clouds
                drawRect(
                    color = GoldAccent,
                    topLeft = Offset(size.width * 0.78f, size.height * 0.06f),
                    size = Size(38.dp.toPx(), 38.dp.toPx())
                )
                val shift = cloudOffset * (size.width + 140.dp.toPx())
                val cloudColor = Color.White.copy(alpha = 0.85f)
                val cx1 = (shift - 120.dp.toPx()) % (size.width + 140.dp.toPx())
                val cx2 = (shift + size.width * 0.48f) % (size.width + 140.dp.toPx()) - 100.dp.toPx()
                drawRect(cloudColor, Offset(cx1, size.height * 0.10f), Size(76.dp.toPx(), 18.dp.toPx()))
                drawRect(cloudColor, Offset(cx1 + 14.dp.toPx(), size.height * 0.10f - 10.dp.toPx()), Size(44.dp.toPx(), 12.dp.toPx()))
                drawRect(cloudColor, Offset(cx2, size.height * 0.17f), Size(64.dp.toPx(), 16.dp.toPx()))
            }

            // Bottom Minecraft Grass + Dirt Ground
            val groundHeight = 96.dp.toPx()
            val groundTop = size.height - groundHeight
            val grassCol = if (darkMode) NightGrassTop else GrassTop
            val grassEdgeCol = if (darkMode) Color(0xFF1E4C19) else GrassEdge
            val dirtCol = if (darkMode) NightDirt else DirtBrown
            val dirtSub = if (darkMode) Color(0xFF2B1C10) else DirtDark

            drawRect(dirtCol, Offset(0f, groundTop + 18.dp.toPx()), Size(size.width, groundHeight))
            drawRect(grassCol, Offset(0f, groundTop), Size(size.width, 18.dp.toPx()))
            drawRect(grassEdgeCol, Offset(0f, groundTop + 15.dp.toPx()), Size(size.width, 4.dp.toPx()))

            // Pixel dirt speckles
            val block = 16.dp.toPx()
            var x = 0f
            var idx = 0
            while (x < size.width) {
                if (idx % 2 == 0) {
                    drawRect(dirtSub, Offset(x, groundTop + 28.dp.toPx()), Size(10.dp.toPx(), 10.dp.toPx()))
                } else {
                    drawRect(dirtSub, Offset(x + 6.dp.toPx(), groundTop + 48.dp.toPx()), Size(12.dp.toPx(), 10.dp.toPx()))
                }
                x += block * 1.4f
                idx++
            }
        }
        content()
    }
}

@Composable
fun AnimatedSteveAvatar(
    isSpeaking: Boolean,
    isGlowing: Boolean,
    isListening: Boolean,
    modifier: Modifier = Modifier,
    onTapJump: () -> Unit = {}
) {
    var jumpTrigger by remember { mutableStateOf(0) }
    val jumpOffset by animateFloatAsState(
        targetValue = if (jumpTrigger % 2 == 1) -22f else 0f,
        animationSpec = spring(dampingRatio = 0.4f, stiffness = 420f),
        finishedListener = {
            if (jumpTrigger % 2 == 1) jumpTrigger++
        },
        label = "steveJump"
    )

    val infinite = rememberInfiniteTransition(label = "steveAnim")
    val tick by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 62.8318f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "tick"
    )

    Canvas(
        modifier = modifier
            .clickable {
                jumpTrigger++
                onTapJump()
            }
    ) {
        val w = size.width
        val h = size.height
        val swayX = sin(tick * 1.5f) * (w * 0.05f)
        val bobY = abs(sin(tick * 2.5f)) * (h * 0.025f)
        val yShift = jumpOffset.dp.toPx() - bobY

        val unit = (w * 0.72f) / 16f
        val startX = (w - unit * 16f) / 2f + swayX
        val startY = h * 0.14f + yShift

        if (isGlowing) {
            drawRoundRect(
                color = EmeraldGreen.copy(alpha = 0.85f),
                topLeft = Offset(startX - 4.dp.toPx(), startY - 4.dp.toPx()),
                size = Size(unit * 16f + 8.dp.toPx(), unit * 22f + 8.dp.toPx()),
                style = Stroke(width = 3.dp.toPx())
            )
        }

        val walk = sin(tick * 4f) * (unit * 1.1f)
        // Legs
        drawRect(Color(0xFF2B3A8C), Offset(startX + unit * 4f, startY + unit * 15f), Size(unit * 3.8f, unit * 6.5f + walk * 0.4f))
        drawRect(Color(0xFF222E73), Offset(startX + unit * 8.2f, startY + unit * 15f), Size(unit * 3.8f, unit * 6.5f - walk * 0.4f))

        // Arms
        drawRect(Color(0xFF00B4D8), Offset(startX + unit * 1.4f, startY + unit * 8.2f), Size(unit * 2.6f, unit * 3f))
        drawRect(Color(0xFF00B4D8), Offset(startX + unit * 12f, startY + unit * 8.2f), Size(unit * 2.6f, unit * 3f))
        drawRect(Color(0xFFD89C7A), Offset(startX + unit * 1.4f, startY + unit * 11.2f), Size(unit * 2.6f, unit * 3.6f - walk * 0.3f))
        drawRect(Color(0xFFD89C7A), Offset(startX + unit * 12f, startY + unit * 11.2f), Size(unit * 2.6f, unit * 3.6f + walk * 0.3f))

        // Torso (Cyan shirt)
        drawRect(Color(0xFF00B4D8), Offset(startX + unit * 4f, startY + unit * 8.2f), Size(unit * 8f, unit * 7f))

        // Head
        val headL = startX + unit * 3.5f
        val headT = startY
        val headW = unit * 9f
        val headH = unit * 8.2f
        drawRect(Color(0xFFD89C7A), Offset(headL, headT), Size(headW, headH))
        // Brown hair
        drawRect(Color(0xFF4A2E1B), Offset(headL, headT), Size(headW, unit * 2.4f))
        drawRect(Color(0xFF4A2E1B), Offset(headL, headT + unit * 2.2f), Size(unit * 1.2f, unit * 1.4f))
        drawRect(Color(0xFF4A2E1B), Offset(headL + headW - unit * 1.2f, headT + unit * 2.2f), Size(unit * 1.2f, unit * 1.4f))

        // Eyes + Blink
        val isBlink = ((tick * 10f) % 60f) > 56f
        val eyeY = headT + unit * 4.2f
        if (isBlink) {
            drawRect(Color(0xFF4A2E1B), Offset(headL + unit * 1.4f, eyeY + unit * 0.4f), Size(unit * 2.0f, unit * 0.5f))
            drawRect(Color(0xFF4A2E1B), Offset(headL + headW - unit * 3.4f, eyeY + unit * 0.4f), Size(unit * 2.0f, unit * 0.5f))
        } else {
            drawRect(Color.White, Offset(headL + unit * 1.4f, eyeY), Size(unit * 1.1f, unit * 1.1f))
            drawRect(Color.White, Offset(headL + headW - unit * 2.5f, eyeY), Size(unit * 1.1f, unit * 1.1f))
            drawRect(Color(0xFF3B4CCA), Offset(headL + unit * 2.4f, eyeY), Size(unit * 1.1f, unit * 1.1f))
            drawRect(Color(0xFF3B4CCA), Offset(headL + headW - unit * 3.5f, eyeY), Size(unit * 1.1f, unit * 1.1f))
        }

        // Mouth (moves while speaking)
        val mouthOpen = if (isSpeaking) abs(sin(tick * 12f)) * unit * 1.0f else 0f
        drawRect(
            Color(0xFF5C2D1B),
            Offset(headL + unit * 2.8f, headT + headH - unit * 1.6f),
            Size(headW - unit * 5.6f, unit * 0.9f + mouthOpen)
        )

        if (isListening) {
            drawCircle(
                color = RedstoneRed,
                radius = 5.dp.toPx(),
                center = Offset(w - 8.dp.toPx(), 10.dp.toPx())
            )
        }
    }
}

@Composable
fun PanduTopBar(
    assistantName: String,
    darkMode: Boolean,
    providerStatus: Map<AiProvider, ProviderDotState>,
    isListening: Boolean,
    isFloatingGranted: Boolean,
    isFloatingRunning: Boolean,
    onToggleFloating: () -> Unit,
    onToggleDarkMode: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        tonalElevation = 4.dp,
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF1E88E5))
                        .padding(2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedSteveAvatar(
                        isSpeaking = false,
                        isGlowing = isListening,
                        isListening = false,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Spacer(Modifier.width(8.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = assistantName.uppercase(),
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isListening) {
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = "Listening active",
                                tint = RedstoneRed,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    // 4 Model Status Dots (G, Q, O, H)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AiProvider.entries.forEach { provider ->
                            val state = providerStatus[provider] ?: ProviderDotState.NO_KEY
                            val dotColor = when (state) {
                                ProviderDotState.READY -> EmeraldGreen
                                ProviderDotState.BUSY -> RedstoneRed
                                ProviderDotState.NO_KEY -> Color.Gray.copy(alpha = 0.55f)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                )
                                Spacer(Modifier.width(2.dp))
                                Text(
                                    text = provider.shortCode,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                val pillColor = if (isFloatingGranted && isFloatingRunning) EmeraldGreen else MaterialTheme.colorScheme.primary
                Surface(
                    color = pillColor,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .testTag("allow_floating_button")
                        .clickable { onToggleFloating() }
                        .border(1.dp, Color.Black.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Layers,
                            contentDescription = "Floating Steve",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = when {
                                !isFloatingGranted -> "Allow Floating"
                                isFloatingRunning -> "Steve ON"
                                else -> "Start Steve"
                            },
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                IconButton(
                    onClick = onToggleDarkMode,
                    modifier = Modifier.testTag("dark_mode_toggle")
                ) {
                    Icon(
                        imageVector = if (darkMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                        contentDescription = "Toggle Dark Mode",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
