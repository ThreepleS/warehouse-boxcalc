package com.warehouse.boxcalc.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val NothingDarkColorScheme =
  darkColorScheme(
    primary = NothingWhite,
    onPrimary = NothingBlack,
    primaryContainer = NothingSurfaceElevated,
    onPrimaryContainer = NothingWhite,
    secondary = NothingRed,
    onSecondary = NothingWhite,
    secondaryContainer = NothingRedContainer,
    onSecondaryContainer = NothingWhite,
    background = NothingBlack,
    onBackground = NothingWhite,
    surface = NothingSurface,
    onSurface = NothingWhite,
    surfaceVariant = NothingSurfaceElevated,
    onSurfaceVariant = NothingTextSecondary,
    outline = NothingBorder,
    outlineVariant = NothingBorderActive,
    error = NothingRed,
    onError = NothingWhite,
  )

@Composable
fun BoxCalcTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = NothingDarkColorScheme,
    typography = Typography,
    content = content,
  )
}
