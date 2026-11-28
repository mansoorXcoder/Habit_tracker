package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = DarkHabitColors.inkPrimary,
    onPrimary = DarkHabitColors.surface,
    primaryContainer = DarkHabitColors.surfaceVariant,
    onPrimaryContainer = DarkHabitColors.inkPrimary,
    secondary = DarkHabitColors.textSecondary,
    onSecondary = DarkHabitColors.surface,
    background = DarkHabitColors.background,
    onBackground = DarkHabitColors.inkPrimary,
    surface = DarkHabitColors.surface,
    onSurface = DarkHabitColors.inkPrimary,
    surfaceVariant = DarkHabitColors.surfaceVariant,
    onSurfaceVariant = DarkHabitColors.textSecondary,
    outline = DarkHabitColors.border,
    outlineVariant = DarkHabitColors.outlineVariant,
    error = DarkHabitColors.accentError,
    errorContainer = DarkHabitColors.accentErrorBg
)

private val LightColorScheme = lightColorScheme(
    primary = LightHabitColors.inkPrimary,
    onPrimary = LightHabitColors.surface,
    primaryContainer = LightHabitColors.surfaceVariant,
    onPrimaryContainer = LightHabitColors.inkPrimary,
    secondary = LightHabitColors.inkDarkGray,
    onSecondary = LightHabitColors.surface,
    background = LightHabitColors.background,
    onBackground = LightHabitColors.inkPrimary,
    surface = LightHabitColors.surface,
    onSurface = LightHabitColors.inkPrimary,
    surfaceVariant = LightHabitColors.surfaceVariant,
    onSurfaceVariant = LightHabitColors.textSecondary,
    outline = LightHabitColors.border,
    outlineVariant = LightHabitColors.outlineVariant,
    error = LightHabitColors.accentError,
    errorContainer = LightHabitColors.accentErrorBg
)

@Composable
fun HabitFlowTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkHabitColors else LightHabitColors
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    CompositionLocalProvider(LocalHabitColors provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}

// Backward compatibility alias
@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) = HabitFlowTheme(darkTheme, dynamicColor, content)
