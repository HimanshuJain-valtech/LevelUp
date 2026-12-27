package com.levelup2027.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Calm teal with a warm amber accent.
private val LightColors = lightColorScheme(
    primary = Color(0xFF0F6B72),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFB8ECEF),
    onPrimaryContainer = Color(0xFF002023),
    secondaryContainer = Color(0xFFFFDDB5),
    onSecondaryContainer = Color(0xFF2A1800),
    tertiary = Color(0xFF9A5B00),
    onTertiary = Color.White,
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF7FD4DA),
    onPrimary = Color(0xFF00363B),
    primaryContainer = Color(0xFF004F55),
    onPrimaryContainer = Color(0xFFB8ECEF),
    secondaryContainer = Color(0xFF663D00),
    onSecondaryContainer = Color(0xFFFFDDB5),
    tertiary = Color(0xFFFFB95C),
    onTertiary = Color(0xFF462A00),
)

@Composable
fun LevelUpTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content,
    )
}
