package com.tracker.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.tracker.app.R

/** Inter, cut down to Latin letters. Android uses its own font for Urdu and everything else. */
val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold)
)

private fun style(size: Int, line: Int, weight: FontWeight = FontWeight.Normal, spacing: TextUnit = 0.sp) =
    TextStyle(fontFamily = Inter, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp, letterSpacing = spacing)

val Typography = Typography(
    displayLarge = style(56, 64, FontWeight.Bold, (-1.2).sp),
    displayMedium = style(44, 52, FontWeight.Bold, (-0.9).sp),
    displaySmall = style(36, 44, FontWeight.Bold, (-0.7).sp),
    headlineLarge = style(34, 41, FontWeight.Bold, (-0.7).sp), // large title
    headlineMedium = style(26, 32, FontWeight.Bold, (-0.5).sp),
    headlineSmall = style(22, 28, FontWeight.SemiBold, (-0.3).sp),
    titleLarge = style(20, 26, FontWeight.SemiBold, (-0.3).sp), // section
    titleMedium = style(17, 22, FontWeight.SemiBold, (-0.2).sp), // headline
    titleSmall = style(15, 20, FontWeight.SemiBold),
    bodyLarge = style(17, 22, spacing = (-0.2).sp),
    bodyMedium = style(15, 20),
    bodySmall = style(13, 18),
    labelLarge = style(16, 20, FontWeight.SemiBold),
    labelMedium = style(12, 16, FontWeight.SemiBold),
    labelSmall = style(11, 16, FontWeight.SemiBold)
)

/** Digits of equal width, so amounts line up under each other. */
fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")
