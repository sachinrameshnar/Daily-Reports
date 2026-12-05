package com.uom.vvdmc.dr.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.uom.vvdmc.dr.R

// Apple SF Pro-style clean sans-serif font family (Inter) for app UI
val AppleStyleFontFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
    Font(R.font.inter_extrabold, FontWeight.ExtraBold)
)

private val defaultTypography = Typography()

val Typography = Typography(
    displayLarge = defaultTypography.displayLarge.copy(fontFamily = AppleStyleFontFamily, letterSpacing = (-0.5).sp),
    displayMedium = defaultTypography.displayMedium.copy(fontFamily = AppleStyleFontFamily, letterSpacing = (-0.3).sp),
    displaySmall = defaultTypography.displaySmall.copy(fontFamily = AppleStyleFontFamily, letterSpacing = (-0.2).sp),
    headlineLarge = defaultTypography.headlineLarge.copy(fontFamily = AppleStyleFontFamily, letterSpacing = (-0.3).sp),
    headlineMedium = defaultTypography.headlineMedium.copy(fontFamily = AppleStyleFontFamily, letterSpacing = (-0.2).sp),
    headlineSmall = defaultTypography.headlineSmall.copy(fontFamily = AppleStyleFontFamily, letterSpacing = (-0.15).sp),
    titleLarge = defaultTypography.titleLarge.copy(fontFamily = AppleStyleFontFamily, letterSpacing = (-0.2).sp),
    titleMedium = defaultTypography.titleMedium.copy(fontFamily = AppleStyleFontFamily, letterSpacing = (-0.1).sp),
    titleSmall = defaultTypography.titleSmall.copy(fontFamily = AppleStyleFontFamily, letterSpacing = (-0.05).sp),
    bodyLarge = defaultTypography.bodyLarge.copy(fontFamily = AppleStyleFontFamily, letterSpacing = (-0.1).sp),
    bodyMedium = defaultTypography.bodyMedium.copy(fontFamily = AppleStyleFontFamily, letterSpacing = (-0.05).sp),
    bodySmall = defaultTypography.bodySmall.copy(fontFamily = AppleStyleFontFamily, letterSpacing = 0.sp),
    labelLarge = defaultTypography.labelLarge.copy(fontFamily = AppleStyleFontFamily, letterSpacing = (-0.05).sp),
    labelMedium = defaultTypography.labelMedium.copy(fontFamily = AppleStyleFontFamily, letterSpacing = 0.sp),
    labelSmall = defaultTypography.labelSmall.copy(fontFamily = AppleStyleFontFamily, letterSpacing = 0.1.sp)
)
