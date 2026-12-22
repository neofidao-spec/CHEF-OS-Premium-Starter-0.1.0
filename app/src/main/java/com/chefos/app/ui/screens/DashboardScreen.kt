package com.chefos.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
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
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier,
    onTeam: () -> Unit = {}
) {
    val ingredients = rememberList(repo) { repo.ingredients.observeAll() }
    val recipes = rememberList(repo) { repo.kitchen.observeRecipes() }
    val recipeItems = rememberList(repo) { repo.kitchen.observeRecipeItems() }
    val batches = rememberList(repo) { repo.kitchen.observeBatches() }
    val movements = rememberList(repo) { repo.kitchen.observeMovements(1) }
    val waste = rememberList(repo) { repo.kitchen.observeWaste() }
    val tasks = rememberList(repo) { repo.kitchen.observeTasks() }
    val byId = ingredients.associateBy { it.id }
    val foodCosts = recipes.mapNotNull {
        Summaries.recipeCost(it, recipeItems, byId)?.foodCostPercent?.toDouble()
    }
    val lowStock = Summaries.belowPar(ingredients, batches)
    val expiring = Summaries.expiring(batches, repo.today())
    val pendingWaste = waste.count { it.status == WasteStatus.PENDING }
    val openTasks = tasks.count { it.completedAtEpochMillis == null }
    val finance = user.can(Permission.VIEW_FINANCE)
    var changingPin by remember { mutableStateOf(false) }
    val today = repo.today()

    val stockAlert = lowStock.isNotEmpty() || expiring.isNotEmpty()
    val taskAlert = openTasks + pendingWaste > 0

    ScreenList(modifier) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Header("Ringkasan dapur", "Halo, ${user.name} • ${user.role.label} • ${Input.displayDate(today)}")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (user.can(Permission.MANAGE_USERS)) TextButton(onClick = onTeam) { Text("Kelola tim") }
                    TextButton(onClick = { changingPin = true }) { Text("Ganti PIN") }
                    TextButton(onClick = onLogout) { Text("Keluar") }
                }
            }
        }
        item { SectionTitle("Perlu perhatian") }
        item {
            InfoCard(
                title = "Stok bahan",
                lines = listOf(
                    "${lowStock.size} bahan di bawah stok minimum",
                    "${expiring.size} batch kedaluwarsa ≤ 7 hari atau sudah lewat"
                ),
                badge = if (stockAlert) "Perlu cek" else "Aman",
                badgeColor = if (stockAlert) Warning else Positive,
                onClick = { onOpen("Inventory") }
            )
        }
        item {
            InfoCard(
                title = "Tugas hari ini",
                lines = listOf(
                    if (openTasks == 0) "Semua tugas sudah selesai" else "$openTasks tugas belum selesai",
                    if (pendingWaste == 0) "Tidak ada bahan terbuang menunggu persetujuan" else "$pendingWaste laporan terbuang menunggu persetujuan"
                ),
                badge = if (taskAlert) "Kerjakan" else "Aman",
                badgeColor = if (taskAlert) Warning else Positive,
                onClick = { onOpen("Tasks") }
            )
        }
        item { SectionTitle("Menu cepat") }
        item {
            ShortcutRow(
                items = listOf(
                    Triple("Resep", "Biaya per porsi", Icons.Outlined.MenuBook),
                    Triple("Stok", "Bahan dan pembelian", Icons.Outlined.Inventory2),
                    Triple("Tugas", "Prep dan produksi", Icons.Outlined.TaskAlt),
                    Triple("Laporan", if (finance) "Penjualan dan kinerja" else "Operasional", Icons.Outlined.Assessment)
                ),
                tags = mapOf(
                    "Resep" to "shortcut_resep",
                    "Stok" to "shortcut_stok",
                    "Laporan" to "shortcut_reports"
                ),
                onClick = { label ->
                    onOpen(
                        when (label) {
                            "Resep" -> "Recipes"
                            "Stok" -> "Inventory"
                            "Laporan" -> "Reports"
                            else -> "Tasks"
                        }
                    )
                }
            )
        }
        item { SectionTitle("Angka penting") }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard(
                    label = "Bahan baku",
                    value = ingredients.size.toString(),
                    note = "Terdaftar",
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    label = "Resep standar",
                    value = recipes.size.toString(),
                    note = "Tersimpan",
                    modifier = Modifier.weight(1f)
                )
            }
        }
        if (finance) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricCard(
                        label = "Food cost rata-rata",
                        value = if (foodCosts.isEmpty()) "—" else Input.percent(foodCosts.average()),
                        note = if (foodCosts.isEmpty()) "Lengkapi harga jual resep" else "Dari ${foodCosts.size} resep",
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        label = "Nilai persediaan",
                        value = if (batches.isEmpty()) "—" else Input.rupiah(Summaries.stockValue(batches)),
                        note = movements.firstOrNull()?.let { "Update ${formatTime(it.atEpochMillis)}" } ?: "Belum ada mutasi stok",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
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
