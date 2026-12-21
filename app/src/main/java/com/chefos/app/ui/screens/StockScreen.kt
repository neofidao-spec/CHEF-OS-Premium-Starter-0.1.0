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
import com.chefos.app.ui.Labels
import com.chefos.app.ui.components.*
import com.chefos.app.ui.theme.Warning

@Composable
fun StockScreen(repo: KitchenRepository, user: UserSession, modifier: Modifier = Modifier) {
    val ingredients = rememberList(repo) { repo.ingredients.observeAll() }
    val batches = rememberList(repo) { repo.kitchen.observeBatches() }
    val movements = rememberList(repo) { repo.kitchen.observeMovements(30) }
    val locations = rememberList(repo) { repo.kitchen.observeLocations() }
    val names = locations.associate { it.id to it.name }
    val onHand = Summaries.onHand(batches)
    val canAdjust = user.can(Permission.ADJUST_STOCK)
    var opening by remember { mutableStateOf<IngredientEntity?>(null) }
    var counting by remember { mutableStateOf<IngredientEntity?>(null) }
    var transferring by remember { mutableStateOf<IngredientEntity?>(null) }
    var addingLocation by remember { mutableStateOf(false) }

    ScreenList(modifier) {
        item {
            Header(
                "INVENTORY", "Stok",
                if (user.can(Permission.VIEW_FINANCE)) "Nilai stok ${Input.rupiah(Summaries.stockValue(batches))}"
                else "${locations.size} lokasi penyimpanan"
            )
        }
        item { SectionTitle("IKHTISAR PERSEDIAAN") }
        item { InfoCard("Kontrol stok", listOf("${ingredients.size} bahan terdaftar", "${batches.size} batch persediaan", "${ingredients.count { (onHand[it.id] ?: 0.0) < it.parLevelBaseUnits }} bahan di bawah par level", "${locations.size} lokasi penyimpanan"), badge = "FEFO") }
        if (user.can(Permission.MANAGE_MASTER)) item { TextButton(onClick = { addingLocation = true }) { Text("＋ Lokasi baru") } }
        item { SectionTitle("BAHAN & BATCH") }
        if (ingredients.isEmpty()) item { EmptyState("Tambahkan bahan baku terlebih dahulu.") }
        items(ingredients, key = { it.id }) { item ->
            val own = batches.filter { it.ingredientId == item.id }
            val quantity = onHand[item.id] ?: 0.0
            InfoCard(
                title = item.name,
                lines = listOf("Tersedia ${Input.quantity(quantity)} ${item.baseUnit}") + own.map { batch ->
                    "• ${Input.quantity(batch.quantityRemaining)} ${item.baseUnit} @${names[batch.locationId] ?: "?"}" +
                        (batch.expiryEpochDay?.let { " • exp ${Input.displayDate(it)}" } ?: "") + " • ${batch.reference}"
                },
                badge = if (quantity < item.parLevelBaseUnits) "DI BAWAH PAR" else null,
                badgeColor = Warning
            ) {
                if (canAdjust) {
                    TextButton(onClick = { opening = item }) { Text("Stok awal") }
                    TextButton(onClick = { counting = item }) { Text("Opname") }
                }
                if (locations.size > 1 && quantity > 0) TextButton(onClick = { transferring = item }) { Text("Transfer") }
            }
        }
        item { SectionTitle("PERGERAKAN TERAKHIR") }
        if (movements.isEmpty()) item { EmptyState("Belum ada pergerakan stok.") }
        items(movements, key = { "m${it.id}" }) { movement ->
            val name = ingredients.firstOrNull { it.id == movement.ingredientId }?.name ?: "Bahan"
            InfoCard(
                title = "$name  ${if (movement.quantity > 0) "+" else ""}${Input.quantity(movement.quantity)} ${movement.unit}",
                lines = listOf(
                    "${formatTime(movement.atEpochMillis)} • ${movement.actor} • ${names[movement.locationId] ?: "?"}",
                    movement.reference
                ),
                badge = Labels.movement(movement.type)
            )
        }
    }

    if (addingLocation) {
        var name by remember { mutableStateOf("") }
        FormDialog("Lokasi baru", { addingLocation = false }, { repo.addLocation(name) }) {
            Field(name, { name = it }, "Nama lokasi (mis. Chiller 1)")
        }
    }
    opening?.let { item ->
        var quantity by remember { mutableStateOf("") }
        var expiry by remember { mutableStateOf("") }
        var location by remember { mutableStateOf<LocationEntity?>(null) }
        val place = location ?: locations.firstOrNull()
        FormDialog("Stok awal: ${item.name}", { opening = null }, {
            repo.addOpeningStock(item.id, Input.positive(quantity, "Jumlah"), Input.epochDay(expiry), place?.id ?: DEFAULT_LOCATION_ID)
        }) {
            Field(quantity, { quantity = it }, "Jumlah (${item.baseUnit})", number = true)
            DateField(expiry, { expiry = it }, "Kedaluwarsa (opsional)")
            Picker("Lokasi", locations, place, { it.name }) { location = it }
        }
    }
    counting?.let { item ->
        var counted by remember { mutableStateOf("") }
        var location by remember { mutableStateOf<LocationEntity?>(null) }
        val place = location ?: locations.firstOrNull()
        val recorded = batches.filter { it.ingredientId == item.id && it.locationId == place?.id }.sumOf { it.quantityRemaining }
        FormDialog("Stock opname: ${item.name}", { counting = null }, {
            repo.stockCount(item.id, Input.nonNegative(counted, "Hasil hitung"), place?.id ?: DEFAULT_LOCATION_ID)
        }) {
            Picker("Lokasi", locations, place, { it.name }) { location = it }
            Text("Tercatat di lokasi ini: ${Input.quantity(recorded)} ${item.baseUnit}")
            Field(counted, { counted = it }, "Hasil hitung fisik (${item.baseUnit})", number = true)
        }
    }
    transferring?.let { item ->
        var quantity by remember { mutableStateOf("") }
        var from by remember { mutableStateOf<LocationEntity?>(null) }
        var to by remember { mutableStateOf<LocationEntity?>(null) }
        FormDialog("Transfer: ${item.name}", { transferring = null }, {
            repo.transfer(
                item.id, Input.positive(quantity, "Jumlah"),
                requireNotNull(from) { "Pilih lokasi asal." }.id, requireNotNull(to) { "Pilih lokasi tujuan." }.id
            )
        }) {
            Picker("Dari", locations, from, { it.name }) { from = it }
            Picker("Ke", locations, to, { it.name }) { to = it }
            Field(quantity, { quantity = it }, "Jumlah (${item.baseUnit})", number = true)
        }
    }
}
