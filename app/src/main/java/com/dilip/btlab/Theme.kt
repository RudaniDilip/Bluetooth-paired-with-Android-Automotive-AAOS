package com.dilip.btlab

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object BtColors {
    val Cobalt = Color(0xFF0A5CE6)
    val CobaltBright = Color(0xFF4B91FF)
    val Cyan = Color(0xFF38BDF8)
    val CyanDark = Color(0xFF0284C7)
    val NavyDeep = Color(0xFF0A1628)
    val NavyMid = Color(0xFF0E3470)

    val Emerald = Color(0xFF10B981)
    val Amber = Color(0xFFF59E0B)
    val Rose = Color(0xFFEF4444)
    val Slate = Color(0xFF64748B)
    val Violet = Color(0xFF8B5CF6)
}

private val LightColors = lightColorScheme(
    primary = BtColors.Cobalt,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE8FF),
    onPrimaryContainer = Color(0xFF082D6E),
    secondary = BtColors.CyanDark,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF0C4A6E),
    background = Color(0xFFF3F6FB),
    onBackground = Color(0xFF0F172A),
    surface = Color.White,
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE7EEF7),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE2E8F0),
)

private val DarkColors = darkColorScheme(
    primary = BtColors.CobaltBright,
    onPrimary = Color(0xFF041C42),
    primaryContainer = Color(0xFF123266),
    onPrimaryContainer = Color(0xFFD6E6FF),
    secondary = BtColors.Cyan,
    onSecondary = Color(0xFF06253A),
    secondaryContainer = Color(0xFF0E3A54),
    onSecondaryContainer = Color(0xFFBAE6FD),
    background = Color(0xFF0A1220),
    onBackground = Color(0xFFE6EDF7),
    surface = Color(0xFF111C30),
    onSurface = Color(0xFFE6EDF7),
    surfaceVariant = Color(0xFF1A2942),
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF334155),
    outlineVariant = Color(0xFF1E2D45),
)

@Composable
fun BtLabTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
