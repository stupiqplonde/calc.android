package com.example.myapplication.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/** Доступ к фирменной палитре из любого composable. */
object CalcTheme {
    val colors: CalculatorColors
        @Composable
        @ReadOnlyComposable
        get() = LocalCalculatorColors.current
}

@Composable
fun CalculatorTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkCalculatorColors else LightCalculatorColors
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = colors.accentStart,
            onPrimary = Color.White,
            secondary = colors.accentEnd,
            onSecondary = Color.White,
            background = colors.backgroundBottom,
            onBackground = colors.textPrimary,
            surface = colors.sheet,
            onSurface = colors.textPrimary,
            surfaceVariant = colors.functionButton,
            onSurfaceVariant = colors.textSecondary,
            error = colors.error,
            onError = Color.White,
            outline = colors.textMuted
        )
    } else {
        lightColorScheme(
            primary = colors.accentStart,
            onPrimary = Color.White,
            secondary = colors.accentEnd,
            onSecondary = Color.White,
            background = colors.backgroundBottom,
            onBackground = colors.textPrimary,
            surface = colors.sheet,
            onSurface = colors.textPrimary,
            surfaceVariant = colors.functionButton,
            onSurfaceVariant = colors.textSecondary,
            error = colors.error,
            onError = Color.White,
            outline = colors.textMuted
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            window.statusBarColor = Color.Transparent.toArgb()
            window.navigationBarColor = Color.Transparent.toArgb()
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(LocalCalculatorColors provides colors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
