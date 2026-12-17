package com.chefos.app.ui.screens

import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.chefos.app.data.*
import com.chefos.app.domain.common.Input
import com.chefos.app.ui.components.*
import com.chefos.app.ui.theme.Warning

@Composable
fun StockScreen(repo: KitchenRepository, modifier: Modifier = Modifier) {
    val ingredients = rememberList(repo) { repo.ingredients.observeAll() }
    val batches = rememberList(repo) { repo.kitchen.observeBatches() }
    val movements = rememberList(repo) { repo.kitchen.observeMovements(30) }
    val onHand = Summaries.onHand(batches)
    var opening by remember { mutableStateOf<IngredientEntity?>(null) }
    var counting by remember { mutableStateOf<IngredientEntity?>(null) }

    ScreenList(modifier) {
        item { Header("INVENTORY", "Stock", "Nilai stok ${Input.rupiah(Summaries.stockValue(batches))}") }
        if (ingredients.isEmpty()) item { EmptyState("Tambahkan bahan baku terlebih dahulu.") }
        items(ingredients, key = { it.id }) { item ->
            val own = batches.filter { it.ingredientId == item.id }
            val quantity = onHand[item.id] ?: 0.0
            InfoCard(
                title = item.name,
                lines = listOf("Tersedia ${Input.quantity(quantity)} ${item.baseUnit}") + own.map { batch ->
                    "• ${Input.quantity(batch.quantityRemaining)} ${item.baseUnit}" +
                        (batch.expiryEpochDay?.let { " • exp ${Input.date(it)}" } ?: "") + " • ${batch.reference}"
                },
                badge = if (quantity < item.parLevelBaseUnits) "DI BAWAH PAR" else null,
                badgeColor = Warning
            ) {
                TextButton(onClick = { opening = item }) { Text("Stok awal") }
                TextButton(onClick = { counting = item }) { Text("Opname") }
            }
        }
        item { SectionTitle("PERGERAKAN TERAKHIR") }
        if (movements.isEmpty()) item { EmptyState("Belum ada pergerakan stok.") }
        items(movements, key = { "m${it.id}" }) { movement ->
            val name = ingredients.firstOrNull { it.id == movement.ingredientId }?.name ?: "Bahan"
            InfoCard(
                title = "$name  ${if (movement.quantity > 0) "+" else ""}${Input.quantity(movement.quantity)} ${movement.unit}",
                lines = listOf("${formatTime(movement.atEpochMillis)} • ${movement.actor} • ${movement.reference}"),
                badge = movement.type
            )
        }
    }

    opening?.let { item ->
        var quantity by remember { mutableStateOf("") }
        var expiry by remember { mutableStateOf("") }
        FormDialog("Stok awal: ${item.name}", { opening = null }, {
            repo.addOpeningStock(item.id, Input.positive(quantity, "Jumlah"), Input.epochDay(expiry))
        }) {
            Field(quantity, { quantity = it }, "Jumlah (${item.baseUnit})", number = true)
            Field(expiry, { expiry = it }, "Kedaluwarsa yyyy-mm-dd (opsional)")
        }
    }
    counting?.let { item ->
        var counted by remember { mutableStateOf("") }
        FormDialog("Stock opname: ${item.name}", { counting = null }, {
            repo.stockCount(item.id, Input.nonNegative(counted, "Hasil hitung"))
        }) {
            Text("Tercatat: ${Input.quantity(onHand[item.id] ?: 0.0)} ${item.baseUnit}")
            Field(counted, { counted = it }, "Hasil hitung fisik (${item.baseUnit})", number = true)
        }
    }
}
