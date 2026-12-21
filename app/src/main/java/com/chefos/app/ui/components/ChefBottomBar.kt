package com.chefos.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.chefos.app.ui.theme.Champagne
import com.chefos.app.ui.theme.Ink
import com.chefos.app.ui.theme.OutlineSubtle
import com.chefos.app.ui.theme.Panel
import com.chefos.app.ui.theme.TextMuted

private data class NavDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
)

private val destinations = listOf(
    NavDestination("Overview", "Ringkasan", Icons.Outlined.BarChart),
    NavDestination("Recipes", "Resep", Icons.Outlined.MenuBook),
    NavDestination("Inventory", "Stok", Icons.Outlined.Inventory2),
    NavDestination("Tasks", "Tugas", Icons.Outlined.TaskAlt),
    NavDestination("Reports", "Laporan", Icons.Outlined.Description)
)

@Composable
fun ChefBottomBar(selected: String, onSelect: (String) -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Panel,
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        border = BorderStroke(1.dp, OutlineSubtle)
    ) {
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
                        Icon(
                            destination.icon,
                            contentDescription = destination.label,
                            modifier = Modifier.size(if (active) 23.dp else 22.dp)
                        )
                    },
                    label = {
                        Text(
                            destination.label,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    alwaysShowLabel = true,
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Ink,
                        selectedTextColor = Champagne,
                        indicatorColor = Champagne.copy(alpha = 0.20f),
                        unselectedIconColor = TextMuted,
                        unselectedTextColor = TextMuted
                    )
                )
            }
        }
    }
}
