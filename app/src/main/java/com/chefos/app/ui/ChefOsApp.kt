package com.chefos.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import com.chefos.app.data.AuthRepository
import com.chefos.app.data.BackupManager
import com.chefos.app.data.KitchenRepository
import com.chefos.app.domain.auth.Permission
import com.chefos.app.domain.auth.UserSession
import com.chefos.app.ui.components.ChefBottomBar
import com.chefos.app.ui.components.SectionTabs
import com.chefos.app.ui.screens.*

@Composable
fun ChefOsApp(
    repo: KitchenRepository,
    auth: AuthRepository,
    backup: BackupManager,
    user: UserSession,
    onLogout: () -> Unit,
    onOpen: (String) -> Unit,
    initialRoute: String = "Overview"
) {
    var selected by rememberSaveable(initialRoute) { mutableStateOf(initialRoute) }
    var inventoryTab by rememberSaveable { mutableStateOf(0) }
    var taskTab by rememberSaveable { mutableStateOf(0) }
    var reportTab by rememberSaveable { mutableStateOf(0) }

    // Bottom bar and shortcuts go through one place, so the saved route never goes stale.
    val go: (String) -> Unit = { selected = it; onOpen(it) }

    BackHandler(enabled = selected != "Overview") { go("Overview") }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = { ChefBottomBar(selected = selected, onSelect = go) }
    ) { padding ->
        Column(Modifier.padding(padding)) {
            when (selected) {
                "Overview" -> DashboardScreen(repo, auth, user, onLogout, go, onTeam = { taskTab = 4; go("Tasks") })
                "Recipes" -> RecipesScreen(repo, user)
                "Inventory" -> {
                    SectionTabs(listOf("Bahan", "Stok", "Pembelian"), inventoryTab) { inventoryTab = it }
                    when (inventoryTab) {
                        0 -> IngredientsScreen(repo, user)
                        1 -> StockScreen(repo, user)
                        else -> PurchasingScreen(repo, user)
                    }
                }
                "Tasks" -> {
                    SectionTabs(listOf("Tugas", "Produksi", "Keamanan", "Terbuang", "Tim"), taskTab) { taskTab = it }
                    when (taskTab) {
                        0 -> TaskListScreen(repo)
                        1 -> ProductionScreen(repo, user)
                        2 -> FoodSafetyScreen(repo)
                        3 -> WasteScreen(repo, user)
                        else -> TeamScreen(repo, auth, user)
                    }
                }
                else -> {
                    // Sales and margins are financial data, hidden from staff.
                    val finance = user.can(Permission.VIEW_FINANCE)
                    if (finance) SectionTabs(listOf("Operasional", "Penjualan", "Kinerja"), reportTab) { reportTab = it }
                    when (if (finance) reportTab else 0) {
                        0 -> ReportsScreen(repo, backup, user, onLogout)
                        1 -> SalesScreen(repo)
                        else -> PerformanceScreen(repo)
                    }
                }
            }
        }
    }
}
