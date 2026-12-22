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

@Composable
fun RecipesScreen(repo: KitchenRepository, user: UserSession, modifier: Modifier = Modifier) {
    val canEdit = user.can(Permission.MANAGE_MASTER)
    val finance = user.can(Permission.VIEW_FINANCE)
    val recipes = rememberList(repo) { repo.kitchen.observeRecipes() }
    val items = rememberList(repo) { repo.kitchen.observeRecipeItems() }
    val ingredients = rememberList(repo) { repo.ingredients.observeAll() }
    val byId = ingredients.associateBy { it.id }
    var editing by remember { mutableStateOf<RecipeEntity?>(null) }
    var adding by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<RecipeEntity?>(null) }

    ScreenList(modifier) {
        item { Header("COSTING", "Resep", "Biaya teoretis memakai harga bahan terbaru") }
        item { SectionTitle("RINGKASAN RESEP") }
        item { InfoCard("Katalog resep", listOf("${recipes.size} resep tersimpan", "${items.size} baris bahan aktif", if (canEdit) "Mode pengelolaan resep aktif" else "Akses lihat resep"), badge = if (recipes.isEmpty()) "BELUM ADA DATA" else "AKTIF") }
        item { SectionTitle("DAFTAR RESEP") }
        if (canEdit) item { PrimaryButton("+  Buat resep", enabled = ingredients.isNotEmpty()) { adding = true } }
        if (ingredients.isEmpty()) item { EmptyState("Tambahkan bahan baku di Inventory terlebih dahulu.") }
        else if (recipes.isEmpty()) item { EmptyState("Belum ada resep standar.") }
        items(recipes, key = { it.id }) { recipe ->
            val cost = Summaries.recipeCost(recipe, items, byId)
            val details = buildList {
                if (cost != null && finance) {
                    add("Total ${Input.rupiah(cost.ingredientTotal.toDouble())} • ${Input.rupiah(cost.portionCost.toDouble())} per porsi")
                    add(
                        cost.foodCostPercent?.let {
                            "Harga jual ${Input.rupiah(recipe.sellingPriceRupiah.toDouble())} • food cost ${Input.quantity(it.toDouble())}%"
                        } ?: "Harga jual belum diisi"
                    )
                }
                items.filter { it.recipeId == recipe.id }.forEach { line ->
                    val item = byId[line.ingredientId] ?: return@forEach
                    add("• ${item.name}: ${Input.quantity(line.quantityBaseUnits)} ${item.baseUnit} (yield ${Input.quantity(line.yieldPercent)}%)")
                }
            }
            InfoCard(
                recipe.name, details, badge = "${Input.quantity(recipe.portions)} porsi",
                actions = if (!canEdit) null else {
                    {
                        TextButton(onClick = { editing = recipe }) { Text("Ubah") }
                        TextButton(onClick = { deleting = recipe }) { Text("Hapus", color = Negative) }
                    }
                }
            )
        }
    }

    if (adding) RecipeDialog(repo, null, emptyList(), ingredients) { adding = false }
    editing?.let { recipe ->
        RecipeDialog(repo, recipe, items.filter { it.recipeId == recipe.id }, ingredients) { editing = null }
    }
    deleting?.let { recipe ->
        ConfirmDialog("Hapus resep", "Hapus ${recipe.name}?", { deleting = null }) { repo.deleteRecipe(recipe.id) }
    }
}

