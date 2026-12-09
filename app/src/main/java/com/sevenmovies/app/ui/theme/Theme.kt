package com.sevenmovies.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val SevenDarkColorScheme = darkColorScheme(
    primary = SevenColors.Paper,
    onPrimary = SevenColors.OnPaper,
    secondary = SevenColors.Accent,
    onSecondary = SevenColors.OnPaper,
    tertiary = SevenColors.Amber,
    background = SevenColors.Bg,
    onBackground = SevenColors.Paper,
    surface = SevenColors.Surface1,
    onSurface = SevenColors.Paper,
    surfaceVariant = SevenColors.Surface2,
    onSurfaceVariant = SevenColors.Ink2,
    outline = SevenColors.Hairline,
    outlineVariant = SevenColors.HairlineStrong,
    error = SevenColors.BadRed
)

@Composable
fun SevenMoviesTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SevenDarkColorScheme,
        typography = SevenTypography,
        content = content
    )
}
