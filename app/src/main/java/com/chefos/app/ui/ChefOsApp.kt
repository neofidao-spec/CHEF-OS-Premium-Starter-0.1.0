package com.chefos.app.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.chefos.app.ui.components.ChefBottomBar
import com.chefos.app.ui.screens.DashboardScreen
import com.chefos.app.ui.screens.PlaceholderScreen

private val destinations = listOf("Overview", "Recipes", "Inventory", "Tasks", "Reports")

@Composable
fun ChefOsApp() {
    var selected by remember { mutableStateOf("Overview") }
    Scaffold(
        containerColor = androidx.compose.material3.MaterialTheme.colorScheme.background,
        bottomBar = { ChefBottomBar(selected = selected, onSelect = { selected = it }) }
    ) { padding ->
        when (selected) {
            "Overview" -> DashboardScreen(Modifier.padding(padding))
            else -> PlaceholderScreen(title = selected, modifier = Modifier.padding(padding))
        }
    }
}
