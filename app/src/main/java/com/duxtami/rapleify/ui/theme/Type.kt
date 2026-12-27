package com.duxtami.rapleify.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.duxtami.rapleify.R

/**
 * Bundled Google Sans Flex typeface (SIL Open Font License) providing consistent, crisp
 * first-party Android typography across all OEM ROMs including Nothing OS.
 */
val GoogleSansFlex = FontFamily(
    Font(resId = R.font.google_sans_flex_regular, weight = FontWeight.Normal),
    Font(resId = R.font.google_sans_flex_medium, weight = FontWeight.Medium),
    Font(resId = R.font.google_sans_flex_semibold, weight = FontWeight.SemiBold),
    Font(resId = R.font.google_sans_flex_bold, weight = FontWeight.Bold)
)

@OptIn(ExperimentalTextApi::class)
private fun interFont(weight: FontWeight) = Font(
    resId = R.font.inter_variable,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight))
)

val Inter = FontFamily(
    interFont(FontWeight.Normal),
    interFont(FontWeight.Medium),
    interFont(FontWeight.SemiBold),
    interFont(FontWeight.Bold)
)

// LastWave-iOS WaveType.swift. The bundled OFL subset has ROND fixed at 100.
@OptIn(ExperimentalTextApi::class)
private fun roundedFont(weight: Int, width: Float, opticalSize: Float, role: FontWeight = FontWeight(weight)) = Font(
    resId = R.font.lastwave_rounded,
    weight = role,
    variationSettings = FontVariation.Settings(
        FontVariation.weight(weight),
        FontVariation.width(width),
        FontVariation.Setting("opsz", opticalSize)
    )
)

// Keep Rapleify's sizes and line heights. Lists and running text use a plain text face.
internal fun lastWaveTypography(): Typography = with(rapleifyTypography(Inter)) {
    fun TextStyle.rounded(weight: Int, width: Float, opticalSize: Float) = copy(
        fontFamily = FontFamily(roundedFont(weight, width, opticalSize)),
        fontWeight = FontWeight(weight),
        letterSpacing = 0.sp
    )

    // Tab and segmented labels request Medium when idle and SemiBold when selected.
    val controls = FontFamily(
        roundedFont(620, 100f, 14f, FontWeight.Medium),
        roundedFont(660, 102f, 17f, FontWeight.SemiBold),
        roundedFont(700, 102f, 20f, FontWeight.Bold)
    )
    copy(
        displayLarge = displayLarge.rounded(800, 112f, 54f),
        displayMedium = displayMedium.rounded(760, 108f, 32f),
        displaySmall = displaySmall.rounded(760, 108f, 32f),
        headlineLarge = headlineLarge.rounded(760, 108f, 32f),
        headlineMedium = headlineMedium.rounded(720, 104f, 24f),
        headlineSmall = headlineSmall.rounded(700, 102f, 20f),
        titleLarge = titleLarge.rounded(700, 102f, 20f),
        titleMedium = titleMedium.copy(letterSpacing = (-0.015).em),
        titleSmall = titleSmall.copy(letterSpacing = (-0.01).em),
        bodyLarge = bodyLarge.copy(letterSpacing = (-0.02).em),
        bodyMedium = bodyMedium.copy(letterSpacing = (-0.01).em),
        bodySmall = bodySmall.copy(letterSpacing = 0.sp),
        labelLarge = labelLarge.copy(fontFamily = controls, letterSpacing = 0.sp),
        labelMedium = labelMedium.copy(fontFamily = controls, letterSpacing = 0.sp),
        labelSmall = labelSmall.copy(fontFamily = controls, letterSpacing = 0.sp)
    )
}

fun rapleifyTypography(family: FontFamily) = Typography(
    displayLarge = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.SemiBold,
        fontSize = 44.sp,
        lineHeight = 50.sp,
        letterSpacing = (-0.5).sp
    ),
    displayMedium = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.SemiBold,
        fontSize = 36.sp,
        lineHeight = 42.sp,
        letterSpacing = (-0.3).sp
    ),
    displaySmall = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.SemiBold,
        fontSize = 32.sp,
        lineHeight = 38.sp
    ),
    headlineLarge = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.4).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.2).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.1).sp
    ),
    titleLarge = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.sp
    ),
    titleMedium = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp
    ),
    titleSmall = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.05.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.1.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.15.sp
    ),
    bodySmall = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp
    ),
    labelLarge = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.3.sp
    ),
    labelSmall = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.4.sp
    )
)
