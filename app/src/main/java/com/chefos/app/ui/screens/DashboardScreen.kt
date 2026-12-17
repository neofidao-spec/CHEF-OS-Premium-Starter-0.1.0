package com.chefos.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chefos.app.data.AuthRepository
import com.chefos.app.data.KitchenRepository
import com.chefos.app.data.Summaries
import com.chefos.app.data.WasteStatus
import com.chefos.app.domain.auth.Permission
import com.chefos.app.domain.auth.UserSession
import com.chefos.app.domain.common.Input
import com.chefos.app.ui.components.*
import com.chefos.app.ui.theme.*

@Composable
fun DashboardScreen(
    repo: KitchenRepository,
    auth: AuthRepository,
    user: UserSession,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ingredients = rememberList(repo) { repo.ingredients.observeAll() }
    val recipes = rememberList(repo) { repo.kitchen.observeRecipes() }
    val items = rememberList(repo) { repo.kitchen.observeRecipeItems() }
    val batches = rememberList(repo) { repo.kitchen.observeBatches() }
    val movements = rememberList(repo) { repo.kitchen.observeMovements(1) }
    val waste = rememberList(repo) { repo.kitchen.observeWaste() }
    val byId = ingredients.associateBy { it.id }
    val foodCosts = recipes.mapNotNull { Summaries.recipeCost(it, items, byId)?.foodCostPercent?.toDouble() }
    var changingPin by remember { mutableStateOf(false) }

    ScreenList(modifier) {
        item {
            Column {
                Text("CHEF OS", color = Champagne, fontSize = 12.sp, letterSpacing = 3.sp)
                Text("Kitchen overview", color = TextPrimary, fontSize = 26.sp)
                Text("${user.name} • ${user.role.label}", color = TextMuted, fontSize = 12.sp)
            }
        }
        item {
            Row {
                TextButton(onClick = onLogout) { Text("Keluar") }
                TextButton(onClick = { changingPin = true }) { Text("Ganti PIN") }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard("Ingredients", ingredients.size.toString(), "Saved on this device", true, Modifier.weight(1f))
                MetricCard("Recipes", recipes.size.toString(), "Standard recipes", true, Modifier.weight(1f))
            }
        }
        if (user.can(Permission.VIEW_FINANCE)) item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard(
                    "Food cost (teoretis)",
                    if (foodCosts.isEmpty()) "—" else "${Input.quantity(Math.round(foodCosts.average() * 10) / 10.0)}%",
                    if (foodCosts.isEmpty()) "Needs selling prices" else "Rata-rata ${foodCosts.size} resep",
                    true, Modifier.weight(1f)
                )
                MetricCard(
                    "Stock value (aktual)",
                    if (batches.isEmpty()) "—" else Input.rupiah(Summaries.stockValue(batches)),
                    movements.firstOrNull()?.let { "Update ${formatTime(it.atEpochMillis)}" } ?: "Needs stock movements",
                    true, Modifier.weight(1f)
                )
            }
        }
        item { SectionTitle("PERHATIAN") }
        item {
            val low = Summaries.belowPar(ingredients, batches).size
            val expiring = Summaries.expiring(batches, repo.today()).size
            InfoCard(
                "Stok",
                listOf("$low bahan di bawah par", "$expiring batch kedaluwarsa dalam 7 hari atau sudah lewat"),
                badge = if (low + expiring > 0) "CEK" else "AMAN",
                badgeColor = if (low + expiring > 0) Warning else Positive
            )
        }
        val pending = waste.count { it.status == WasteStatus.PENDING }
        if (pending > 0) item {
            InfoCard("Waste menunggu persetujuan", listOf("$pending pengajuan di Tasks → Waste"), badge = "CEK", badgeColor = Warning)
        }
    }

    if (changingPin) {
        var pin by remember { mutableStateOf("") }
        var repeat by remember { mutableStateOf("") }
        FormDialog("Ganti PIN", { changingPin = false }, {
            require(pin == repeat) { "PIN tidak sama." }
            auth.setPin(user.userId, pin)
        }) {
            Field(pin, { pin = it }, "PIN baru (6–8 digit)", secret = true)
            Field(repeat, { repeat = it }, "Ulangi PIN baru", secret = true)
        }
    }
}
