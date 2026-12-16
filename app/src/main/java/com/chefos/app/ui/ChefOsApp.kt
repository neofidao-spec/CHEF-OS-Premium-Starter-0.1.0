package com.chefos.app.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.chefos.app.data.IngredientDao
import com.chefos.app.ui.components.ChefBottomBar
import com.chefos.app.ui.screens.DashboardScreen
import com.chefos.app.ui.screens.IngredientsScreen
import com.chefos.app.ui.screens.PlaceholderScreen

@Composable
fun ChefOsApp(ingredientDao: IngredientDao) {
    var selected by remember { mutableStateOf("Overview") }
    val ingredientCount by ingredientDao.observeCount().collectAsState(initial = 0)
    Scaffold(
        containerColor = androidx.compose.material3.MaterialTheme.colorScheme.background,
        bottomBar = { ChefBottomBar(selected = selected, onSelect = { selected = it }) }
    ) { padding ->
        when (selected) {
            "Overview" -> DashboardScreen(ingredientCount = ingredientCount, modifier = Modifier.padding(padding))
            "Inventory" -> IngredientsScreen(dao = ingredientDao, modifier = Modifier.padding(padding))
            else -> PlaceholderScreen(title = selected, modifier = Modifier.padding(padding))
        }
    }
}
