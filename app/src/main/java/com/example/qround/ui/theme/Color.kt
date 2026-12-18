package com.example.qround.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

object QRoundColors {
    val PrimaryPurple = Color(0xFF7C3AED)
    val DeepPurple = Color(0xFF5B21B6)
    val LightPurple = Color(0xFFA855F7)
    val Lavender = Color(0xFFEDE9FE)
    val SoftLavenderSurface = Color(0xFFF5F1FF)
    val Background = Color(0xFFFAF8FF)
    val CardBackground = Color(0xFFFFFFFF)
    val PrimaryText = Color(0xFF1E1233)
    val SecondaryText = Color(0xFF786D8C)
    val Border = Color(0xFFE5DDF5)
    val ErrorRed = Color(0xFFDC2626)
    val ErrorContainer = Color(0xFFFEE2E2)

    val PrimaryGradient = Brush.linearGradient(
        colors = listOf(LightPurple, DeepPurple)
    )
}
