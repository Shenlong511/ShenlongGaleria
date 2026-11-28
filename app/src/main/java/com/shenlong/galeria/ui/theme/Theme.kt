package com.shenlong.galeria.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.shenlong.galeria.data.ThemeMode

// Paleta neón tomada del logo: cian, violeta/magenta y naranja sobre negro.
private val DarkColors = darkColorScheme(
    primary = Color(0xFF4DD0FF),
    onPrimary = Color(0xFF00212E),
    primaryContainer = Color(0xFF0B3A52),
    onPrimaryContainer = Color(0xFFC4EEFF),
    secondary = Color(0xFFE05CFF),
    onSecondary = Color(0xFF330040),
    tertiary = Color(0xFFFFB04D),
    onTertiary = Color(0xFF3A2000),
    background = Color(0xFF000000),
    onBackground = Color(0xFFEDEBFF),
    surface = Color(0xFF0A0A14),
    onSurface = Color(0xFFEDEBFF),
    surfaceVariant = Color(0xFF1A1A2E),
    onSurfaceVariant = Color(0xFFB9B6D6),
    outline = Color(0xFF6A678A),
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF2F5BFF),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDDE4FF),
    onPrimaryContainer = Color(0xFF001257),
    secondary = Color(0xFFB000D6),
    onSecondary = Color(0xFFFFFFFF),
    tertiary = Color(0xFFE56A00),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFFAF9FF),
    onBackground = Color(0xFF14131F),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF14131F),
    surfaceVariant = Color(0xFFE9E6F7),
    onSurfaceVariant = Color(0xFF46445C),
    outline = Color(0xFF777590),
)

@Composable
fun ShenlongTheme(themeMode: ThemeMode, content: @Composable () -> Unit) {
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    // Iconos de la barra de estado/navegación según el tema elegido (no el del sistema)
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !dark
                controller.isAppearanceLightNavigationBars = !dark
            }
        }
    }

    MaterialTheme(colorScheme = if (dark) DarkColors else LightColors, content = content)
}
