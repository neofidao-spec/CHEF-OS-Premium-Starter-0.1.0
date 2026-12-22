package com.chefos.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.chefos.app.data.*
import com.chefos.app.domain.common.Input
import com.chefos.app.domain.costing.RecipeCosting
import com.chefos.app.domain.costing.RecipeLineInput
import com.chefos.app.domain.ingredients.IngredientDraft
import com.chefos.app.ui.components.*
import com.chefos.app.ui.theme.Negative
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** One ingredient row while it is being typed. Text is kept as typed and validated on save. */
private data class LineInput(val ingredientId: Long, val quantity: String = "", val usable: String = "100")

/**
 * Full-screen recipe form: name, portions, price, then ingredients. Ingredients are ticked in
 * one go and only need a quantity; a missing ingredient can be created without leaving.
 */
@Composable
internal fun RecipeEditor(
    repo: KitchenRepository,
    existing: RecipeEntity?,
    existingItems: List<RecipeItemEntity>,
    ingredients: List<IngredientEntity>,
    showCost: Boolean,
    onDismiss: () -> Unit
) {
    val initialName = existing?.name ?: ""
    val initialPortions = existing?.let { Input.editable(it.portions) } ?: "10"
    val initialPrice = existing?.sellingPriceRupiah?.takeIf { it > 0 }?.toString() ?: ""
    val initialLines = remember {
        existingItems.map {
            LineInput(it.ingredientId, Input.editable(it.quantityBaseUnits), Input.editable(it.yieldPercent))
        }
    }
    var name by remember { mutableStateOf(initialName) }
    var portions by remember { mutableStateOf(initialPortions) }
    var price by remember { mutableStateOf(initialPrice) }
    var lines by remember { mutableStateOf(initialLines) }
    var choosing by remember { mutableStateOf(false) }
    var discarding by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val byId = ingredients.associateBy { it.id }
    val changed = name != initialName || portions != initialPortions || price != initialPrice || lines != initialLines
    val close = {
        if (!busy) {
            if (changed) discarding = true else onDismiss()
        }
    }

    fun save() {
        busy = true
        error = null
        scope.launch {
            try {
                require(name.isNotBlank()) { "Isi nama resep." }
                val count = Input.positive(portions, "Porsi")
                require(lines.isNotEmpty()) { "Tambahkan minimal satu bahan." }
                val drafts = lines.map { line ->
                    val label = byId[line.ingredientId]?.name ?: "bahan"
                    require(line.quantity.isNotBlank()) { "Isi jumlah $label." }
                    val amount = Input.positive(line.quantity, "Jumlah $label")
                    val usable = Input.positive(line.usable, "Bagian terpakai $label")
                    require(usable <= 100) { "Bagian terpakai $label maksimal 100%." }
                    RecipeLineDraft(line.ingredientId, amount, usable)
                }
                repo.saveRecipe(existing?.id ?: 0L, name, count, price.toLongOrNull() ?: 0L, drafts)
                onDismiss()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = userMessage(e)
            } finally {
                busy = false
            }
        }
    }

    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = close) { Icon(Icons.Rounded.Close, contentDescription = "Tutup") }
                    Text(
                        if (existing == null) "Resep baru" else "Ubah resep",
                        style = MaterialTheme.typography.titleLarge
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Field(name, { name = it }, "Nama resep")
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) { Field(portions, { portions = it }, "Jumlah porsi", number = true) }
                        Spacer(Modifier.width(8.dp))
                        Stepper(portions) { portions = it }
                    }
                    Field(price, { price = it.filter(Char::isDigit) }, "Harga jual per porsi (opsional)", number = true)

                    SectionTitle(if (lines.isEmpty()) "Bahan" else "Bahan (${lines.size})")
                    lines.forEachIndexed { index, line ->
                        val item = byId[line.ingredientId]
                        key(line.ingredientId, index) {
                            IngredientRow(
                                title = item?.name ?: "Bahan",
                                unit = item?.baseUnit ?: "",
                                line = line,
                                onChange = { updated -> lines = lines.mapIndexed { i, old -> if (i == index) updated else old } },
                                onRemove = { lines = lines.filterIndexed { i, _ -> i != index } }
                            )
                        }
                    }
                    SecondaryButton("Pilih bahan", icon = Icons.Rounded.Add) { choosing = true }
                }

                Surface(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surface) {
                    Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (showCost) costPreview(lines, byId, portions, price)?.let {
                            Text(it, style = MaterialTheme.typography.titleSmall)
                        }
                        error?.let { Text(it, color = Negative, style = MaterialTheme.typography.bodyMedium) }
                        PrimaryButton(if (busy) "Menyimpan…" else "Simpan resep", enabled = !busy, icon = null) { save() }
                    }
                }
            }
        }
    }

    if (choosing) {
        IngredientChooser(
            repo = repo,
            ingredients = ingredients,
            used = lines.map { it.ingredientId }.toSet(),
            onDismiss = { choosing = false },
            onChosen = { ids ->
                lines = lines + ids.map { LineInput(it) }
                choosing = false
                error = null
            }
        )
    }
    if (discarding) {
        ConfirmDialog(
            "Buang perubahan?", "Isian resep ini belum disimpan.",
            { discarding = false }, confirmLabel = "Buang"
        ) { onDismiss() }
    }
}

