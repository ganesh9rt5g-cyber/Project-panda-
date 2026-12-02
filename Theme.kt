package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val PanduLightColorScheme = lightColorScheme(
    primary = SteveCyanDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6F4FF),
    onPrimaryContainer = Color(0xFF003549),
    secondary = GrassTop,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD9F7CC),
    onSecondaryContainer = Color(0xFF113806),
    tertiary = GoldAccent,
    onTertiary = InkDark,
    background = SkyDayTop,
    onBackground = InkDark,
    surface = Color(0xF5FFFFFF),
    onSurface = InkDark,
    surfaceVariant = Color(0xFFE7F3FA),
    onSurfaceVariant = InkMuted,
    outline = StoneBorder,
    error = RedstoneRed,
    onError = Color.White
)

private val PanduDarkColorScheme = darkColorScheme(
    primary = SteveCyan,
    onPrimary = Color(0xFF002533),
    primaryContainer = Color(0xFF004C66),
    onPrimaryContainer = Color(0xFFD6F4FF),
    secondary = EmeraldGreen,
    onSecondary = Color(0xFF032D16),
    secondaryContainer = Color(0xFF1A4B2B),
    onSecondaryContainer = Color(0xFFC8F7D6),
    tertiary = GoldAccent,
    onTertiary = InkDark,
    background = SkyNightTop,
    onBackground = InkLight,
    surface = ObsidianSurface,
    onSurface = InkLight,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = InkLightMuted,
    outline = ObsidianBorder,
    error = Color(0xFFFF6B78),
    onError = Color(0xFF3A0008)
)

private val BlockyShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(18.dp)
)

@Composable
fun PanduMobileTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) PanduDarkColorScheme else PanduLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = BlockyShapes,
        content = content
    )
}
