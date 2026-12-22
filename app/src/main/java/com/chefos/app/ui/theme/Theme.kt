package com.chefos.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Warm off-white and soft sage by day, muted green-charcoal by night. Follows the phone setting. */
private val ChefLightColors = lightColorScheme(
    primary = Color(0xFF2F6B55),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD7EBDF),
    onPrimaryContainer = Color(0xFF123A2A),
    secondary = Color(0xFF2F6B55),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD7EBDF),
    onSecondaryContainer = Color(0xFF123A2A),
    tertiary = Color(0xFF2F6B55),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF6F5F0),
    onBackground = Color(0xFF1F2623),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1F2623),
    surfaceVariant = Color(0xFFECEBE4),
    onSurfaceVariant = Color(0xFF525D57),
    surfaceContainerLowest = Color(0xFFF6F5F0),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFFFFFFF),
    surfaceContainerHighest = Color(0xFFECEBE4),
    outline = Color(0xFF7A837D),
    outlineVariant = Color(0xFFDEDCD3),
    error = Color(0xFFA8322B),
    onError = Color(0xFFFFFFFF)
)

private val ChefDarkColors = darkColorScheme(
    primary = Color(0xFF8FD0B0),
    onPrimary = Color(0xFF0B2A1E),
    primaryContainer = Color(0xFF254A3A),
    onPrimaryContainer = Color(0xFFC9EDDA),
    secondary = Color(0xFF8FD0B0),
    onSecondary = Color(0xFF0B2A1E),
    secondaryContainer = Color(0xFF254A3A),
    onSecondaryContainer = Color(0xFFC9EDDA),
    tertiary = Color(0xFF8FD0B0),
    onTertiary = Color(0xFF0B2A1E),
    background = Color(0xFF141917),
    onBackground = Color(0xFFE8ECE9),
    surface = Color(0xFF1C2320),
    onSurface = Color(0xFFE8ECE9),
    surfaceVariant = Color(0xFF27302C),
    onSurfaceVariant = Color(0xFFAEB9B3),
    surfaceContainerLowest = Color(0xFF141917),
    surfaceContainerLow = Color(0xFF1C2320),
    surfaceContainer = Color(0xFF1C2320),
    surfaceContainerHigh = Color(0xFF1C2320),
    surfaceContainerHighest = Color(0xFF27302C),
    outline = Color(0xFF79857F),
    outlineVariant = Color(0xFF323C37),
    error = Color(0xFFF2A59D),
    onError = Color(0xFF3A0D09)
)

@Composable
fun ChefOSTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) ChefDarkColors else ChefLightColors,
        typography = ChefTypography,
        content = content
    )
}
