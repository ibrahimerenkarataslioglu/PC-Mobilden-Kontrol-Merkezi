package com.kontrol.panel.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// ---- Modern koyu palet (cam görünümlü, düşük parlaklık - AMLED/LCD dostu)
val Bg = Color(0xFF070A10)
val BgSoft = Color(0xFF0B1018)
val Surface1 = Color(0xFF0F151E)
val Surface2 = Color(0xFF151D29)
val Stroke = Color(0xFF212C3B)
val Accent = Color(0xFF22D3EE)      // cyan
val Accent2 = Color(0xFFA78BFA)     // violet
val Good = Color(0xFF34D399)
val Warn = Color(0xFFFBBF24)
val Bad = Color(0xFFF87171)
val Pink = Color(0xFFF472B6)
val TextPrimary = Color(0xFFE9EFF7)
val TextSecondary = Color(0xFF8B99AC)

private val Scheme = darkColorScheme(
    primary = Accent,
    onPrimary = Color(0xFF04212A),
    secondary = Accent2,
    onSecondary = Color(0xFF1B1236),
    background = Bg,
    onBackground = TextPrimary,
    surface = Surface1,
    onSurface = TextPrimary,
    surfaceVariant = Surface2,
    onSurfaceVariant = TextSecondary,
    outline = Stroke,
    error = Bad,
    onError = Color(0xFF2B0A0A)
)

@Composable
fun KontrolTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, typography = KontrolTypography, content = content)
}
