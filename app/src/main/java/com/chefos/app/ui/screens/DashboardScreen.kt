package com.chefos.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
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

    ScreenList(modifier) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    "CHEF OS  /  CONTROL CENTER",
                    color = Champagne,
                    fontSize = 10.sp,
                    letterSpacing = 1.8.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    "Selamat datang, ${user.name}",
                    color = TextPrimary,
                    fontSize = 25.sp,
                    lineHeight = 31.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    "Ringkasan operasional dapur • ${user.role.label}",
                    color = TextMuted,
                    fontSize = 12.sp
                )
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = { changingPin = true }) { Text("Ganti PIN", color = Champagne) }
                TextButton(onClick = onLogout) { Text("Keluar", color = TextMuted) }
            }
        }
        item { SectionTitle("IKHTISAR DAPUR") }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard(
                    "Bahan baku",
                    ingredients.size.toString(),
                    "Master data terdaftar",
                    true,
                    Modifier.weight(1f)
                )
                MetricCard(
                    "Resep standar",
                    recipes.size.toString(),
                    "Resep tersimpan",
                    true,
                    Modifier.weight(1f)
                )
            }
        }
        if (finance) item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard(
                    "Food cost rata-rata",
                    if (foodCosts.isEmpty()) "—" else "${Input.quantity(foodCosts.average())}%",
                    if (foodCosts.isEmpty()) "Lengkapi harga jual resep" else "Dari ${foodCosts.size} resep",
                    true,
                    Modifier.weight(1f)
                )
                MetricCard(
                    "Nilai persediaan",
                    if (batches.isEmpty()) "—" else Input.rupiah(Summaries.stockValue(batches)),
                    movements.firstOrNull()?.let { "Update ${formatTime(it.atEpochMillis)}" } ?: "Belum ada mutasi stok",
                    true,
                    Modifier.weight(1f)
                )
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
