package com.chefos.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

/**
 * Status colours, one value per theme so text stays readable on light and dark surfaces.
 * Everything else comes from MaterialTheme.colorScheme.
 */
val Positive: Color
    @Composable @ReadOnlyComposable get() = if (isSystemInDarkTheme()) Color(0xFF93CBA6) else Color(0xFF2E6B45)
val Warning: Color
    @Composable @ReadOnlyComposable get() = if (isSystemInDarkTheme()) Color(0xFFE9BE77) else Color(0xFF855600)
val Negative: Color
    @Composable @ReadOnlyComposable get() = if (isSystemInDarkTheme()) Color(0xFFF2A59D) else Color(0xFFA8322B)
val Info: Color
    @Composable @ReadOnlyComposable get() = if (isSystemInDarkTheme()) Color(0xFF9CC0E2) else Color(0xFF2C5F8A)
val Neutral: Color
    @Composable @ReadOnlyComposable get() = if (isSystemInDarkTheme()) Color(0xFFB9C2BD) else Color(0xFF55605A)
