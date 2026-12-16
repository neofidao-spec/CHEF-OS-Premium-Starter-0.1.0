package com.chefos.app.ui.screens

import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.chefos.app.data.*
import com.chefos.app.domain.common.Input
import com.chefos.app.domain.costing.RecipeCosting
import com.chefos.app.ui.components.*
import com.chefos.app.ui.theme.Negative
import com.chefos.app.ui.theme.Positive
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val timeFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

fun formatTime(epochMillis: Long): String =
    Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).format(timeFormat)

@Composable
fun TaskListScreen(repo: KitchenRepository, modifier: Modifier = Modifier) {
    val tasks = rememberList(repo) { repo.kitchen.observeTasks() }
    var adding by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    ScreenList(modifier) {
        item { Header("TEAM", "Tasks", "${tasks.count { it.completedAtEpochMillis == null }} tugas belum selesai") }
        item { PrimaryButton("+  Tambah tugas") { adding = true } }
        error?.let { message -> item { Text(message, color = Negative) } }
        if (tasks.isEmpty()) item { EmptyState("Belum ada tugas.") }
        items(tasks, key = { it.id }) { task ->
            val done = task.completedAtEpochMillis != null
            InfoCard(
                title = task.title,
                lines = listOfNotNull(
                    listOf(task.station, task.assignee).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { null },
                    task.dueEpochDay?.let { "Tenggat ${Input.date(it)}" },
                    task.completedAtEpochMillis?.let { "Selesai ${formatTime(it)} oleh ${task.completedBy}" }
                ),
                badge = if (done) "SELESAI" else if ((task.dueEpochDay ?: Long.MAX_VALUE) < repo.today()) "TERLAMBAT" else "TERBUKA",
                badgeColor = if (done) Positive else Negative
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
            Field(station, { station = it }, "Station")
            Field(assignee, { assignee = it }, "Penanggung jawab")
            Field(due, { due = it }, "Tenggat yyyy-mm-dd (opsional)")
        }
    }
}

@Composable
fun ProductionScreen(repo: KitchenRepository, modifier: Modifier = Modifier) {
    val recipes = rememberList(repo) { repo.kitchen.observeRecipes() }
    val items = rememberList(repo) { repo.kitchen.observeRecipeItems() }
    val ingredients = rememberList(repo) { repo.ingredients.observeAll() }
    val history = rememberList(repo) { repo.kitchen.observeProductions() }
    var producing by remember { mutableStateOf(false) }

    ScreenList(modifier) {
        item { Header("PRODUCTION", "Production", "Produksi memotong stok secara FEFO/FIFO") }
        item { PrimaryButton("+  Catat produksi", enabled = recipes.isNotEmpty()) { producing = true } }
        if (history.isEmpty()) item { EmptyState("Belum ada produksi. Buat resep dan isi stok terlebih dahulu.") }
        items(history, key = { it.id }) {
            InfoCard(
                title = "${it.recipeName} • ${Input.quantity(it.portions)} porsi",
                lines = listOf("Biaya aktual ${Input.rupiah(it.totalCost)}", "${formatTime(it.atEpochMillis)} • ${it.actor}")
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
                SectionTitle("LEMBAR PREP")
                items.filter { it.recipeId == chosen.id }.forEach { line ->
                    val item = ingredients.firstOrNull { it.id == line.ingredientId }
                    val needed = RecipeCosting.required(line.quantityBaseUnits, line.yieldPercent, chosen.portions, amount)
                    Text("• ${item?.name}: ${Input.quantity(needed)} ${item?.baseUnit}")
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
        item { Header("FOOD SAFETY", "Checks", "${logs.count { !it.passed }} hasil di luar batas") }
        item { PrimaryButton("+  Catat pemeriksaan") { adding = true } }
        if (logs.isEmpty()) item { EmptyState("Belum ada catatan suhu atau kebersihan.") }
        items(logs, key = { it.id }) {
            InfoCard(
                title = "${it.station} • ${it.checkName}",
                lines = listOfNotNull(
                    "Hasil ${Input.quantity(it.value)} (batas ${Input.quantity(it.minValue)} s/d ${Input.quantity(it.maxValue)})",
                    it.correctiveAction.ifBlank { null }?.let { action -> "Koreksi: $action" },
                    "${formatTime(it.atEpochMillis)} • ${it.actor}"
                ),
                badge = if (it.passed) "LOLOS" else "GAGAL",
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
            Field(station, { station = it }, "Station")
            Field(check, { check = it }, "Jenis pemeriksaan")
            // Text keyboard so that negative freezer temperatures can be typed.
            Field(value, { value = it }, "Hasil")
            Field(min, { min = it }, "Batas minimum")
            Field(max, { max = it }, "Batas maksimum")
            Field(corrective, { corrective = it }, "Tindakan koreksi (wajib jika gagal)")
        }
    }
}

@Composable
fun WasteScreen(repo: KitchenRepository, modifier: Modifier = Modifier) {
    val ingredients = rememberList(repo) { repo.ingredients.observeAll() }
    val waste = rememberList(repo) { repo.kitchen.observeWaste() }
    var adding by remember { mutableStateOf(false) }

    ScreenList(modifier) {
        item { Header("LOSS", "Waste", "Total tercatat ${Input.rupiah(waste.sumOf { it.cost })}") }
        item { PrimaryButton("+  Catat waste", enabled = ingredients.isNotEmpty()) { adding = true } }
        if (waste.isEmpty()) item { EmptyState("Belum ada waste tercatat.") }
        items(waste, key = { it.id }) {
            InfoCard(
                title = "${it.ingredientName} • ${Input.quantity(it.quantity)} ${it.unit}",
                lines = listOf("${it.reason} • ${Input.rupiah(it.cost)}", "${formatTime(it.atEpochMillis)} • ${it.actor}")
            )
        }
    }

    if (adding) {
        var item by remember { mutableStateOf<IngredientEntity?>(null) }
        var quantity by remember { mutableStateOf("") }
        var reason by remember { mutableStateOf("") }
        FormDialog("Catat waste", { adding = false }, {
            repo.recordWaste(requireNotNull(item) { "Pilih bahan." }.id, Input.positive(quantity, "Jumlah"), reason)
        }) {
            Picker("Bahan", ingredients, item, { "${it.name} (${it.baseUnit})" }) { item = it }
            Field(quantity, { quantity = it }, "Jumlah (${item?.baseUnit ?: "unit dasar"})", number = true)
            Field(reason, { reason = it }, "Alasan (rusak, kedaluwarsa, salah masak)")
        }
    }
}
