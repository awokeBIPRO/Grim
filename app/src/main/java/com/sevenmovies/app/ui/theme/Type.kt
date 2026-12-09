package com.sevenmovies.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.sevenmovies.app.R

val SpaceGroteskFont = FontFamily(
    Font(R.font.space_grotesk_regular, FontWeight.Normal),
    Font(R.font.space_grotesk_medium, FontWeight.Medium),
    Font(R.font.space_grotesk_semibold, FontWeight.SemiBold),
    Font(R.font.space_grotesk_bold, FontWeight.Bold),
    Font(R.font.space_grotesk_bold, FontWeight.ExtraBold)
)

val ManropeFont = FontFamily(
    Font(R.font.manrope_regular, FontWeight.Normal),
    Font(R.font.manrope_medium, FontWeight.Medium),
    Font(R.font.manrope_semibold, FontWeight.SemiBold),
    Font(R.font.manrope_bold, FontWeight.Bold),
    Font(R.font.manrope_extrabold, FontWeight.ExtraBold)
)

val DmMonoFont = FontFamily(
    Font(R.font.dm_mono_regular, FontWeight.Normal),
    Font(R.font.dm_mono_medium, FontWeight.Medium)
)

// Exact CSS typography tokens from 65492e43c4686b8b.css:
// --type-display: 500 clamp(54px,7.4vw,112px)/.88 var(--font-display); --track-display: -.075em
// --type-display-sm: 500 clamp(30px,3.6vw,48px)/.94 var(--font-display)
// --type-title: 500 clamp(22px,2.4vw,30px)/1.05 var(--font-display)
// --type-subtitle: 600 15px/1.3 var(--font-display)
// --type-body: 400 14px/1.7 var(--font-body)
// --type-body-sm: 400 12.5px/1.6 var(--font-body)
// --type-eyebrow: 400 11px/1 var(--font-mono); --track-eyebrow: .16em
// --type-mono: 400 11px/1.5 var(--font-mono)
val SevenTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = SpaceGroteskFont,
        fontWeight = FontWeight.Medium,
        fontSize = 48.sp,
        lineHeight = 42.2.sp,
        letterSpacing = (-0.075).em,
        color = SevenColors.Paper
    ),
    displaySmall = TextStyle(
        fontFamily = SpaceGroteskFont,
        fontWeight = FontWeight.Medium,
        fontSize = 30.sp,
        lineHeight = 28.2.sp,
        letterSpacing = (-0.075).em,
        color = SevenColors.Paper
    ),
    headlineMedium = TextStyle(
        fontFamily = SpaceGroteskFont,
        fontWeight = FontWeight.Medium,
        fontSize = 22.sp,
        lineHeight = 23.1.sp,
        letterSpacing = (-0.045).em,
        color = SevenColors.Paper
    ),
    titleMedium = TextStyle(
        fontFamily = SpaceGroteskFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 19.5.sp,
        letterSpacing = (-0.02).em,
        color = SevenColors.Paper
    ),
    bodyLarge = TextStyle(
        fontFamily = ManropeFont,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 23.8.sp,
        color = SevenColors.Ink2
    ),
    bodyMedium = TextStyle(
        fontFamily = ManropeFont,
        fontWeight = FontWeight.Normal,
        fontSize = 12.5.sp,
        lineHeight = 20.sp,
        color = SevenColors.Ink2
    ),
    labelSmall = TextStyle(
        fontFamily = DmMonoFont,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        lineHeight = 11.sp,
        letterSpacing = 0.16.em,
        color = SevenColors.Muted
    ),
    labelMedium = TextStyle(
        fontFamily = DmMonoFont,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.5.sp,
        color = SevenColors.Ink2
    )
)
