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

private val baseUnits = listOf("g", "ml", "pcs")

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
        item { Header("Bahan baku", "${ingredients.size} bahan terdaftar • tersimpan di perangkat") }
        item { Field(search, { search = it }, "Cari bahan baku") }
        if (canEdit) item { PrimaryButton("Tambah bahan baku") { adding = true } }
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
                        "stok minimum ${Input.quantity(item.parLevelBaseUnits)} ${item.baseUnit}"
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
        ConfirmDialog("Hapus bahan", "Hapus ${item.name}?", { deleting = null }, confirmLabel = "Hapus") { repo.deleteIngredient(item.id) }
    }
}

@Composable
private fun IngredientDialog(repo: KitchenRepository, existing: IngredientEntity?, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var category by remember { mutableStateOf(existing?.let { Labels.category(it.category) } ?: Labels.categories.first()) }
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
        Picker("Kategori", Labels.categories, category, { it }) { category = it }
        Picker("Dibeli per", Labels.units, purchaseUnit, { it }) {
            purchaseUnit = it
            // Never keep the previous unit's conversion: it would silently distort every cost.
            conversion = Labels.defaultConversion(it, baseUnit) ?: ""
        }
        Field(price, { price = it.filter(Char::isDigit) }, "Harga beli per $purchaseUnit (Rp)", number = true)
        Picker("Ditakar di resep dalam", baseUnits, baseUnit, { it }) {
            baseUnit = it
            conversion = Labels.defaultConversion(purchaseUnit, it) ?: ""
        }
        val standard = Labels.defaultConversion(purchaseUnit, baseUnit)
        if (standard == null || Input.decimal(conversion) != Input.decimal(standard)) {
            Field(conversion, { conversion = it }, "1 $purchaseUnit berisi berapa $baseUnit?", number = true)
        }
        Field(par, { par = it }, "Stok minimum ($baseUnit)", number = true, hint = "Diingatkan kalau stok di bawah angka ini")
    }
}
