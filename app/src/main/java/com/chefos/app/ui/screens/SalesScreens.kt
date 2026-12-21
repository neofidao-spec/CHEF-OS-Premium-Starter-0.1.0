package com.chefos.app.ui.screens

import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.chefos.app.data.*
import com.chefos.app.domain.common.Input
import com.chefos.app.ui.components.*
import com.chefos.app.ui.theme.Negative
import java.time.LocalDate
import java.time.ZoneId

private const val PERIOD_DAYS = 30L

@Composable
fun SalesScreen(repo: KitchenRepository, modifier: Modifier = Modifier) {
    val recipes = rememberList(repo) { repo.kitchen.observeRecipes() }
    val sales = rememberList(repo) { repo.kitchen.observeSales() }
    var adding by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<SaleEntity?>(null) }

    ScreenList(modifier) {
        item { Header("PENJUALAN", "Penjualan", "Penjualan tidak memotong stok; stok berkurang lewat produksi") }
        item { InfoCard("Ikhtisar 30 hari", listOf("${sales.count { it.epochDay >= repo.today() - 29 }} transaksi tercatat", "${Input.quantity(sales.filter { it.epochDay >= repo.today() - 29 }.sumOf { it.portions })} porsi terjual", "Pendapatan ${Input.rupiah(sales.filter { it.epochDay >= repo.today() - 29 }.sumOf { it.portions * it.pricePerPortionRupiah })}"), badge = "30 HARI") }
        item { SectionTitle("RIWAYAT PENJUALAN") }
        item { PrimaryButton("+  Catat penjualan", enabled = recipes.isNotEmpty()) { adding = true } }
        if (sales.isEmpty()) item { EmptyState("Belum ada penjualan.") }
        items(sales.take(60), key = { it.id }) { sale ->
            InfoCard(
                "${sale.recipeName} • ${Input.quantity(sale.portions)} porsi",
                listOf("${Input.date(sale.epochDay)} • ${Input.rupiah(sale.portions * sale.pricePerPortionRupiah)} • ${sale.actor}")
            ) { TextButton(onClick = { deleting = sale }) { Text("Hapus", color = Negative) } }
        }
    }

    if (adding) {
        var recipe by remember { mutableStateOf<RecipeEntity?>(null) }
        var portions by remember { mutableStateOf("") }
        var price by remember { mutableStateOf("") }
        var date by remember { mutableStateOf(Input.date(repo.today())) }
        FormDialog("Penjualan", { adding = false }, {
            repo.recordSale(
                requireNotNull(recipe) { "Pilih resep." }.id, Input.positive(portions, "Porsi"),
                requireNotNull(price.toLongOrNull()) { "Isi harga jual." },
                requireNotNull(Input.epochDay(date)) { "Isi tanggal." }
            )
        }) {
            Picker("Resep", recipes, recipe, { it.name }) {
                recipe = it
                price = if (it.sellingPriceRupiah > 0) it.sellingPriceRupiah.toString() else ""
            }
            Field(portions, { portions = it }, "Porsi terjual", number = true)
            Field(price, { price = it.filter(Char::isDigit) }, "Harga per porsi (Rp)", number = true)
            DateField(date, { date = it }, "Tanggal")
        }
    }
    deleting?.let { sale ->
        ConfirmDialog("Hapus penjualan", "${sale.recipeName}, ${Input.date(sale.epochDay)}", { deleting = null }) {
            repo.deleteSale(sale)
        }
    }
}

@Composable
fun PerformanceScreen(repo: KitchenRepository, modifier: Modifier = Modifier) {
    val today = repo.today()
    val fromDay = today - (PERIOD_DAYS - 1)
    val zone = ZoneId.systemDefault()
    val sinceMillis = LocalDate.ofEpochDay(fromDay).atStartOfDay(zone).toInstant().toEpochMilli()
    val untilExclusiveMillis = LocalDate.ofEpochDay(today).plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
    val sales = rememberList(repo) { repo.kitchen.observeSales() }
    val lines = rememberList(repo) { repo.kitchen.observeSaleLines() }
    val movements = rememberList(sinceMillis) { repo.kitchen.observeMovementsSince(sinceMillis) }
    val shifts = rememberList(repo) { repo.kitchen.observeShifts() }
    val receipts = rememberList(repo) { repo.kitchen.observeReceipts() }
    val ingredients = rememberList(repo) { repo.ingredients.observeAll() }
    val recipes = rememberList(repo) { repo.kitchen.observeRecipes() }
    val items = rememberList(repo) { repo.kitchen.observeRecipeItems() }

    val result = Summaries.performance(sales, movements, shifts, fromDay, today, untilExclusiveMillis)
    val byId = ingredients.associateBy { it.id }
    val usage = Summaries.usage(sales, lines, movements, fromDay, today, untilExclusiveMillis)
        .sortedByDescending { Math.abs(it.actual - it.theoretical) }
    val invoiceVariance = receipts.filter { it.atEpochMillis >= sinceMillis && it.atEpochMillis < untilExclusiveMillis }
        .sumOf { (it.invoicePriceRupiah - it.orderedPriceRupiah) * it.quantity }

    fun percent(value: Double?) = value?.let { "${Input.quantity(it)}%" } ?: "—"

    ScreenList(modifier) {
        item { Header("KINERJA", "Kinerja", "30 hari terakhir • sejak ${Input.date(fromDay)}") }
        item {
            InfoCard(
                "Food cost",
                listOf(
                    "Food cost aktual: ${percent(result.actualFoodCostPercent)} (${Input.rupiah(result.actualCost)})",
                    "Food cost teoretis: ${percent(result.theoreticalFoodCostPercent)} (${Input.rupiah(result.theoreticalCost)})",
                    "Selisih aktual − teoretis: ${Input.rupiah(result.variance)}"
                )
            )
        }
        item {
            InfoCard(
                "Laba kotor",
                listOf(
                    "Pendapatan: ${Input.rupiah(result.revenue)}",
                    "Tenaga kerja: ${percent(result.labourPercent)} (${Input.rupiah(result.labourCost)})",
                    "Setelah bahan dan tenaga kerja: ${Input.rupiah(result.margin)}",
                    "Selisih invoice terhadap PO: ${Input.rupiah(invoiceVariance)}"
                )
            )
        }
        item { SectionTitle("PEMAKAIAN BAHAN") }
        if (usage.isEmpty()) item { EmptyState("Belum ada pemakaian atau penjualan pada periode ini.") }
        items(usage, key = { "use${it.ingredientId}" }) {
            val item = byId[it.ingredientId]
            InfoCard(
                item?.name ?: "Bahan",
                listOf(
                    "Teoretis ${Input.quantity(it.theoretical)} • aktual ${Input.quantity(it.actual)} ${item?.baseUnit ?: ""}",
                    "Biaya aktual ${Input.rupiah(it.actualCost)}"
                )
            )
        }
        item { SectionTitle("MARGIN MENU") }
        items(recipes, key = { "menu${it.id}" }) { recipe ->
            val cost = Summaries.recipeCost(recipe, items, byId)
            if (cost != null && recipe.sellingPriceRupiah > 0) {
                InfoCard(
                    recipe.name,
                    listOf("Margin per porsi ${Input.rupiah(recipe.sellingPriceRupiah - cost.portionCost.toDouble())}"),
                    badge = cost.foodCostPercent?.let { "${Input.quantity(it.toDouble())}%" }
                )
            } else {
                InfoCard(recipe.name, listOf("Harga jual belum diisi."))
            }
        }
    }
}
