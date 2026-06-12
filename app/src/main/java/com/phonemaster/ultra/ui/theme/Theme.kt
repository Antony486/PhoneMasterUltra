package com.phonemaster.ultra.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// ─── Color Palette ────────────────────────────────────────────────────────────
@Immutable
data class PhoneMasterColors(
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val primary: Color,
    val primaryVariant: Color,
    val accent: Color,
    val accentGreen: Color,
    val accentOrange: Color,
    val accentRed: Color,
    val accentYellow: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textHint: Color,
    val divider: Color,
    val cardBg: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
    val onPrimary: Color,
    val shimmer: Color,
)

val DarkPhoneMasterColors = PhoneMasterColors(
    background    = Color(0xFF0A0E1A),
    surface       = Color(0xFF141828),
    surfaceVariant= Color(0xFF1E2338),
    primary       = Color(0xFF4F46E5),
    primaryVariant= Color(0xFF3730A3),
    accent        = Color(0xFF06B6D4),
    accentGreen   = Color(0xFF10B981),
    accentOrange  = Color(0xFFF97316),
    accentRed     = Color(0xFFEF4444),
    accentYellow  = Color(0xFFF59E0B),
    textPrimary   = Color(0xFFF1F5F9),
    textSecondary = Color(0xFF94A3B8),
    textHint      = Color(0xFF475569),
    divider       = Color(0xFF1E2338),
    cardBg        = Color(0xFF141828),
    success       = Color(0xFF10B981),
    warning       = Color(0xFFF59E0B),
    error         = Color(0xFFEF4444),
    onPrimary     = Color(0xFFFFFFFF),
    shimmer       = Color(0xFF1E2338),
)

val LightPhoneMasterColors = PhoneMasterColors(
    background    = Color(0xFFF1F5F9),
    surface       = Color(0xFFFFFFFF),
    surfaceVariant= Color(0xFFE2E8F0),
    primary       = Color(0xFF4F46E5),
    primaryVariant= Color(0xFF3730A3),
    accent        = Color(0xFF06B6D4),
    accentGreen   = Color(0xFF10B981),
    accentOrange  = Color(0xFFF97316),
    accentRed     = Color(0xFFEF4444),
    accentYellow  = Color(0xFFF59E0B),
    textPrimary   = Color(0xFF0F172A),
    textSecondary = Color(0xFF475569),
    textHint      = Color(0xFF94A3B8),
    divider       = Color(0xFFE2E8F0),
    cardBg        = Color(0xFFFFFFFF),
    success       = Color(0xFF10B981),
    warning       = Color(0xFFF59E0B),
    error         = Color(0xFFEF4444),
    onPrimary     = Color(0xFFFFFFFF),
    shimmer       = Color(0xFFE2E8F0),
)

// ─── Typography ───────────────────────────────────────────────────────────────
@Immutable
data class PhoneMasterTypography(
    val displayLarge: TextStyle,
    val displayMedium: TextStyle,
    val headlineLarge: TextStyle,
    val headlineMedium: TextStyle,
    val headlineSmall: TextStyle,
    val titleLarge: TextStyle,
    val titleMedium: TextStyle,
    val titleSmall: TextStyle,
    val bodyLarge: TextStyle,
    val bodyMedium: TextStyle,
    val bodySmall: TextStyle,
    val labelLarge: TextStyle,
    val labelMedium: TextStyle,
    val labelSmall: TextStyle,
)

val phoneMasterTypography = PhoneMasterTypography(
    displayLarge  = TextStyle(fontSize = 57.sp, fontWeight = FontWeight.Bold, lineHeight = 64.sp),
    displayMedium = TextStyle(fontSize = 45.sp, fontWeight = FontWeight.Bold, lineHeight = 52.sp),
    headlineLarge = TextStyle(fontSize = 32.sp, fontWeight = FontWeight.Bold, lineHeight = 40.sp),
    headlineMedium= TextStyle(fontSize = 28.sp, fontWeight = FontWeight.SemiBold, lineHeight = 36.sp),
    headlineSmall = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.SemiBold, lineHeight = 32.sp),
    titleLarge    = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.SemiBold, lineHeight = 28.sp),
    titleMedium   = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold, lineHeight = 24.sp),
    titleSmall    = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium, lineHeight = 20.sp),
    bodyLarge     = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Normal, lineHeight = 24.sp),
    bodyMedium    = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal, lineHeight = 20.sp),
    bodySmall     = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Normal, lineHeight = 16.sp),
    labelLarge    = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium, lineHeight = 20.sp),
    labelMedium   = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, lineHeight = 16.sp),
    labelSmall    = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium, lineHeight = 16.sp),
)

// ─── Composition Locals ───────────────────────────────────────────────────────
val LocalPhoneMasterColors = staticCompositionLocalOf { DarkPhoneMasterColors }
val LocalPhoneMasterTypography = staticCompositionLocalOf { phoneMasterTypography }

// ─── Theme Object ─────────────────────────────────────────────────────────────
object PhoneMasterTheme {
    val colors: PhoneMasterColors
        @Composable get() = LocalPhoneMasterColors.current
    val typography: PhoneMasterTypography
        @Composable get() = LocalPhoneMasterTypography.current
}

private val DarkColorScheme = darkColorScheme(
    primary   = Color(0xFF4F46E5),
    secondary = Color(0xFF06B6D4),
    tertiary  = Color(0xFF10B981),
    background= Color(0xFF0A0E1A),
    surface   = Color(0xFF141828),
    onPrimary = Color.White,
    onBackground = Color(0xFFF1F5F9),
    onSurface = Color(0xFFF1F5F9),
    error     = Color(0xFFEF4444),
)

private val LightColorScheme = lightColorScheme(
    primary   = Color(0xFF4F46E5),
    secondary = Color(0xFF06B6D4),
    tertiary  = Color(0xFF10B981),
    background= Color(0xFFF1F5F9),
    surface   = Color(0xFFFFFFFF),
    onPrimary = Color.White,
    onBackground = Color(0xFF0F172A),
    onSurface = Color(0xFF0F172A),
    error     = Color(0xFFEF4444),
)

@Composable
fun PhoneMasterTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val pmColors = if (darkTheme) DarkPhoneMasterColors else LightPhoneMasterColors
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(
        LocalPhoneMasterColors provides pmColors,
        LocalPhoneMasterTypography provides phoneMasterTypography,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