/** Live cost per portion, shown only when every row already holds a usable number. */
private fun costPreview(
    lines: List<LineInput>,
    byId: Map<Long, IngredientEntity>,
    portions: String,
    price: String
): String? = runCatching {
    val count = Input.decimal(portions)!!
    require(lines.isNotEmpty() && count > 0)
    val inputs = lines.map {
        val item = byId.getValue(it.ingredientId)
        RecipeLineInput(
            item.name, Input.decimal(it.quantity)!!, Input.decimal(it.usable)!!,
            item.purchasePriceRupiah, item.baseUnitsPerPurchaseUnit
        )
    }
    val cost = RecipeCosting.cost(inputs, count, price.toLongOrNull() ?: 0L)
    "Modal per porsi ${Input.rupiah(cost.portionCost.toDouble())}" +
        (cost.foodCostPercent?.let { " • food cost ${Input.percent(it.toDouble())}" } ?: "")
}.getOrNull()

@Composable
private fun Stepper(value: String, onChange: (String) -> Unit) {
    val current = Input.decimal(value) ?: 0.0
    OutlinedIconButton(onClick = { onChange(Input.editable(current - 1)) }, enabled = current > 1) {
        Icon(Icons.Rounded.Remove, contentDescription = "Kurangi porsi")
    }
    OutlinedIconButton(onClick = { onChange(Input.editable(current + 1)) }) {
        Icon(Icons.Rounded.Add, contentDescription = "Tambah porsi")
    }
}

@Composable
private fun IngredientRow(
    title: String,
    unit: String,
    line: LineInput,
    onChange: (LineInput) -> Unit,
    onRemove: () -> Unit
) {
    var showUsable by remember { mutableStateOf(line.usable != "100") }
    Surface(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(Modifier.padding(start = 14.dp, end = 14.dp, bottom = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                IconButton(onClick = onRemove) { Icon(Icons.Rounded.Close, contentDescription = "Hapus $title") }
            }
            Field(line.quantity, { onChange(line.copy(quantity = it)) }, "Jumlah ($unit)", number = true)
            if (showUsable) {
                Field(
                    line.usable, { onChange(line.copy(usable = it)) }, "Bagian terpakai (%)", number = true,
                    hint = "Contoh: 90 jika 10% terbuang saat dibersihkan"
                )
            } else {
                TextButton(onClick = { showUsable = true }) { Text("Ada susut?") }
            }
        }
    }
}

/** Tick several ingredients at once, search by name, or create one that is not listed yet. */
@Composable
private fun IngredientChooser(
    repo: KitchenRepository,
    ingredients: List<IngredientEntity>,
    used: Set<Long>,
    onDismiss: () -> Unit,
    onChosen: (List<Long>) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var picked by remember { mutableStateOf(listOf<Long>()) }
    var creating by remember { mutableStateOf<String?>(null) }
    var created by remember { mutableStateOf<String?>(null) }
    val toggle = { id: Long -> picked = if (id in picked) picked - id else picked + id }

    // A newly created ingredient arrives through the list; tick it as soon as it does.
    LaunchedEffect(ingredients, created) {
        val match = ingredients.firstOrNull { it.name == created } ?: return@LaunchedEffect
        if (match.id !in picked) picked = picked + match.id
        created = null
    }
    val shown = ingredients.filter { it.id !in used && it.name.contains(search.trim(), ignoreCase = true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pilih bahan") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Field(search, { search = it }, "Cari bahan")
                Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                    shown.forEach { item ->
                        Row(
                            Modifier.fillMaxWidth().clickable { toggle(item.id) }.testTag("choose_${item.name}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(checked = item.id in picked, onCheckedChange = { toggle(item.id) })
                            Text("${item.name} (${item.baseUnit})", style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                    if (shown.isEmpty()) Text("Bahan tidak ada di daftar.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                InlineAction("Bahan baru") { creating = search.trim() }
            }
        },
        confirmButton = {
            Button(onClick = { onChosen(picked) }, enabled = picked.isNotEmpty()) {
                Text(if (picked.isEmpty()) "Pakai" else "Pakai (${picked.size})")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )

    creating?.let { initial ->
        QuickIngredientDialog(repo, initial, onSaved = { created = it; search = "" }, onDismiss = { creating = null })
    }
}

private data class BuyUnit(val purchase: String, val base: String, val conversion: Double)

private val buyUnits = listOf(BuyUnit("kg", "g", 1000.0), BuyUnit("L", "ml", 1000.0), BuyUnit("pcs", "pcs", 1.0))

/** Only what costing needs; category and minimum stock can be completed later under Stok. */
@Composable
private fun QuickIngredientDialog(
    repo: KitchenRepository,
    initialName: String,
    onSaved: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var unit by remember { mutableStateOf(buyUnits.first()) }
    var price by remember { mutableStateOf("") }
    FormDialog("Bahan baru", onDismiss, {
        val cost = requireNotNull(price.toLongOrNull()) { "Isi harga beli." }
        repo.saveIngredient(
            0L,
            IngredientDraft(name, "Lainnya", unit.purchase, unit.base, cost, unit.conversion, 0.0)
        )
        onSaved(name.trim())
    }) {
        Field(name, { name = it }, "Nama bahan")
        Picker("Dibeli per", buyUnits, unit, { it.purchase }) { unit = it }
        Field(price, { price = it.filter(Char::isDigit) }, "Harga beli per ${unit.purchase} (Rp)", number = true)
    }
}
