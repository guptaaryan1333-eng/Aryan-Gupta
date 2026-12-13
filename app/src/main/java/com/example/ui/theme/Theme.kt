package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = Indigo400,
    onPrimary = Navy950,
    primaryContainer = Indigo950,
    onPrimaryContainer = Indigo100,
    secondary = Amber400,
    onSecondary = Navy950,
    secondaryContainer = Amber950,
    onSecondaryContainer = Amber100,
    tertiary = Emerald400,
    onTertiary = Navy950,
    tertiaryContainer = Emerald950,
    onTertiaryContainer = Emerald100,
    error = Rose400,
    onError = Navy950,
    errorContainer = Rose950,
    onErrorContainer = Rose100,
    background = Navy950,
    onBackground = Slate100,
    surface = Navy900,
    onSurface = Slate100,
    surfaceVariant = Navy800,
    onSurfaceVariant = Slate400,
    outline = Navy700,
    outlineVariant = Navy800
)

private val LightColorScheme = lightColorScheme(
    primary = Indigo600,
    onPrimary = Color.White,
    primaryContainer = Indigo50,
    onPrimaryContainer = Indigo950,
    secondary = Amber600,
    onSecondary = Color.White,
    secondaryContainer = Amber50,
    onSecondaryContainer = Amber950,
    tertiary = Emerald600,
    onTertiary = Color.White,
    tertiaryContainer = Emerald100,
    onTertiaryContainer = Emerald950,
    error = Rose600,
    onError = Color.White,
    errorContainer = Rose100,
    onErrorContainer = Rose950,
    background = Slate50,
    onBackground = Navy900,
    surface = Color.White,
    onSurface = Navy900,
    surfaceVariant = Slate100,
    onSurfaceVariant = Slate600,
    outline = Slate200,
    outlineVariant = Slate200
)

@Composable
fun Roadmap95Theme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        content = content
    )
}
