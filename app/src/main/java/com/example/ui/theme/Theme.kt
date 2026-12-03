package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val FiberClashColorScheme = darkColorScheme(
    primary = GoldMid,
    onPrimary = Color.Black,
    secondary = BlueMid,
    onSecondary = Color.White,
    tertiary = DbmPink,
    onTertiary = Color.White,
    background = RoyalPurpleBg,
    onBackground = Color.White,
    surface = RoyalIndigoBar,
    onSurface = Color.White,
    surfaceVariant = Color(0xFF203449),
    onSurfaceVariant = Color(0xFFD1D5DB),
    error = RedMid,
    onError = Color.White,
)

@Composable
fun FiberClashTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = FiberClashColorScheme,
        typography = FiberClashTypography,
        content = content
    )
}
