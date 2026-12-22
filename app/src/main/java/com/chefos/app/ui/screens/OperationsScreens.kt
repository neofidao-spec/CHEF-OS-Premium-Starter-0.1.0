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
import com.chefos.app.domain.costing.RecipeCosting
import com.chefos.app.domain.reports.DailySale
import com.chefos.app.domain.reports.Forecast
import com.chefos.app.ui.components.*
import com.chefos.app.ui.theme.Negative
import com.chefos.app.ui.theme.Positive
import com.chefos.app.ui.theme.Warning
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val timeFormat = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", java.util.Locale("id", "ID"))

private data class SafetyPreset(val name: String, val min: String, val max: String)

private val safetyPresets = listOf(
    SafetyPreset("Suhu chiller (°C)", "0", "5"),
    SafetyPreset("Suhu freezer (°C)", "-30", "-18"),
    SafetyPreset("Suhu makanan panas (°C)", "60", "100")
)

fun formatTime(epochMillis: Long): String =
    Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).format(timeFormat)

@Composable
fun TaskListScreen(repo: KitchenRepository, modifier: Modifier = Modifier) {
    val tasks = rememberList(repo) { repo.kitchen.observeTasks() }
    var adding by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    ScreenList(modifier) {
        item { Header("Tugas", "${tasks.count { it.completedAtEpochMillis == null }} tugas belum selesai") }
        item { PrimaryButton("Tambah tugas") { adding = true } }
        error?.let { message -> item { Text(message, color = Negative) } }
        if (tasks.isEmpty()) item { EmptyState("Belum ada tugas.") }
        items(tasks, key = { it.id }) { task ->
            val done = task.completedAtEpochMillis != null
            val late = (task.dueEpochDay ?: Long.MAX_VALUE) < repo.today()
            InfoCard(
                title = task.title,
                lines = listOfNotNull(
                    listOf(task.station, task.assignee).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { null },
                    task.dueEpochDay?.let { "Tenggat ${Input.displayDate(it)}" },
                    task.completedAtEpochMillis?.let { "Selesai ${formatTime(it)} oleh ${task.completedBy}" }
                ),
                badge = if (done) "Selesai" else if (late) "Terlambat" else "Belum",
                badgeColor = if (done) Positive else if (late) Negative else Warning
            ) {
                TextButton(onClick = {
                    scope.launch {
                        error = try {
                            repo.setTaskDone(task.id, !done)
                            null
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            userMessage(e)
                        }
                    }
                }) { Text(if (done) "Buka lagi" else "Tandai selesai") }
            }
        }
    }

    if (adding) {
        var title by remember { mutableStateOf("") }
        var station by remember { mutableStateOf("") }
        var assignee by remember { mutableStateOf("") }
        var due by remember { mutableStateOf(Input.date(repo.today())) }
        FormDialog("Tugas baru", { adding = false }, { repo.addTask(title, station, assignee, Input.epochDay(due)) }) {
            Field(title, { title = it }, "Judul tugas")
            Field(station, { station = it }, "Bagian dapur (mis. Hot Kitchen)")
            Field(assignee, { assignee = it }, "Penanggung jawab")
            DateField(due, { due = it }, "Tenggat (opsional)")
        }
    }
}

