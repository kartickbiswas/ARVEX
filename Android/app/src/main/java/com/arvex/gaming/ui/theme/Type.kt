package com.arvex.gaming.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/*
 * ARVEX type scale.
 *
 * Source of truth: Docs/ARVEX-Design-System.md §4. Sizes, line heights, and weights are
 * copied from that table; nothing outside the fifteen Material 3 roles is defined.
 *
 * The system font is used for V1. A custom font requires a license and binary-size review
 * (ADR 0003), so no font file is bundled and no font family is overridden.
 *
 * Styles are derived from the Material 3 baseline with `copy` so the platform letter
 * spacing of each role is preserved instead of being replaced with an invented value.
 */

private val BaseTypography = Typography()

private fun TextStyle.arvex(
    size: TextUnit,
    lineHeight: TextUnit,
    weight: FontWeight = FontWeight.Normal,
): TextStyle = copy(fontSize = size, lineHeight = lineHeight, fontWeight = weight)

val ArvexTypography: Typography = Typography(
    displayLarge = BaseTypography.displayLarge.arvex(57.sp, 64.sp),
    displayMedium = BaseTypography.displayMedium.arvex(45.sp, 52.sp),
    displaySmall = BaseTypography.displaySmall.arvex(36.sp, 44.sp),

    headlineLarge = BaseTypography.headlineLarge.arvex(32.sp, 40.sp),
    headlineMedium = BaseTypography.headlineMedium.arvex(28.sp, 36.sp),
    headlineSmall = BaseTypography.headlineSmall.arvex(24.sp, 32.sp),

    titleLarge = BaseTypography.titleLarge.arvex(22.sp, 28.sp, FontWeight.Medium),
    titleMedium = BaseTypography.titleMedium.arvex(16.sp, 24.sp, FontWeight.Medium),
    titleSmall = BaseTypography.titleSmall.arvex(14.sp, 20.sp, FontWeight.Medium),

    bodyLarge = BaseTypography.bodyLarge.arvex(16.sp, 24.sp),
    bodyMedium = BaseTypography.bodyMedium.arvex(14.sp, 20.sp),
    bodySmall = BaseTypography.bodySmall.arvex(12.sp, 16.sp),

    labelLarge = BaseTypography.labelLarge.arvex(14.sp, 20.sp, FontWeight.Medium),
    labelMedium = BaseTypography.labelMedium.arvex(12.sp, 16.sp, FontWeight.Medium),
    labelSmall = BaseTypography.labelSmall.arvex(11.sp, 16.sp, FontWeight.Medium),
)
