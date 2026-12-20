package com.example.qround.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val QRoundLightColorScheme = lightColorScheme(
    primary = QRoundColors.PrimaryPurple,
    onPrimary = Color.White,
    primaryContainer = QRoundColors.Lavender,
    onPrimaryContainer = QRoundColors.DeepPurple,
    secondary = QRoundColors.DeepPurple,
    onSecondary = Color.White,
    secondaryContainer = QRoundColors.Lavender,
    onSecondaryContainer = QRoundColors.PrimaryPurple,
    tertiary = QRoundColors.LightPurple,
    onTertiary = Color.White,
    background = QRoundColors.Background,
    onBackground = QRoundColors.PrimaryText,
    surface = QRoundColors.CardBackground,
    onSurface = QRoundColors.PrimaryText,
    surfaceVariant = QRoundColors.Mist,
    onSurfaceVariant = QRoundColors.SecondaryText,
    surfaceContainerLowest = QRoundColors.CardBackground,
    surfaceContainerLow = QRoundColors.CardBackground,
    surfaceContainer = QRoundColors.Mist,
    surfaceContainerHigh = QRoundColors.Lavender,
    surfaceContainerHighest = QRoundColors.Lavender,
    outline = QRoundColors.SecondaryText,
    outlineVariant = QRoundColors.Border,
    error = QRoundColors.ErrorRed,
    errorContainer = QRoundColors.ErrorContainer
)

@Composable
fun QRoundTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = QRoundLightColorScheme,
        shapes = androidx.compose.material3.Shapes(
            large = androidx.compose.foundation.shape.RoundedCornerShape(androidx.compose.ui.unit.Dp(18f)),
            extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(androidx.compose.ui.unit.Dp(24f))
        ),
        typography = QRoundTypography,
        content = content
    )
}
