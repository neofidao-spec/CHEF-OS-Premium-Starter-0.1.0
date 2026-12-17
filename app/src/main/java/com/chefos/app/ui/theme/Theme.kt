package com.chefos.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val ChefDarkColors = darkColorScheme(
    primary = Champagne,
    onPrimary = Ink,
    primaryContainer = PanelElevated,
    onPrimaryContainer = ChampagneSoft,
    secondary = ChampagneSoft,
    onSecondary = Ink,
    secondaryContainer = PanelElevated,
    onSecondaryContainer = ChampagneSoft,
    tertiary = Positive,
    onTertiary = Ink,
    background = Ink,
    onBackground = TextPrimary,
    surface = Panel,
    onSurface = TextPrimary,
    surfaceVariant = PanelElevated,
    onSurfaceVariant = TextMuted,
    surfaceContainerLowest = Ink,
    surfaceContainerLow = Panel,
    surfaceContainer = Panel,
    surfaceContainerHigh = PanelElevated,
    surfaceContainerHighest = PanelElevated,
    outline = OutlineSubtle,
    outlineVariant = OutlineSubtle,
    error = Negative,
    onError = Ink
)

@Composable
fun ChefOSTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ChefDarkColors,
        typography = ChefTypography,
        content = content
    )
}
