package com.ledger.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.sp
import com.ledger.app.R

private val manrope = FontFamily(
    Font(R.font.manrope_400, FontWeight.Normal),
    Font(R.font.manrope_500, FontWeight.Medium),
    Font(R.font.manrope_600, FontWeight.SemiBold),
    Font(R.font.manrope_700, FontWeight.Bold),
    Font(R.font.manrope_800, FontWeight.ExtraBold)
)

private fun type(size: Int, height: Int, weight: Int, tracking: Double = 0.0) = TextStyle(
    fontFamily = manrope, fontSize = size.sp, lineHeight = height.sp,
    fontWeight = FontWeight(weight), letterSpacing = tracking.sp, fontFeatureSettings = "tnum"
)

val LedgerTypography = Typography(
    displaySmall = type(38, 46, 800, -1.3),
    headlineLarge = type(30, 38, 800, -1.0),
    headlineMedium = type(26, 34, 800, -0.8),
    headlineSmall = type(22, 30, 700, -0.5),
    titleLarge = type(20, 28, 800, -0.4),
    titleMedium = type(17, 24, 700, -0.3),
    titleSmall = type(15, 21, 700, -0.1),
    bodyLarge = type(16, 24, 500),
    bodyMedium = type(14, 21, 500),
    bodySmall = type(12, 18, 500),
    labelLarge = type(14, 20, 700),
    labelMedium = type(12, 18, 700),
    labelSmall = type(11, 16, 600)
)
