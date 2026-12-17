package com.chefos.app.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chefos.app.ui.theme.Champagne
import com.chefos.app.ui.theme.Ink
import com.chefos.app.ui.theme.Panel
import com.chefos.app.ui.theme.TextMuted

private data class NavDestination(
    val route: String,
    val label: String,
    val symbol: String
)

private val destinations = listOf(
    NavDestination("Overview", "Ringkasan", "⌂"),
    NavDestination("Recipes", "Resep", "◈"),
    NavDestination("Inventory", "Stok", "▤"),
    NavDestination("Tasks", "Tugas", "✓"),
    NavDestination("Reports", "Laporan", "▥")
)

@Composable
fun ChefBottomBar(selected: String, onSelect: (String) -> Unit) {
    NavigationBar(
        modifier = Modifier.fillMaxWidth(),
        containerColor = Panel,
        contentColor = Champagne,
        tonalElevation = 0.dp
    ) {
        destinations.forEach { destination ->
            val active = selected == destination.route
            NavigationBarItem(
                modifier = Modifier.testTag("nav_${destination.route}"),
                selected = active,
                onClick = { onSelect(destination.route) },
                icon = {
                    Text(
                        destination.symbol,
                        fontSize = 19.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                    )
                },
                label = {
                    Text(
                        destination.label,
                        fontSize = 10.sp,
                        maxLines = 1,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                    )
                },
                alwaysShowLabel = true,
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Ink,
                    selectedTextColor = Champagne,
                    indicatorColor = Champagne,
                    unselectedIconColor = TextMuted,
                    unselectedTextColor = TextMuted
                )
            )
        }
    }
}
