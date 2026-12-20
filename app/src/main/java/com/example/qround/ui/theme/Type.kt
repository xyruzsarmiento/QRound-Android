package com.example.qround.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val QRoundFontFamily = FontFamily(
    androidx.compose.ui.text.font.Font(com.example.qround.R.font.dm_400),
    androidx.compose.ui.text.font.Font(com.example.qround.R.font.dm_500, FontWeight.Medium),
    androidx.compose.ui.text.font.Font(com.example.qround.R.font.dm_600, FontWeight.SemiBold),
    androidx.compose.ui.text.font.Font(com.example.qround.R.font.dm_700, FontWeight.Bold)
)

val QRoundTypography = Typography(
    bodyLarge = TextStyle(fontFamily = QRoundFontFamily, fontSize = 16.sp, lineHeight = 23.sp),
    titleSmall = TextStyle(fontFamily = QRoundFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
    headlineMedium = TextStyle(
        fontFamily = QRoundFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.5).sp
    ),
    titleLarge = TextStyle(
        fontFamily = QRoundFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.25).sp
    ),
    titleMedium = TextStyle(
        fontFamily = QRoundFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = QRoundFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp
    ),
    bodySmall = TextStyle(
        fontFamily = QRoundFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.sp
    ),
    labelLarge = TextStyle(
        fontFamily = QRoundFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.sp
    ),
    labelMedium = TextStyle(
        fontFamily = QRoundFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.1.sp
    ),
    labelSmall = TextStyle(
        fontFamily = QRoundFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.1.sp
    )
)
