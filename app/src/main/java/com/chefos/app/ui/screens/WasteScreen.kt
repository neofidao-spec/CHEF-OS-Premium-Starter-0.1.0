package com.chefos.app.ui.screens

import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.chefos.app.data.*
import com.chefos.app.domain.auth.Permission
import com.chefos.app.domain.auth.UserSession
import com.chefos.app.domain.common.Input
import com.chefos.app.ui.components.*
import com.chefos.app.ui.theme.Negative
import com.chefos.app.ui.theme.Positive
import com.chefos.app.ui.theme.Warning

private val reasons = listOf(
    "Kedaluwarsa", "Rusak", "Salah masak", "Trim berlebih", "Sisa produksi", "Tumpah atau jatuh", "Lainnya"
)

@Composable
fun WasteScreen(repo: KitchenRepository, user: UserSession, modifier: Modifier = Modifier) {
    val ingredients = rememberList(repo) { repo.ingredients.observeAll() }
    val waste = rememberList(repo) { repo.kitchen.observeWaste() }
    val approver = user.can(Permission.APPROVE_WASTE)
    val finance = user.can(Permission.VIEW_FINANCE)
    var adding by remember { mutableStateOf(false) }
    var deciding by remember { mutableStateOf<Pair<WasteEntity, Boolean>?>(null) }

    ScreenList(modifier) {
        item {
            val total = waste.filter { it.status == WasteStatus.APPROVED }.sumOf { it.cost }
            Header(
                "LOSS", "Waste",
                if (finance) "Total disetujui ${Input.rupiah(total)}" else "Pengajuan menunggu persetujuan Chef atau Admin"
            )
        }
        item { InfoCard("Ikhtisar waste", listOf("${waste.count { it.status == WasteStatus.PENDING }} menunggu persetujuan", "${waste.count { it.status == WasteStatus.APPROVED }} disetujui", "${waste.count { it.status == WasteStatus.REJECTED }} ditolak"), badge = "WASTE CONTROL") }
        item { PrimaryButton("+  Catat waste", enabled = ingredients.isNotEmpty()) { adding = true } }
        item { SectionTitle("RIWAYAT WASTE") }
        if (waste.isEmpty()) item { EmptyState("Belum ada waste tercatat.") }
        items(waste, key = { it.id }) { entry ->
            InfoCard(
                title = "${entry.ingredientName} • ${Input.quantity(entry.quantity)} ${entry.unit}",
                lines = listOfNotNull(
                    entry.reason + if (finance) " • ${Input.rupiah(entry.cost)}" else "",
                    "${formatTime(entry.atEpochMillis)} • ${entry.actor}",
                    entry.decidedBy?.let { "Diputuskan oleh $it" }
                ),
                badge = when (entry.status) {
                    WasteStatus.PENDING -> "MENUNGGU"
                    WasteStatus.REJECTED -> "DITOLAK"
                    else -> "DISETUJUI"
                },
                badgeColor = when (entry.status) {
                    WasteStatus.PENDING -> Warning
                    WasteStatus.REJECTED -> Negative
                    else -> Positive
                },
                actions = if (!approver || entry.status != WasteStatus.PENDING) null else {
                    {
                        TextButton(onClick = { deciding = entry to true }) { Text("Setujui") }
                        TextButton(onClick = { deciding = entry to false }) { Text("Tolak", color = Negative) }
                    }
                }
            )
        }
    }

    if (adding) {
        var item by remember { mutableStateOf<IngredientEntity?>(null) }
        var quantity by remember { mutableStateOf("") }
        var reason by remember { mutableStateOf(reasons.first()) }
        var note by remember { mutableStateOf("") }
        FormDialog("Catat waste", { adding = false }, {
            repo.recordWaste(
                requireNotNull(item) { "Pilih bahan." }.id, Input.positive(quantity, "Jumlah"),
                if (note.isBlank()) reason else "$reason: ${note.trim()}"
            )
        }) {
            Picker("Bahan", ingredients, item, { "${it.name} (${it.baseUnit})" }) { item = it }
            Field(quantity, { quantity = it }, "Jumlah (${item?.baseUnit ?: "unit dasar"})", number = true)
            Picker("Alasan", reasons, reason, { it }) { reason = it }
            Field(note, { note = it }, "Catatan (opsional)")
            if (!approver) Text("Stok baru berkurang setelah disetujui.")
        }
    }
    deciding?.let { (entry, approve) ->
        ConfirmDialog(
            if (approve) "Setujui waste" else "Tolak waste",
            "${entry.ingredientName}: ${Input.quantity(entry.quantity)} ${entry.unit} dari ${entry.actor}",
            { deciding = null }
        ) { repo.decideWaste(entry.id, approve) }
    }
}
