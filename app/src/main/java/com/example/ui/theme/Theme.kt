package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val RacingDarkColorScheme = darkColorScheme(
    primary = RacingOrange,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF331800),
    onPrimaryContainer = RacingOrangeLight,
    secondary = RacingCyan,
    onSecondary = Color(0xFF001A1F),
    secondaryContainer = Color(0xFF00323B),
    onSecondaryContainer = RacingCyan,
    tertiary = RacingGreen,
    onTertiary = Color(0xFF04240F),
    tertiaryContainer = Color(0xFF063318),
    onTertiaryContainer = RacingGreen,
    error = RacingRed,
    onError = Color.White,
    errorContainer = Color(0xFF3A0D18),
    onErrorContainer = RacingRed,
    background = RacingBg,
    onBackground = RacingText,
    surface = RacingCard,
    onSurface = RacingText,
    surfaceVariant = RacingCard2,
    onSurfaceVariant = RacingMuted,
    surfaceContainerLowest = RacingBg,
    surfaceContainerLow = RacingBg2,
    surfaceContainer = RacingCard,
    surfaceContainerHigh = RacingCard2,
    surfaceContainerHighest = RacingOverlay,
    outline = RacingBorder,
    outlineVariant = Color(0xFF1F273B),
    scrim = RacingScrim
)

val RacingShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(9.dp),
    medium = RoundedCornerShape(13.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

@Composable
fun CitraAbadiTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = RacingDarkColorScheme,
        typography = Typography,
        shapes = RacingShapes,
        content = content
    )
}
