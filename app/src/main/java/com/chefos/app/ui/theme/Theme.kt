package com.chefos.app.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

private val ChefDarkColors = darkColorScheme(
    primary = Champagne,
    onPrimary = Ink,
    secondary = ChampagneSoft,
    background = Ink,
    onBackground = TextPrimary,
    surface = Panel,
    onSurface = TextPrimary,
    surfaceVariant = PanelElevated,
    onSurfaceVariant = TextMuted
)

@Composable
fun ChefOSTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = ChefDarkColors, content = content)
}
