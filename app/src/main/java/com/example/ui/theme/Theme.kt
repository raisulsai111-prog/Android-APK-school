package com.example.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.model.AdmissionChance
import com.example.util.AppThemeMode

val LocalSchoolDarkTheme = staticCompositionLocalOf { false }

private val LightColorScheme = lightColorScheme(
    primary = NavyPrimary,
    onPrimary = Color.White,
    primaryContainer = NavyContainer,
    onPrimaryContainer = OnNavyContainer,
    secondary = NavySecondary,
    onSecondary = Color.White,
    secondaryContainer = SurfaceMuted,
    onSecondaryContainer = TextPrimaryLight,
    tertiary = GoldAccent,
    onTertiary = Color.White,
    tertiaryContainer = GoldContainer,
    onTertiaryContainer = OnGoldContainer,
    background = SurfaceLight,
    onBackground = TextPrimaryLight,
    surface = SurfaceCard,
    onSurface = TextPrimaryLight,
    surfaceVariant = SurfaceMuted,
    onSurfaceVariant = TextSecondaryLight,
    outline = OutlineLight,
    outlineVariant = OutlineLight,
    error = NotSureText,
    onError = Color.White,
    errorContainer = NotSureBg,
    onErrorContainer = NotSureText
)

private val DarkColorScheme = darkColorScheme(
    primary = NavyPrimaryDark,
    onPrimary = NavyPrimary,
    primaryContainer = NavyContainerDark,
    onPrimaryContainer = TextPrimaryDark,
    secondary = NavyTertiary,
    onSecondary = Color.White,
    secondaryContainer = SurfaceMutedDark,
    onSecondaryContainer = TextPrimaryDark,
    tertiary = GoldAccent,
    onTertiary = Color.White,
    tertiaryContainer = OnGoldContainer,
    onTertiaryContainer = GoldContainer,
    background = SurfaceDark,
    onBackground = TextPrimaryDark,
    surface = SurfaceCardDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = SurfaceMutedDark,
    onSurfaceVariant = TextSecondaryDark,
    outline = OutlineDark,
    outlineVariant = OutlineDark,
    error = Color(0xFFFF8A8A),
    onError = Color(0xFF4F0000),
    errorContainer = Color(0xFF5D1B1B),
    onErrorContainer = Color(0xFFFFDAD6)
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun chanceColorsForTheme(chance: AdmissionChance): Pair<Color, Color> {
    val isDark = LocalSchoolDarkTheme.current
    return if (isDark) {
        when (chance) {
            AdmissionChance.CONFIRMED -> ConfirmedBgDark to ConfirmedTextDark
            AdmissionChance.CONSIDERING -> ConsideringBgDark to ConsideringTextDark
            AdmissionChance.NOT_SURE -> NotSureBgDark to NotSureTextDark
        }
    } else {
        when (chance) {
            AdmissionChance.CONFIRMED -> ConfirmedBg to ConfirmedText
            AdmissionChance.CONSIDERING -> ConsideringBg to ConsideringText
            AdmissionChance.NOT_SURE -> NotSureBg to NotSureText
        }
    }
}

private tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}

@Composable
fun SchoolTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        DisposableEffect(view, darkTheme) {
            val window = view.context.findHostActivity()?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = false
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
            onDispose { }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AppShapes
    ) {
        CompositionLocalProvider(
            LocalTextStyle provides Typography.bodyLarge,
            LocalSchoolDarkTheme provides darkTheme
        ) {
            content()
        }
    }
}
