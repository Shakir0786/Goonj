package com.example.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

val LocalGoonjColors = staticCompositionLocalOf { DarkGoonjColors }

private val GoonjDarkColorScheme = darkColorScheme(
    primary = DarkGoonjColors.teal,
    onPrimary = DarkGoonjColors.bg,
    primaryContainer = DarkGoonjColors.surfaceElevated,
    onPrimaryContainer = DarkGoonjColors.teal,
    secondary = DarkGoonjColors.orange,
    onSecondary = DarkGoonjColors.bg,
    secondaryContainer = DarkGoonjColors.surfaceElevated,
    onSecondaryContainer = DarkGoonjColors.orange,
    tertiary = DarkGoonjColors.gold,
    onTertiary = DarkGoonjColors.bg,
    background = DarkGoonjColors.bg,
    onBackground = DarkGoonjColors.textPrimary,
    surface = DarkGoonjColors.surface,
    onSurface = DarkGoonjColors.textPrimary,
    surfaceVariant = DarkGoonjColors.surfaceElevated,
    onSurfaceVariant = DarkGoonjColors.textSecondary,
    outline = DarkGoonjColors.borderStrong,
    outlineVariant = DarkGoonjColors.borderSubtle,
    error = DarkGoonjColors.rose,
    onError = DarkGoonjColors.textPrimary,
)

private val GoonjLightColorScheme = lightColorScheme(
    primary = LightGoonjColors.teal,
    onPrimary = LightGoonjColors.onAccent,
    primaryContainer = LightGoonjColors.surfaceElevated,
    onPrimaryContainer = LightGoonjColors.tealDim,
    secondary = LightGoonjColors.orange,
    onSecondary = LightGoonjColors.onAccent,
    secondaryContainer = LightGoonjColors.surfaceElevated,
    onSecondaryContainer = LightGoonjColors.orange,
    tertiary = LightGoonjColors.gold,
    onTertiary = LightGoonjColors.onGold,
    background = LightGoonjColors.bg,
    onBackground = LightGoonjColors.textPrimary,
    surface = LightGoonjColors.surface,
    onSurface = LightGoonjColors.textPrimary,
    surfaceVariant = LightGoonjColors.surfaceElevated,
    onSurfaceVariant = LightGoonjColors.textSecondary,
    outline = LightGoonjColors.borderStrong,
    outlineVariant = LightGoonjColors.borderSubtle,
    error = LightGoonjColors.rose,
    onError = LightGoonjColors.onAccent,
)

private val GoonjShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

object GoonjTheme {
    val colors: GoonjColors
        @Composable
        @ReadOnlyComposable
        get() = LocalGoonjColors.current
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun GoonjTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit,
) {
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val extendedColors = if (useDark) DarkGoonjColors else LightGoonjColors
    val colorScheme = if (useDark) GoonjDarkColorScheme else GoonjLightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !useDark
            controller.isAppearanceLightNavigationBars = !useDark
        }
    }

    CompositionLocalProvider(LocalGoonjColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = GoonjTypography,
            shapes = GoonjShapes,
            content = content,
        )
    }
}
