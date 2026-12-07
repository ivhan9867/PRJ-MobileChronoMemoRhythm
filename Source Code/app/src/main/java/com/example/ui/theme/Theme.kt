package com.example.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = CMRPrimaryLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF282F66),
    onPrimaryContainer = Color(0xFFE4E8FF),
    secondary = DarkTeal,
    onSecondary = Color(0xFF091D20),
    secondaryContainer = Color(0xFF163A3E),
    onSecondaryContainer = Color(0xFFCFFAF3),
    tertiary = DarkAmber,
    onTertiary = Color(0xFF211604),
    tertiaryContainer = Color(0xFF3E3019),
    onTertiaryContainer = Color(0xFFFFECC2),
    background = DarkBg,
    onBackground = DarkText,
    surface = DarkSurface,
    onSurface = DarkText,
    surfaceVariant = DarkSoft,
    onSurfaceVariant = DarkMuted,
    outline = DarkBorder,
    outlineVariant = Color(0xFF313D64),
    error = DarkDanger,
    onError = Color.White,
    errorContainer = Color(0xFF4D1A2D),
    onErrorContainer = Color(0xFFFFD5E0)
)

private val LightColorScheme = lightColorScheme(
    primary = CMRPrimary,
    onPrimary = Color.White,
    primaryContainer = LightSoft,
    onPrimaryContainer = CMRPrimary,
    secondary = CMRTeal,
    onSecondary = Color.White,
    tertiary = CMRAmber,
    onTertiary = Color.White,
    background = LightBg,
    onBackground = LightText,
    surface = LightSurface,
    onSurface = LightText,
    surfaceVariant = LightSoft,
    onSurfaceVariant = LightMuted,
    outline = LightBorder,
    outlineVariant = Color(0xFFE6EAF7),
    error = CMRDanger,
    onError = Color.White,
    errorContainer = Color(0xFFFFE4EC),
    onErrorContainer = CMRDanger
)

private tailrec fun Context.findThemeActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findThemeActivity()
    else -> null
}

@Composable
fun CMRTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findThemeActivity()?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography
    ) {
        CompositionLocalProvider(
            LocalContentColor provides colorScheme.onBackground,
            LocalTextStyle provides Typography.bodyLarge
        ) {
            content()
        }
    }
}
