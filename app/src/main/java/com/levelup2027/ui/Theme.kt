package com.levelup2027.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

// Bright adventure: indigo and lavender with a yellow reward colour, the same in both themes.
val RewardYellow = Color(0xFFFAC775)
val OnReward = Color(0xFF412402)

/** Dark enough behind the yellow XP fill on every card colour. */
val XpTrack = Color(0xFF3C3489)

val CardShape = RoundedCornerShape(20.dp)
val ButtonShape = RoundedCornerShape(16.dp)

private val Ink = Color(0xFF26215C)
private val Indigo = Color(0xFF534AB7)
private val Lilac = Color(0xFFCECBF6)
private val Cloud = Color(0xFFEEEDFE)
private val Night = Color(0xFF17133A)
private val Plum = Color(0xFF3C3489)
private val Lavender = Color(0xFFAFA9EC)

private val LightColors = lightColorScheme(
    primary = Indigo,
    onPrimary = Color.White,
    primaryContainer = Lilac,
    onPrimaryContainer = Ink,
    inversePrimary = Lavender,
    secondary = Indigo,
    onSecondary = Color.White,
    secondaryContainer = Lilac,
    onSecondaryContainer = Ink,
    // Also the colour of heads-up text, so it is a dark amber here.
    tertiary = Color(0xFF8A5300),
    onTertiary = Color.White,
    tertiaryContainer = RewardYellow,
    onTertiaryContainer = OnReward,
    background = Cloud,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Color(0xFFE4E2FB),
    onSurfaceVariant = Indigo,
    surfaceTint = Indigo,
    inverseSurface = Ink,
    inverseOnSurface = Cloud,
    error = Color(0xFFB3261E),
    onError = Color.White,
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    outline = Color(0xFF6C63BD),
    outlineVariant = Lilac,
    scrim = Color.Black,
    surfaceBright = Color.White,
    surfaceDim = Color(0xFFDDDCF2),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Color(0xFFF3F2FF),
)

private val DarkColors = darkColorScheme(
    primary = Lavender,
    onPrimary = Ink,
    primaryContainer = Plum,
    onPrimaryContainer = Cloud,
    inversePrimary = Indigo,
    secondary = Lavender,
    onSecondary = Ink,
    secondaryContainer = Plum,
    onSecondaryContainer = Cloud,
    tertiary = RewardYellow,
    onTertiary = OnReward,
    tertiaryContainer = RewardYellow,
    onTertiaryContainer = OnReward,
    background = Night,
    onBackground = Cloud,
    surface = Ink,
    onSurface = Cloud,
    surfaceVariant = Color(0xFF322C70),
    onSurfaceVariant = Lilac,
    surfaceTint = Lavender,
    inverseSurface = Cloud,
    inverseOnSurface = Ink,
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF8F89D6),
    outlineVariant = Plum,
    scrim = Color.Black,
    surfaceBright = Plum,
    surfaceDim = Night,
    surfaceContainerLowest = Night,
    surfaceContainerLow = Ink,
    surfaceContainer = Ink,
    surfaceContainerHigh = Ink,
    surfaceContainerHighest = Color(0xFF2F2A6B),
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = CardShape,
    large = CardShape,
    extraLarge = RoundedCornerShape(24.dp),
)

private val AppTypography = Typography().let { base ->
    base.copy(
        headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
        headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
        titleLarge = base.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.Bold),
        titleSmall = base.titleSmall.copy(fontWeight = FontWeight.Bold),
    )
}

@Composable
fun LevelUpTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        shapes = AppShapes,
        typography = AppTypography,
        content = content,
    )
}
