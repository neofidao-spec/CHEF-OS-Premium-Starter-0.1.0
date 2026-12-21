package com.chefos.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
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
    modifier: Modifier = Modifier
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

    ScreenList(modifier) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ExecutiveHero(
                    title = "Ringkasan dapur",
                    subtitle = "${Input.displayDate(today)} • ${user.name}",
                    identity = user.role.label
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { changingPin = true }) { Text("Ganti PIN", color = Champagne) }
                    TextButton(onClick = onLogout) { Text("Keluar", color = TextMuted) }
                }
            }
        }
        item { SectionTitle("AKSES CEPAT") }
        item {
            ShortcutRow(
                items = listOf(
                    Triple("Resep", "Resep standar dan biaya per porsi", Icons.Outlined.MenuBook),
                    Triple("Stok", "Bahan, batch, dan penugasan", Icons.Outlined.Inventory2),
                    Triple("Laporan", if (finance) "Analitik dan penjualan" else "Laporan operasional", Icons.Outlined.Description)
                ),
                tags = mapOf(
                    "Resep" to "shortcut_resep",
                    "Stok" to "shortcut_stok",
                    "Laporan" to "shortcut_reports"
                ),
                onClick = { route ->
                    when (route) {
                        "Resep" -> onOpen("Recipes")
                        "Stok" -> onOpen("Inventory")
                        "Laporan" -> onOpen("Reports")
                        else -> onOpen("Tasks")
                    }
                }
            )
        }
        item { SectionTitle("IKHTISAR DAPUR") }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard(
                    label = "Bahan baku",
                    value = ingredients.size.toString(),
                    note = "Master data terdaftar",
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    label = "Resep standar",
                    value = recipes.size.toString(),
                    note = "Resep tersimpan",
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
        item { SectionTitle("TINDAKAN YANG PERLU DIPERHATIKAN") }
        item {
            InfoCard(
                title = "Kondisi persediaan",
                lines = listOf(
                    "${lowStock.size} bahan berada di bawah par level",
                    "${expiring.size} batch kedaluwarsa dalam 7 hari atau sudah lewat"
                ),
                badge = if (lowStock.isNotEmpty() || expiring.isNotEmpty()) "PERLU CEK" else "TERKENDALI",
                badgeColor = if (lowStock.isNotEmpty() || expiring.isNotEmpty()) Warning else Positive
            )
        }
        item {
            InfoCard(
                title = "Tugas operasional",
                lines = listOf(
                    if (openTasks == 0) "Semua tugas sudah diselesaikan" else "$openTasks tugas belum selesai",
                    if (pendingWaste == 0) "Tidak ada pengajuan waste menunggu" else "$pendingWaste pengajuan waste menunggu keputusan"
                ),
                badge = if (openTasks + pendingWaste > 0) "TINDAKAN" else "AMAN",
                badgeColor = if (openTasks + pendingWaste > 0) Warning else Positive
            )
        }
        item {
            HelperCard(
                title = "Data dan keselamatan",
                text = "Semua data tersimpan di ponsel. Riwayat mencatat siapa yang menulis dan kapan. " +
                    "Data bisa diekspor atau dibulatkan melalui Laporan, dan backup dapat dienkripsi dengan kata sandi."
            )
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
