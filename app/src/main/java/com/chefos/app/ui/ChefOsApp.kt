package com.chefos.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import com.chefos.app.data.BackupManager
import com.chefos.app.data.KitchenRepository
import com.chefos.app.ui.components.ChefBottomBar
import com.chefos.app.ui.components.SectionTabs
import com.chefos.app.ui.screens.*

@Composable
fun ChefOsApp(
    repo: KitchenRepository,
    backup: BackupManager,
    initialActor: String,
    saveActor: (String) -> Unit
) {
    var selected by rememberSaveable { mutableStateOf("Overview") }
    var inventoryTab by rememberSaveable { mutableStateOf(0) }
    var taskTab by rememberSaveable { mutableStateOf(0) }
    var actor by rememberSaveable { mutableStateOf(initialActor) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = { ChefBottomBar(selected = selected, onSelect = { selected = it }) }
    ) { padding ->
        Column(Modifier.padding(padding)) {
            when (selected) {
                "Overview" -> DashboardScreen(repo, actor, { actor = it; saveActor(it) })
                "Recipes" -> RecipesScreen(repo)
                "Inventory" -> {
                    SectionTabs(listOf("Bahan", "Stok", "Pembelian"), inventoryTab) { inventoryTab = it }
                    when (inventoryTab) {
                        0 -> IngredientsScreen(repo)
                        1 -> StockScreen(repo)
                        else -> PurchasingScreen(repo)
                    }
                }
                "Tasks" -> {
                    SectionTabs(listOf("Tugas", "Produksi", "Safety", "Waste"), taskTab) { taskTab = it }
                    when (taskTab) {
                        0 -> TaskListScreen(repo)
                        1 -> ProductionScreen(repo)
                        2 -> FoodSafetyScreen(repo)
                        else -> WasteScreen(repo)
                    }
                }
                else -> ReportsScreen(repo, backup)
            }
        }
    }
}
