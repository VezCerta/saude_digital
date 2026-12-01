package com.vezcerta.saudedigital.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val VezCertaColorScheme = lightColorScheme(
    primary = ThemeBlue,
    onPrimary = Color.White,
    primaryContainer = ThemeLightBlue,
    onPrimaryContainer = ThemeBlue,
    secondary = ThemeBlue,
    onSecondary = Color.White,
    tertiary = ThemeLightBlue,
    onTertiary = ThemeBlue,
    background = ThemeBackground,
    onBackground = ThemeTextPrimary,
    surface = ThemeSurface,
    onSurface = ThemeTextPrimary,
    surfaceVariant = ThemeLightBlue,
    onSurfaceVariant = ThemeTextSecondary,
    outline = ThemeCardBorder,
    outlineVariant = ThemeOutlineVariant,
    error = ThemeError,
    onError = Color.White
)

@Composable
fun VezCertaTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = VezCertaColorScheme,
        typography = Typography,
        content = content
    )
}