@Composable
fun ProductionScreen(repo: KitchenRepository, user: UserSession, modifier: Modifier = Modifier) {
    val recipes = rememberList(repo) { repo.kitchen.observeRecipes() }
    val items = rememberList(repo) { repo.kitchen.observeRecipeItems() }
    val ingredients = rememberList(repo) { repo.ingredients.observeAll() }
    val history = rememberList(repo) { repo.kitchen.observeProductions() }
    var producing by remember { mutableStateOf(false) }
    val sales = rememberList(repo) { repo.kitchen.observeSales() }
    val forecast = Forecast.portions(sales.map { DailySale(it.recipeId, it.epochDay, it.portions) }, repo.today())

    ScreenList(modifier) {
        item { Header("Produksi", "Catat masakan yang dibuat; stok bahan berkurang otomatis") }
        item { PrimaryButton("Catat produksi", enabled = recipes.isNotEmpty()) { producing = true } }
        if (forecast.isNotEmpty()) item {
            InfoCard(
                "Perkiraan hari ini",
                forecast.mapNotNull { (recipeId, portions) ->
                    recipes.firstOrNull { it.id == recipeId }?.let { "• ${it.name}: ${Input.quantity(portions)} porsi" }
                },
                badge = "Dari penjualan"
            )
        }
        if (history.isEmpty()) item { EmptyState("Belum ada produksi. Buat resep dan isi stok terlebih dahulu.") }
        items(history, key = { it.id }) {
            InfoCard(
                title = "${it.recipeName} • ${Input.quantity(it.portions)} porsi",
                lines = listOfNotNull(
                    "Biaya aktual ${Input.rupiah(it.totalCost)}".takeIf { user.can(Permission.VIEW_FINANCE) },
                    "${formatTime(it.atEpochMillis)} • ${it.actor}"
                )
            )
        }
    }

    if (producing) {
        var recipe by remember { mutableStateOf<RecipeEntity?>(null) }
        var portions by remember { mutableStateOf("") }
        FormDialog("Produksi", { producing = false }, {
            repo.produce(requireNotNull(recipe) { "Pilih resep." }.id, Input.positive(portions, "Porsi"))
        }) {
            Picker("Resep", recipes, recipe, { it.name }) {
                recipe = it
                portions = Input.editable(it.portions)
            }
            Field(portions, { portions = it }, "Jumlah porsi", number = true)
            val chosen = recipe
            val amount = Input.decimal(portions)
            if (chosen != null && amount != null && amount > 0) {
                SectionTitle("Bahan yang disiapkan")
                items.filter { it.recipeId == chosen.id }.forEach { line ->
                    val item = ingredients.firstOrNull { it.id == line.ingredientId }
                    val needed = RecipeCosting.required(line.quantityBaseUnits, line.yieldPercent, chosen.portions, amount)
                    Text("• ${item?.name ?: "Bahan"}: ${Input.quantity(needed)} ${item?.baseUnit}")
                }
            }
        }
    }
}

@Composable
fun FoodSafetyScreen(repo: KitchenRepository, modifier: Modifier = Modifier) {
    val logs = rememberList(repo) { repo.kitchen.observeSafetyLogs() }
    var adding by remember { mutableStateOf(false) }

    ScreenList(modifier) {
        item { Header("Pemeriksaan", "${logs.count { !it.passed }} hasil tidak aman") }
        item { PrimaryButton("Catat pemeriksaan") { adding = true } }
        if (logs.isEmpty()) item { EmptyState("Belum ada catatan suhu atau kebersihan.") }
        items(logs, key = { it.id }) {
            InfoCard(
                title = "${it.station} • ${it.checkName}",
                lines = listOfNotNull(
                    "Hasil ${Input.quantity(it.value)} (aman ${Input.quantity(it.minValue)} sampai ${Input.quantity(it.maxValue)})",
                    it.correctiveAction.ifBlank { null }?.let { action -> "Koreksi: $action" },
                    "${formatTime(it.atEpochMillis)} • ${it.actor}"
                ),
                badge = if (it.passed) "Aman" else "Tidak aman",
                badgeColor = if (it.passed) Positive else Negative
            )
        }
    }

    if (adding) {
        var station by remember { mutableStateOf("") }
        var check by remember { mutableStateOf("Suhu chiller (°C)") }
        var value by remember { mutableStateOf("") }
        var min by remember { mutableStateOf("0") }
        var max by remember { mutableStateOf("5") }
        var corrective by remember { mutableStateOf("") }
        FormDialog("Pemeriksaan", { adding = false }, {
            repo.recordSafety(
                station, check,
                requireNotNull(Input.decimal(value)) { "Isi hasil pengukuran." },
                requireNotNull(Input.decimal(min)) { "Isi batas minimum." },
                requireNotNull(Input.decimal(max)) { "Isi batas maksimum." },
                corrective
            )
        }) {
            Field(station, { station = it }, "Alat atau area (mis. Chiller 1)")
            Picker("Contoh pemeriksaan", safetyPresets, safetyPresets.firstOrNull { it.name == check }, { it.name }) {
                check = it.name
                min = it.min
                max = it.max
            }
            Field(check, { check = it }, "Yang diperiksa")
            // Text keyboard so that negative freezer temperatures can be typed.
            Field(value, { value = it }, "Hasil ukur")
            Field(min, { min = it }, "Aman mulai dari")
            Field(max, { max = it }, "Aman sampai")
            Field(corrective, { corrective = it }, "Tindakan (wajib jika tidak aman)")
        }
    }
}
