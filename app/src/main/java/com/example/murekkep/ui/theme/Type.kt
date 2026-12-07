package com.example.murekkep.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.murekkep.R

private val Atkinson = FontFamily(
    Font(R.font.atkinson_hyperlegible_regular),
    Font(R.font.atkinson_hyperlegible_bold, FontWeight.Bold)
)

private val Cabin = FontFamily(
    Font(R.font.cabin_regular),
    Font(R.font.cabin_medium, FontWeight.Medium),
    Font(R.font.cabin_semibold, FontWeight.SemiBold),
    Font(R.font.cabin_bold, FontWeight.Bold)
)

internal val ZenMono = FontFamily(Font(R.font.fragment_mono_regular))

internal val ZenTimerNumerals = TextStyle(
    fontFamily = Atkinson, fontWeight = FontWeight.Bold, fontSize = 56.sp,
    lineHeight = 64.sp, letterSpacing = (-1).sp, fontFeatureSettings = "tnum"
)

internal val ZenTime = TextStyle(
    fontFamily = ZenMono, fontSize = 12.sp, lineHeight = 16.sp, fontFeatureSettings = "tnum"
)

private fun headline(size: Int, line: Int) = TextStyle(
    fontFamily = Atkinson, fontWeight = FontWeight.Bold, fontSize = size.sp, lineHeight = line.sp
)

private fun cabin(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) = TextStyle(
    fontFamily = Cabin, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp,
    fontFeatureSettings = "tnum"
)

internal val Typography = Typography(
    displayLarge = ZenTimerNumerals,
    displayMedium = ZenTimerNumerals.copy(fontSize = 32.sp, lineHeight = 38.sp, letterSpacing = (-0.5).sp),
    displaySmall = headline(28, 34),
    headlineLarge = headline(24, 32).copy(letterSpacing = (-0.25).sp),
    headlineMedium = headline(18, 24),
    headlineSmall = headline(24, 32).copy(letterSpacing = (-0.25).sp),
    titleLarge = headline(18, 24),
    titleMedium = cabin(16, 22, FontWeight.SemiBold),
    titleSmall = cabin(15, 20, FontWeight.SemiBold),
    bodyLarge = cabin(16, 24),
    bodyMedium = cabin(14, 21),
    bodySmall = cabin(13, 18),
    labelLarge = cabin(14, 20, FontWeight.SemiBold),
    labelMedium = cabin(13, 18, FontWeight.Medium),
    labelSmall = cabin(12, 16, FontWeight.Medium).copy(letterSpacing = 0.2.sp)
)
