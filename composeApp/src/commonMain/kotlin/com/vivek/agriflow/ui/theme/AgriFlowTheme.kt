package com.vivek.agriflow.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val GreenPrimary = Color(0xFF2E7D32)
private val GreenSecondary = Color(0xFF66BB6A)
private val GreenTertiary = Color(0xFFA5D6A7)
private val Background = Color(0xFFF1F8E9)
private val Surface = Color(0xFFFFFFFF)
private val OnPrimary = Color(0xFFFFFFFF)
private val Error = Color(0xFFD32F2F)

private val DarkGreenPrimary = Color(0xFF81C784)
private val DarkBackground = Color(0xFF1B5E20)
private val DarkSurface = Color(0xFF2E3B2E)

private val LightColorScheme = lightColorScheme(
    primary = GreenPrimary,
    secondary = GreenSecondary,
    tertiary = GreenTertiary,
    background = Background,
    surface = Surface,
    onPrimary = OnPrimary,
    error = Error,
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkGreenPrimary,
    secondary = GreenSecondary,
    background = DarkBackground,
    surface = DarkSurface,
)

@Composable
fun AgriFlowTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        content = content,
    )
}
