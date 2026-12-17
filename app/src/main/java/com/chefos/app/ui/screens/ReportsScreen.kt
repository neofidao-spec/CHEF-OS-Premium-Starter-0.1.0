package com.chefos.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.chefos.app.data.*
import com.chefos.app.domain.auth.Permission
import com.chefos.app.domain.auth.UserSession
import com.chefos.app.domain.common.Input
import com.chefos.app.ui.components.*
import com.chefos.app.ui.theme.Champagne
import com.chefos.app.ui.theme.Warning
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val THIRTY_DAYS_MILLIS = 30L * 24 * 60 * 60 * 1000

@Composable
fun ReportsScreen(
    repo: KitchenRepository,
    backup: BackupManager,
    user: UserSession,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val finance = user.can(Permission.VIEW_FINANCE)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val ingredients = rememberList(repo) { repo.ingredients.observeAll() }
    val batches = rememberList(repo) { repo.kitchen.observeBatches() }
    val waste = rememberList(repo) { repo.kitchen.observeWaste() }
    val productions = rememberList(repo) { repo.kitchen.observeProductions() }
    val audit = rememberList(repo) { repo.kitchen.observeAudit(50) }
    var status by remember { mutableStateOf<String?>(null) }
    var restoreFrom by remember { mutableStateOf<Uri?>(null) }

    fun run(success: String, block: suspend () -> Unit) {
        scope.launch {
            status = try {
                withContext(Dispatchers.IO) { block() }
                success
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                userMessage(e)
            }
        }
    }

    fun write(uri: Uri, text: String) {
        val stream = checkNotNull(context.contentResolver.openOutputStream(uri, "wt")) { "File tidak bisa ditulis." }
        stream.use { it.write(text.toByteArray()) }
    }

    val saveCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) run("CSV tersimpan.") {
            val names = repo.ingredients.observeAll().first().associate { it.id to it.name }
            write(uri, CsvExport.movements(repo.kitchen.allMovements(), names))
        }
    }
    val saveBackup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) run("Backup tersimpan.") { write(uri, backup.export()) }
    }
    val openBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> restoreFrom = uri }


    val since = System.currentTimeMillis() - THIRTY_DAYS_MILLIS
    val low = Summaries.belowPar(ingredients, batches)
    val expiring = Summaries.expiring(batches, repo.today())

    ScreenList(modifier) {
        item { Header("REPORTS", "Reports", "Periode 30 hari terakhir • data aktual di perangkat ini") }
        if (finance) item {
            InfoCard(
                "Ringkasan",
                listOf(
                    "Nilai stok saat ini: ${Input.rupiah(Summaries.stockValue(batches))}",
                    "Biaya produksi 30 hari: ${Input.rupiah(productions.filter { it.atEpochMillis >= since }.sumOf { it.totalCost })}",
                    "Biaya waste 30 hari: ${Input.rupiah(waste.filter { it.status == WasteStatus.APPROVED && it.atEpochMillis >= since }.sumOf { it.cost })}"
                )
            )
        }
        item { SectionTitle("PERLU DIBELI (DI BAWAH PAR)") }
        if (low.isEmpty()) item { EmptyState("Semua bahan memenuhi par level.") }
        items(low, key = { "low${it.first.id}" }) { (item, shortfall) ->
            InfoCard(item.name, listOf("Kurang ${Input.quantity(shortfall)} ${item.baseUnit}"), badge = "PAR", badgeColor = Warning)
        }
        item { SectionTitle("KEDALUWARSA ≤ 7 HARI") }
        if (expiring.isEmpty()) item { EmptyState("Tidak ada batch yang mendekati kedaluwarsa.") }
        items(expiring, key = { "exp${it.id}" }) { batch ->
            val item = ingredients.firstOrNull { it.id == batch.ingredientId }
            InfoCard(
                item?.name ?: "",
                listOf("${Input.quantity(batch.quantityRemaining)} ${item?.baseUnit} • exp ${batch.expiryEpochDay?.let(Input::date)}"),
                badge = if ((batch.expiryEpochDay ?: 0) < repo.today()) "KEDALUWARSA" else "SEGERA",
                badgeColor = Warning
            )
        }
        if (finance) {
            item { SectionTitle("DATA") }
            item { PrimaryButton("Ekspor pergerakan stok (CSV)") { saveCsv.launch("chef-os-stok.csv") } }
            if (user.can(Permission.BACKUP_RESTORE)) {
                item { PrimaryButton("Backup semua data") { saveBackup.launch("chef-os-backup.json") } }
                item { PrimaryButton("Pulihkan dari backup") { openBackup.launch(arrayOf("*/*")) } }
            }
            status?.let { message -> item { Text(message, color = Champagne) } }
            item { SectionTitle("AUDIT TRAIL") }
            if (audit.isEmpty()) item { EmptyState("Belum ada aktivitas.") }
            items(audit, key = { "a${it.id}" }) {
                InfoCard(it.action, listOf(it.detail, "${formatTime(it.atEpochMillis)} • ${it.actor}"))
            }
        }
    }

    restoreFrom?.let { uri ->
        ConfirmDialog("Pulihkan data", "Semua data saat ini akan diganti dengan isi backup.", { restoreFrom = null }) {
            val accountsReplaced = withContext(Dispatchers.IO) {
                val stream = checkNotNull(context.contentResolver.openInputStream(uri)) { "File tidak bisa dibaca." }
                backup.restore(stream.use { it.readBytes().decodeToString() })
            }
            status = "Data berhasil dipulihkan."
            if (accountsReplaced) onLogout()
        }
    }
}
