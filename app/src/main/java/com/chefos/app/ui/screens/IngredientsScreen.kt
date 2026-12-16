package com.chefos.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chefos.app.data.IngredientDao
import com.chefos.app.data.IngredientEntity
import com.chefos.app.domain.ingredients.IngredientDraft
import com.chefos.app.domain.ingredients.IngredientValidator
import com.chefos.app.ui.theme.*
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

private val units = listOf("kg", "g", "L", "ml", "pcs", "pack")
private val categories = listOf("Meat & Poultry", "Seafood", "Vegetables", "Fruit", "Dairy", "Dry Goods", "Bakery", "Other")

@Composable
fun IngredientsScreen(dao: IngredientDao, modifier: Modifier = Modifier) {
    val ingredients by dao.observeAll().collectAsState(initial = emptyList())
    var showAdd by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    Column(modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(22.dp))
        Text("MASTER DATA", color = Champagne, fontSize = 11.sp, letterSpacing = 2.sp)
        Spacer(Modifier.height(5.dp))
        Text("Ingredients", color = TextPrimary, fontSize = 27.sp)
        Text("${ingredients.size} bahan terdaftar • tersimpan di perangkat", color = TextMuted, fontSize = 12.sp)
        Spacer(Modifier.height(18.dp))
        OutlinedTextField(
            value = search, onValueChange = { search = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Cari bahan baku...") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp)
        )
        Spacer(Modifier.height(12.dp))
        Button(onClick = { showAdd = true }, modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Champagne, contentColor = Ink),
            shape = RoundedCornerShape(12.dp)) {
            Text("+  Tambah bahan baku")
        }
        Spacer(Modifier.height(14.dp))
        if (ingredients.isEmpty()) {
            Column(Modifier.fillMaxWidth().weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Text("Belum ada bahan baku", color = TextPrimary, fontSize = 17.sp)
                Spacer(Modifier.height(6.dp))
                Text("Tambahkan bahan pertama untuk mulai membangun master data dapur.", color = TextMuted, fontSize = 12.sp)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(9.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
                items(ingredients.filter { it.name.contains(search, ignoreCase = true) }, key = { it.id }) { item ->
                    IngredientRow(item = item, onDelete = { scope.launch { dao.deleteById(item.id) } })
                }
            }
        }
    }
    if (showAdd) AddIngredientDialog(onDismiss = { showAdd = false }, onSave = { draft ->
        dao.insert(IngredientEntity(
            name = draft.name.trim(),
            category = draft.category,
            purchaseUnit = draft.purchaseUnit,
            baseUnit = draft.baseUnit,
            purchasePriceRupiah = draft.purchasePriceRupiah,
            baseUnitsPerPurchaseUnit = draft.baseUnitsPerPurchaseUnit,
            parLevelBaseUnits = draft.parLevelBaseUnits
        ))
        showAdd = false
    })
}

@Composable
private fun IngredientRow(item: IngredientEntity, onDelete: () -> Unit) {
    val rupiah = remember(item.purchasePriceRupiah) {
        NumberFormat.getCurrencyInstance(Locale("id", "ID")).format(item.purchasePriceRupiah)
    }
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Panel).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(item.name, color = TextPrimary, fontSize = 14.sp)
            Text("${item.category} • ${item.purchaseUnit} → ${item.baseUnit}", color = TextMuted, fontSize = 11.sp)
            Text("$rupiah / ${item.purchaseUnit}", color = Champagne, fontSize = 12.sp)
        }
        TextButton(onClick = onDelete) { Text("Hapus", color = Negative, fontSize = 11.sp) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddIngredientDialog(onDismiss: () -> Unit, onSave: suspend (IngredientDraft) -> Unit) {
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(categories.first()) }
    var purchaseUnit by remember { mutableStateOf("kg") }
    var baseUnit by remember { mutableStateOf("g") }
    var price by remember { mutableStateOf("") }
    var conversion by remember { mutableStateOf("1000") }
    var parLevel by remember { mutableStateOf("0") }
    var error by remember { mutableStateOf<String?>(null) }
    var categoryExpanded by remember { mutableStateOf(false) }
    var purchaseExpanded by remember { mutableStateOf(false) }
    var baseExpanded by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Bahan baku baru") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it; error = null }, label = { Text("Nama bahan") }, singleLine = true)
                ExposedDropdownMenuBox(expanded = categoryExpanded, onExpandedChange = { categoryExpanded = it }) {
                    OutlinedTextField(category, {}, readOnly = true, label = { Text("Kategori") }, modifier = Modifier.menuAnchor().fillMaxWidth())
                    ExposedDropdownMenu(expanded = categoryExpanded, onDismissRequest = { categoryExpanded = false }) {
                        categories.forEach { DropdownMenuItem(text = { Text(it) }, onClick = { category = it; categoryExpanded = false }) }
                    }
                }
                OutlinedTextField(price, { price = it.filter(Char::isDigit); error = null }, label = { Text("Harga beli (Rp)") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExposedDropdownMenuBox(expanded = purchaseExpanded, onExpandedChange = { purchaseExpanded = it }, modifier = Modifier.weight(1f)) {
                        OutlinedTextField(purchaseUnit, {}, readOnly = true, label = { Text("Unit beli") }, modifier = Modifier.menuAnchor().fillMaxWidth())
                        ExposedDropdownMenu(expanded = purchaseExpanded, onDismissRequest = { purchaseExpanded = false }) {
                            units.forEach { DropdownMenuItem(text = { Text(it) }, onClick = { purchaseUnit = it; purchaseExpanded = false }) }
                        }
                    }
                    ExposedDropdownMenuBox(expanded = baseExpanded, onExpandedChange = { baseExpanded = it }, modifier = Modifier.weight(1f)) {
                        OutlinedTextField(baseUnit, {}, readOnly = true, label = { Text("Unit dasar") }, modifier = Modifier.menuAnchor().fillMaxWidth())
                        ExposedDropdownMenu(expanded = baseExpanded, onDismissRequest = { baseExpanded = false }) {
                            units.forEach { DropdownMenuItem(text = { Text(it) }, onClick = { baseUnit = it; baseExpanded = false }) }
                        }
                    }
                }
                OutlinedTextField(conversion, { conversion = it; error = null }, label = { Text("Konversi: $purchaseUnit = ? $baseUnit") }, singleLine = true)
                OutlinedTextField(parLevel, { parLevel = it; error = null }, label = { Text("Par level ($baseUnit)") }, singleLine = true)
                if (error != null) Text(error!!, color = Negative, fontSize = 11.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val draft = IngredientDraft(
                    name = name, category = category, purchaseUnit = purchaseUnit, baseUnit = baseUnit,
                    purchasePriceRupiah = price.toLongOrNull() ?: -1L,
                    baseUnitsPerPurchaseUnit = conversion.toDoubleOrNull() ?: Double.NaN,
                    parLevelBaseUnits = parLevel.toDoubleOrNull() ?: Double.NaN
                )
                val validation = IngredientValidator.validate(draft)
                if (validation != null) error = validation
                else scope.launch {
                    try { onSave(draft) } catch (_: Exception) { error = "Bahan sudah ada atau gagal disimpan. Periksa nama dan coba lagi." }
                }
            }) { Text("Simpan", color = Champagne) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}
