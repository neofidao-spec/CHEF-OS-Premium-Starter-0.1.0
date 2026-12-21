package com.chefos.app.ui.screens

import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.chefos.app.data.IngredientEntity
import com.chefos.app.data.KitchenRepository
import com.chefos.app.domain.auth.Permission
import com.chefos.app.domain.auth.UserSession
import com.chefos.app.domain.common.Input
import com.chefos.app.domain.ingredients.IngredientDraft
import com.chefos.app.ui.Labels
import com.chefos.app.ui.components.*
import com.chefos.app.ui.theme.Negative

private val units = listOf("kg", "g", "L", "ml", "pcs", "pack")
private val categories = listOf("Meat & Poultry", "Seafood", "Vegetables", "Fruit", "Dairy", "Dry Goods", "Bakery", "Other")

@Composable
fun IngredientsScreen(repo: KitchenRepository, user: UserSession, modifier: Modifier = Modifier) {
    val canEdit = user.can(Permission.MANAGE_MASTER)
    val ingredients = rememberList(repo) { repo.ingredients.observeAll() }
    var search by remember { mutableStateOf("") }
    var adding by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<IngredientEntity?>(null) }
    var deleting by remember { mutableStateOf<IngredientEntity?>(null) }
    val filteredIngredients = remember(ingredients, search) {
        ingredients.filter { it.name.contains(search.trim(), ignoreCase = true) }
    }

    ScreenList(modifier) {
        item { Header("MASTER DATA", "Bahan baku", "${ingredients.size} bahan terdaftar • tersimpan di perangkat") }
        item { InfoCard("Katalog bahan", listOf("${ingredients.size} bahan terdaftar", "${ingredients.map { it.category }.distinct().size} kategori bahan", "${ingredients.count { it.parLevelBaseUnits > 0 }} bahan memiliki par level"), badge = "MASTER DATA") }
        item { Field(search, { search = it }, "Cari bahan baku") }
        item { SectionTitle("HASIL BAHAN BAKU") }
        item { Text("${filteredIngredients.size} bahan ditemukan", color = com.chefos.app.ui.theme.TextMuted) }
        if (canEdit) item { PrimaryButton("+  Tambah bahan baku") { adding = true } }
        if (filteredIngredients.isEmpty()) item {
            EmptyState(
                if (ingredients.isEmpty()) "Belum ada bahan baku. Tambahkan bahan pertama untuk memulai."
                else "Tidak ada bahan yang cocok dengan pencarian \"${search.trim()}\"."
            )
        }
        items(filteredIngredients, key = { it.id }) { item ->
            InfoCard(
                title = item.name,
                lines = listOf(
                    "${Labels.category(item.category)} • 1 ${item.purchaseUnit} = ${Input.quantity(item.baseUnitsPerPurchaseUnit)} ${item.baseUnit}",
                    (if (user.can(Permission.VIEW_FINANCE)) "${Input.rupiah(item.purchasePriceRupiah.toDouble())} / ${item.purchaseUnit} • " else "") +
                        "par ${Input.quantity(item.parLevelBaseUnits)} ${item.baseUnit}"
                ),
                actions = if (!canEdit) null else {
                    {
                        TextButton(onClick = { editing = item }) { Text("Ubah") }
                        TextButton(onClick = { deleting = item }) { Text("Hapus", color = Negative) }
                    }
                }
            )
        }
    }

    if (adding) IngredientDialog(repo, null) { adding = false }
    editing?.let { IngredientDialog(repo, it) { editing = null } }
    deleting?.let { item ->
        ConfirmDialog("Hapus bahan", "Hapus ${item.name}?", { deleting = null }) { repo.deleteIngredient(item.id) }
    }
}

@Composable
private fun IngredientDialog(repo: KitchenRepository, existing: IngredientEntity?, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var category by remember { mutableStateOf(existing?.category ?: categories.first()) }
    var purchaseUnit by remember { mutableStateOf(existing?.purchaseUnit ?: "kg") }
    var baseUnit by remember { mutableStateOf(existing?.baseUnit ?: "g") }
    var price by remember { mutableStateOf(existing?.purchasePriceRupiah?.toString() ?: "") }
    var conversion by remember { mutableStateOf(existing?.let { Input.editable(it.baseUnitsPerPurchaseUnit) } ?: "1000") }
    var par by remember { mutableStateOf(existing?.let { Input.editable(it.parLevelBaseUnits) } ?: "0") }

    FormDialog(
        title = if (existing == null) "Bahan baku baru" else "Ubah bahan",
        onDismiss = onDismiss,
        onSubmit = {
            repo.saveIngredient(
                existing?.id ?: 0L,
                IngredientDraft(
                    name = name, category = category, purchaseUnit = purchaseUnit, baseUnit = baseUnit,
                    purchasePriceRupiah = price.toLongOrNull() ?: -1L,
                    baseUnitsPerPurchaseUnit = Input.decimal(conversion) ?: Double.NaN,
                    parLevelBaseUnits = Input.decimal(par) ?: Double.NaN
                )
            )
        }
    ) {
        Field(name, { name = it }, "Nama bahan")
        Picker("Kategori", categories, category, { Labels.category(it) }) { category = it }
        Field(price, { price = it.filter(Char::isDigit) }, "Harga beli (Rp)", number = true)
        Picker("Unit beli", units, purchaseUnit, { it }) { purchaseUnit = it }
        Picker("Unit dasar", units, baseUnit, { it }) { baseUnit = it }
        Field(conversion, { conversion = it }, "1 $purchaseUnit = ? $baseUnit", number = true)
        Field(par, { par = it }, "Par level ($baseUnit)", number = true)
    }
}
