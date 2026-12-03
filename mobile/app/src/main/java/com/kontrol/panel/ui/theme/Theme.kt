package com.kontrol.panel.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.kontrol.panel.core.Prefs

/**
 * Uygulama paleti: açık ve koyu modda tüm ekranların kullandığı renkler.
 * LocalKontrolPalette üzerinden sağlanır; üst düzey renk erişimleri
 * (@Composable get) mevcut import'ları aynen korur.
 */
@Immutable
data class KontrolPalette(
    val bg: Color,
    val bgSoft: Color,
    val surface1: Color,
    val surface2: Color,
    val stroke: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val accent2: Color,
    val accent3: Color,
    val good: Color,
    val warn: Color,
    val bad: Color,
    val pink: Color,
)

/** Yoğun & modern koyu palet (derin lacivert-siyah zemin, düşük parlaklık). */
private val DarkPalette = KontrolPalette(
    bg = Color(0xFF070A10),
    bgSoft = Color(0xFF0A0E16),
    surface1 = Color(0xFF0E131C),
    surface2 = Color(0xFF141B26),
    stroke = Color(0xFF222D3D),
    textPrimary = Color(0xFFECF2FA),
    textSecondary = Color(0xFF8B99AC),
    accent = Color(0xFF22D3EE),      // cyan - birincil
    accent2 = Color(0xFFA78BFA),     // violet - ikincil
    accent3 = Color(0xFF38BDF8),     // cyan->violet gradyan gecis rengi
    good = Color(0xFF34D399),
    warn = Color(0xFFFBBF24),
    bad = Color(0xFFF87171),
    pink = Color(0xFFF472B6),
)

/** Aydinlik, serin gri-beyaz zeminli acik palet (kontrast AA uyumlu). */
private val LightPalette = KontrolPalette(
    bg = Color(0xFFF4F6FA),
    bgSoft = Color(0xFFEDF1F7),
    surface1 = Color(0xFFFFFFFF),
    surface2 = Color(0xFFEFF3F9),
    stroke = Color(0xFFD7DEE9),
    textPrimary = Color(0xFF0F1722),
    textSecondary = Color(0xFF5B6B80),
    accent = Color(0xFF0E7490),      // koyu cyan - beyaz zeminde okunur
    accent2 = Color(0xFF6D28D9),     // koyu violet
    accent3 = Color(0xFF0284C7),
    good = Color(0xFF047857),
    warn = Color(0xFFB45309),
    bad = Color(0xFFDC2626),
    pink = Color(0xFFBE185D),
)

val LocalKontrolPalette = staticCompositionLocalOf { DarkPalette }

/** Aktif tema koyu mu? (KontrolTheme içinde çağırılır.) */
val LocalIsDark = staticCompositionLocalOf { true }

/** Aktif temanın koyu olup olmadığı. */
@Composable
fun isDarkTheme(): Boolean = LocalIsDark.current

// ---------------------------------------------------------------------------
// Mevcut adlarla erişim — tüm ekranlardaki import'lar değişmeden calisir.
// Renkler CompositionLocal'den geldigi icin tema degisince otomatik yenilenir.
// ---------------------------------------------------------------------------
val Bg: Color @Composable get() = LocalKontrolPalette.current.bg
val BgSoft: Color @Composable get() = LocalKontrolPalette.current.bgSoft
val Surface1: Color @Composable get() = LocalKontrolPalette.current.surface1
val Surface2: Color @Composable get() = LocalKontrolPalette.current.surface2
val Stroke: Color @Composable get() = LocalKontrolPalette.current.stroke
val StrokeSoft: Color @Composable get() = LocalKontrolPalette.current.stroke.copy(alpha = 0.55f)
val TextPrimary: Color @Composable get() = LocalKontrolPalette.current.textPrimary
val TextSecondary: Color @Composable get() = LocalKontrolPalette.current.textSecondary
val Accent: Color @Composable get() = LocalKontrolPalette.current.accent
val Accent2: Color @Composable get() = LocalKontrolPalette.current.accent2
val Accent3: Color @Composable get() = LocalKontrolPalette.current.accent3
val Good: Color @Composable get() = LocalKontrolPalette.current.good
val Warn: Color @Composable get() = LocalKontrolPalette.current.warn
val Bad: Color @Composable get() = LocalKontrolPalette.current.bad
val Pink: Color @Composable get() = LocalKontrolPalette.current.pink

/**
 * Verilen zemin rengi üzerinde en iyi kontrastı veren siyah/beyaz metin rengi.
 * Dolgulu butonlarda (Color.Black yerine) kullanılır — iki temada da okunur.
 */
fun Color.onColor(): Color {
    val l = luminance()
    val withBlack = (l + 0.05f) / 0.05f
    val withWhite = 1.05f / (l + 0.05f)
    return if (withBlack >= withWhite) Color.Black else Color.White
}

// --------------------------------------------------------------- Material3
private fun schemeFor(p: KontrolPalette, dark: Boolean) = if (dark) {
    darkColorScheme(
        primary = p.accent,
        onPrimary = p.accent.onColor(),
        secondary = p.accent2,
        onSecondary = p.accent2.onColor(),
        background = p.bg,
        onBackground = p.textPrimary,
        surface = p.surface1,
        onSurface = p.textPrimary,
        surfaceVariant = p.surface2,
        onSurfaceVariant = p.textSecondary,
        outline = p.stroke,
        error = p.bad,
        onError = p.bad.onColor(),
    )
} else {
    lightColorScheme(
        primary = p.accent,
        onPrimary = p.accent.onColor(),
        secondary = p.accent2,
        onSecondary = p.accent2.onColor(),
        background = p.bg,
        onBackground = p.textPrimary,
        surface = p.surface1,
        onSurface = p.textPrimary,
        surfaceVariant = p.surface2,
        onSurfaceVariant = p.textSecondary,
        outline = p.stroke,
        error = p.bad,
        onError = p.bad.onColor(),
    )
}

/**
 * Tema sağlayıcı: Prefs.themeMode ("system" | "light" | "dark") ve telefonun
 * sistem ayarına göre açık/koyu paleti seçer.
 */
@Composable
fun KontrolTheme(content: @Composable () -> Unit) {
    val mode by Prefs.themeMode.collectAsState()
    val systemDark = isSystemInDarkTheme()
    val dark = when (mode) {
        "light" -> false
        "dark" -> true
        else -> systemDark
    }
    val palette = if (dark) DarkPalette else LightPalette
    CompositionLocalProvider(
        LocalKontrolPalette provides palette,
        LocalIsDark provides dark,
    ) {
        MaterialTheme(
            colorScheme = schemeFor(palette, dark),
            typography = KontrolTypography,
            content = content,
        )
    }
}