@Composable
private fun RecipeDialog(
    repo: KitchenRepository,
    existing: RecipeEntity?,
    existingItems: List<RecipeItemEntity>,
    ingredients: List<IngredientEntity>,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var portions by remember { mutableStateOf(existing?.let { Input.editable(it.portions) } ?: "10") }
    var price by remember { mutableStateOf(existing?.sellingPriceRupiah?.takeIf { it > 0 }?.toString() ?: "") }
    var lines by remember {
        mutableStateOf(existingItems.map { RecipeLineDraft(it.ingredientId, it.quantityBaseUnits, it.yieldPercent) })
    }
    var selected by remember { mutableStateOf<IngredientEntity?>(null) }
    var quantity by remember { mutableStateOf("") }
    var yieldPercent by remember { mutableStateOf("100") }
    var lineError by remember { mutableStateOf<String?>(null) }

    val parsedQuantity = runCatching { Input.decimal(quantity) }.getOrNull()
    val parsedYield = runCatching { Input.decimal(yieldPercent) }.getOrNull()
    val canAddLine = selected != null && parsedQuantity != null && parsedQuantity > 0.0 &&
        parsedYield != null && parsedYield > 0.0 && parsedYield <= 100.0

    FormDialog(
        title = if (existing == null) "Buat resep" else "Ubah resep",
        onDismiss = onDismiss,
        confirmLabel = if (existing == null) "Simpan resep" else "Simpan perubahan",
        onSubmit = {
            require(quantity.isBlank()) { "Selesaikan atau kosongkan input bahan sebelum menyimpan resep." }
            repo.saveRecipe(existing?.id ?: 0L, name, Input.positive(portions, "Porsi"), price.toLongOrNull() ?: 0L, lines)
        }
    ) {
        FormNote(
            if (existing == null) "Buat standar resep dengan mengisi informasi dasar, lalu tambahkan semua bahan yang digunakan."
            else "Perbarui informasi resep dan komposisi bahan. Perubahan akan disimpan sebagai satu resep."
        )
        SectionTitle("1. INFORMASI RESEP")
        Field(name, { name = it }, "Nama resep", hint = "Contoh: Chicken Curry")
        Field(portions, { portions = it }, "Hasil resep (porsi)", number = true, hint = "Jumlah porsi dari satu kali produksi")
        Field(price, { price = it.filter(Char::isDigit) }, "Harga jual per porsi (opsional)", number = true)

        SectionTitle("2. TAMBAHKAN BAHAN")
        FormNote("Pilih bahan baku, masukkan jumlah yang digunakan, lalu tekan Tambah bahan.")
        Picker("Pilih bahan baku", ingredients, selected, { "${it.name} • ${it.baseUnit}" }) {
            selected = it
            lineError = null
        }
        Field(
            quantity,
            { quantity = it; lineError = null },
            "Jumlah digunakan (${selected?.baseUnit ?: "unit dasar"})",
            number = true,
            hint = "Masukkan jumlah bersih yang masuk ke resep"
        )
        Field(
            yieldPercent,
            { yieldPercent = it; lineError = null },
            "Yield bahan (%)",
            number = true,
            hint = "Gunakan 100 jika tidak ada susut bahan"
        )
        lineError?.let { Text(it, color = Negative) }
        PrimaryButton(
            text = "Tambah bahan",
            enabled = canAddLine,
            icon = null
        ) {
            val item = selected
            val amount = parsedQuantity
            val usable = parsedYield
            if (item == null || amount == null || amount <= 0.0 || usable == null || usable <= 0.0 || usable > 100.0) {
                lineError = "Periksa bahan, jumlah, dan yield. Yield harus 1–100%."
            } else if (lines.any { it.ingredientId == item.id }) {
                lineError = "Bahan ini sudah ada di daftar. Hapus baris lama jika ingin mengganti jumlahnya."
            } else {
                lines = lines + RecipeLineDraft(item.id, amount, usable)
                selected = null
                quantity = ""
                yieldPercent = "100"
                lineError = null
            }
        }

        SectionTitle("3. KOMPOSISI RESEP (${lines.size})")
        if (lines.isEmpty()) {
            EmptyState("Belum ada bahan. Tambahkan bahan satu per satu sebelum menyimpan resep.")
        } else {
            lines.forEachIndexed { index, line ->
                val item = ingredients.firstOrNull { it.id == line.ingredientId }
                DraftLine(
                    text = "${item?.name ?: "Bahan tidak ditemukan"}\n${Input.quantity(line.quantityBaseUnits)} ${item?.baseUnit ?: ""} • Yield ${Input.quantity(line.yieldPercent)}%",
                    onRemove = { lines = lines.filterIndexed { i, _ -> i != index } }
                )
            }
            FormNote("Periksa kembali daftar bahan sebelum menekan Simpan resep.")
        }
    }
}
