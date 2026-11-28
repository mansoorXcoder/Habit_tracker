package com.example.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class HabitColorPalette(
    val isDark: Boolean,
    val inkPrimary: Color,
    val inkCharcoal: Color,
    val inkDarkGray: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val border: Color,
    val borderStrong: Color,
    val outlineVariant: Color,
    val surfaceVariant: Color,
    val background: Color,
    val surface: Color,
    val accentSuccess: Color,
    val accentSuccessBg: Color,
    val accentError: Color,
    val accentErrorBg: Color,
    val accentHeart: Color,
    val accentHeartBg: Color,
    val heatmap0: Color,
    val heatmap1: Color,
    val heatmap2: Color,
    val heatmap3: Color,
    val heatmap4: Color
)

// High-Contrast Light Mode Monochrome Palette (WCAG AA/AAA Compliant)
val LightHabitColors = HabitColorPalette(
    isDark = false,
    inkPrimary = Color(0xFF09090B),
    inkCharcoal = Color(0xFF18181B),
    inkDarkGray = Color(0xFF27272A),
    textSecondary = Color(0xFF52525B),
    textTertiary = Color(0xFF71717A),
    border = Color(0xFFD4D4D8),
    borderStrong = Color(0xFFA1A1AA),
    outlineVariant = Color(0xFFE4E4E7),
    surfaceVariant = Color(0xFFF4F4F5),
    background = Color(0xFFFAFAFA),
    surface = Color(0xFFFFFFFF),
    accentSuccess = Color(0xFF16A34A),
    accentSuccessBg = Color(0xFFDCFCE7),
    accentError = Color(0xFFDC2626),
    accentErrorBg = Color(0xFFFEE2E2),
    accentHeart = Color(0xFFE11D48),
    accentHeartBg = Color(0xFFFFE4E6),
    heatmap0 = Color(0xFFF4F4F5),
    heatmap1 = Color(0xFFD4D4D8),
    heatmap2 = Color(0xFFA1A1AA),
    heatmap3 = Color(0xFF52525B),
    heatmap4 = Color(0xFF18181B)
)

// High-Contrast Dark Mode Monochrome Palette (WCAG AA/AAA Compliant)
val DarkHabitColors = HabitColorPalette(
    isDark = true,
    inkPrimary = Color(0xFFFAFAFA),
    inkCharcoal = Color(0xFFF4F4F5),
    inkDarkGray = Color(0xFFE4E4E7),
    textSecondary = Color(0xFFA1A1AA),
    textTertiary = Color(0xFF8A8A94),
    border = Color(0xFF2E2E36),
    borderStrong = Color(0xFF52525B),
    outlineVariant = Color(0xFF27272E),
    surfaceVariant = Color(0xFF1E1E24),
    background = Color(0xFF0B0B0E),
    surface = Color(0xFF15151A),
    accentSuccess = Color(0xFF22C55E),
    accentSuccessBg = Color(0xFF143521),
    accentError = Color(0xFFF87171),
    accentErrorBg = Color(0xFF3F161A),
    accentHeart = Color(0xFFFB7185),
    accentHeartBg = Color(0xFF3E1420),
    heatmap0 = Color(0xFF1E1E24),
    heatmap1 = Color(0xFF34343E),
    heatmap2 = Color(0xFF5A5A66),
    heatmap3 = Color(0xFFA1A1AA),
    heatmap4 = Color(0xFFFAFAFA)
)

val LocalHabitColors = staticCompositionLocalOf { LightHabitColors }

// Reactive Theme-Aware Color Tokens
val IsDarkTheme: Boolean
    @Composable @ReadOnlyComposable get() = LocalHabitColors.current.isDark

val MonoBlack: Color
    @Composable @ReadOnlyComposable get() = LocalHabitColors.current.inkPrimary

val MonoCharcoal: Color
    @Composable @ReadOnlyComposable get() = LocalHabitColors.current.inkCharcoal

val MonoDarkGray: Color
    @Composable @ReadOnlyComposable get() = LocalHabitColors.current.inkDarkGray

val MonoGrayMedium: Color
    @Composable @ReadOnlyComposable get() = LocalHabitColors.current.textSecondary

val MonoGrayLight: Color
    @Composable @ReadOnlyComposable get() = LocalHabitColors.current.textTertiary

val MonoBorder: Color
    @Composable @ReadOnlyComposable get() = LocalHabitColors.current.border

val MonoBorderStrong: Color
    @Composable @ReadOnlyComposable get() = LocalHabitColors.current.borderStrong

val MonoSurfaceVariant: Color
    @Composable @ReadOnlyComposable get() = LocalHabitColors.current.surfaceVariant

val MonoBackgroundLight: Color
    @Composable @ReadOnlyComposable get() = LocalHabitColors.current.background

val MonoWhite: Color
    @Composable @ReadOnlyComposable get() = LocalHabitColors.current.surface

val HabitOutlineVariant: Color
    @Composable @ReadOnlyComposable get() = LocalHabitColors.current.outlineVariant

// Semantic Accent Colors
val AccentSuccess: Color
    @Composable @ReadOnlyComposable get() = LocalHabitColors.current.accentSuccess

val AccentSuccessBg: Color
    @Composable @ReadOnlyComposable get() = LocalHabitColors.current.accentSuccessBg

val AccentError: Color
    @Composable @ReadOnlyComposable get() = LocalHabitColors.current.accentError

val AccentErrorBg: Color
    @Composable @ReadOnlyComposable get() = LocalHabitColors.current.accentErrorBg

val AccentHeart: Color
    @Composable @ReadOnlyComposable get() = LocalHabitColors.current.accentHeart

val AccentHeartBg: Color
    @Composable @ReadOnlyComposable get() = LocalHabitColors.current.accentHeartBg

// Monochrome Category Styling
val CatNeutralBg: Color
    @Composable @ReadOnlyComposable get() = LocalHabitColors.current.surfaceVariant

val CatNeutralText: Color
    @Composable @ReadOnlyComposable get() = LocalHabitColors.current.inkCharcoal

val CatNeutralBorder: Color
    @Composable @ReadOnlyComposable get() = LocalHabitColors.current.border

// 5 Consistent Heatmap Intensity Levels (Theme-Reactive)
val Heatmap0: Color
    @Composable @ReadOnlyComposable get() = LocalHabitColors.current.heatmap0

val Heatmap1: Color
    @Composable @ReadOnlyComposable get() = LocalHabitColors.current.heatmap1

val Heatmap2: Color
    @Composable @ReadOnlyComposable get() = LocalHabitColors.current.heatmap2

val Heatmap3: Color
    @Composable @ReadOnlyComposable get() = LocalHabitColors.current.heatmap3

val Heatmap4: Color
    @Composable @ReadOnlyComposable get() = LocalHabitColors.current.heatmap4

// Non-composable static constants for MaterialTheme ColorScheme & pure JVM unit tests
val StaticLightBackground = LightHabitColors.background
val StaticDarkBackground = DarkHabitColors.background
val StaticLightHeatmap0 = LightHabitColors.heatmap0
val StaticLightHeatmap1 = LightHabitColors.heatmap1
val StaticLightHeatmap2 = LightHabitColors.heatmap2
val StaticLightHeatmap3 = LightHabitColors.heatmap3
val StaticLightHeatmap4 = LightHabitColors.heatmap4
