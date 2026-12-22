package com.chefos.app.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag

private data class NavDestination(val route: String, val label: String, val icon: ImageVector)

private val destinations = listOf(
    NavDestination("Overview", "Beranda", Icons.Outlined.Home),
    NavDestination("Recipes", "Resep", Icons.Outlined.MenuBook),
    NavDestination("Inventory", "Stok", Icons.Outlined.Inventory2),
    NavDestination("Tasks", "Tugas", Icons.Outlined.TaskAlt),
    NavDestination("Reports", "Laporan", Icons.Outlined.Assessment)
)

@Composable
fun ChefBottomBar(selected: String, onSelect: (String) -> Unit) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
        destinations.forEach { destination ->
            NavigationBarItem(
                modifier = Modifier.testTag("nav_${destination.route}"),
                selected = selected == destination.route,
                onClick = { onSelect(destination.route) },
                // The visible label already names the destination for screen readers.
                icon = { Icon(destination.icon, contentDescription = null) },
                label = { Text(destination.label, style = MaterialTheme.typography.labelSmall, maxLines = 1) }
            )
        }
    }
}
