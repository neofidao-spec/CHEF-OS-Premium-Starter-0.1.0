package com.chefos.app.ui.screens

import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.chefos.app.data.*
import com.chefos.app.domain.auth.Permission
import com.chefos.app.domain.auth.UserSession
import com.chefos.app.domain.common.Input
import com.chefos.app.ui.Labels
import com.chefos.app.ui.components.*
import com.chefos.app.ui.theme.Negative

@Composable
fun PurchasingScreen(repo: KitchenRepository, user: UserSession, modifier: Modifier = Modifier) {
    val canBuy = user.can(Permission.PURCHASE)
    val finance = user.can(Permission.VIEW_FINANCE)
    val locations = rememberList(repo) { repo.kitchen.observeLocations() }
    val suppliers = rememberList(repo) { repo.kitchen.observeSuppliers() }
    val orders = rememberList(repo) { repo.kitchen.observeOrders() }
    val lines = rememberList(repo) { repo.kitchen.observeOrderLines() }
    val ingredients = rememberList(repo) { repo.ingredients.observeAll() }
    var addingSupplier by remember { mutableStateOf(false) }
    var addingOrder by remember { mutableStateOf(false) }
    var receiving by remember { mutableStateOf<PurchaseOrderLineEntity?>(null) }
    var cancelling by remember { mutableStateOf<PurchaseOrderEntity?>(null) }
    var editingSupplier by remember { mutableStateOf<SupplierEntity?>(null) }
    var deletingSupplier by remember { mutableStateOf<SupplierEntity?>(null) }

    ScreenList(modifier) {
        item { Header("Pembelian", "${orders.count { it.status == OrderStatus.OPEN }} pesanan menunggu barang") }
        if (canBuy) {
            item { PrimaryButton("Buat pesanan", enabled = suppliers.isNotEmpty() && ingredients.isNotEmpty()) { addingOrder = true } }
            item { SecondaryButton("Tambah supplier") { addingSupplier = true } }
        }
        if (orders.isEmpty()) item {
            EmptyState(
                if (suppliers.isEmpty()) "Belum ada pesanan. Tambahkan supplier dulu, lalu buat pesanan."
                else "Belum ada pesanan."
            )
        }
        items(orders, key = { it.id }) { order ->
            val own = lines.filter { it.orderId == order.id }
            InfoCard(
                title = "PO-${order.id} • ${suppliers.firstOrNull { it.id == order.supplierId }?.name ?: ""}",
                lines = listOfNotNull(
                    formatTime(order.createdAtEpochMillis),
                    "Total ${Input.rupiah(own.sumOf { it.quantity * it.pricePerUnitRupiah })}".takeIf { finance }
                ),
                badge = Labels.order(order.status),
                body = {
                    own.forEach { line ->
                        val item = ingredients.firstOrNull { it.id == line.ingredientId }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "${item?.name}: diterima ${Input.quantity(line.receivedQuantity)} dari ${Input.quantity(line.quantity)} ${item?.purchaseUnit}",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            if (order.status == OrderStatus.OPEN && line.receivedQuantity < line.quantity) {
                                TextButton(onClick = { receiving = line }) { Text("Terima") }
                            }
                        }
                    }
                },
                actions = if (!canBuy || order.status != OrderStatus.OPEN) null else {
                    { TextButton(onClick = { cancelling = order }) { Text("Batalkan pesanan", color = Negative) } }
                }
            )
        }
        if (canBuy && suppliers.isNotEmpty()) {
            item { SectionTitle("Supplier") }
            items(suppliers, key = { "s${it.id}" }) { supplier ->
                InfoCard(
                    supplier.name,
                    listOf(supplier.phone.ifBlank { "Telepon belum diisi" })
                ) {
                    TextButton(onClick = { editingSupplier = supplier }) { Text("Ubah") }
                    TextButton(onClick = { deletingSupplier = supplier }) { Text("Hapus", color = Negative) }
                }
            }
        }
    }

    if (addingSupplier) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        FormDialog("Supplier baru", { addingSupplier = false }, { repo.addSupplier(name, phone) }) {
            Field(name, { name = it }, "Nama supplier")
            Field(phone, { phone = it }, "Telepon (opsional)")
        }
    }
    if (addingOrder) OrderDialog(repo, suppliers, ingredients) { addingOrder = false }
    editingSupplier?.let { supplier ->
        var name by remember { mutableStateOf(supplier.name) }
        var phone by remember { mutableStateOf(supplier.phone) }
        FormDialog("Ubah supplier", { editingSupplier = null }, {
            repo.updateSupplier(supplier.copy(name = name, phone = phone))
        }) {
            Field(name, { name = it }, "Nama supplier")
            Field(phone, { phone = it }, "Telepon (opsional)")
        }
    }
    deletingSupplier?.let { supplier ->
        ConfirmDialog("Hapus supplier", "${supplier.name} akan dihapus.", { deletingSupplier = null }, confirmLabel = "Hapus") {
            repo.deleteSupplier(supplier)
        }
    }
    receiving?.let { line ->
        val item = ingredients.firstOrNull { it.id == line.ingredientId }
        var quantity by remember { mutableStateOf(Input.editable(line.quantity - line.receivedQuantity)) }
        var expiry by remember { mutableStateOf("") }
        var price by remember { mutableStateOf(line.pricePerUnitRupiah.toString()) }
        var invoice by remember { mutableStateOf("") }
        var location by remember { mutableStateOf<LocationEntity?>(null) }
        val place = location ?: locations.firstOrNull()
        FormDialog("Terima ${item?.name}", { receiving = null }, {
            repo.receive(
                line.id, Input.positive(quantity, "Jumlah"), Input.epochDay(expiry),
                if (finance) requireNotNull(price.toLongOrNull()) { "Isi harga di nota." } else null, invoice,
                place?.id ?: DEFAULT_LOCATION_ID
            )
        }) {
            Field(quantity, { quantity = it }, "Jumlah diterima (${item?.purchaseUnit})", number = true)
            DateField(expiry, { expiry = it }, "Kedaluwarsa (opsional)")
            if (finance) Field(price, { price = it.filter(Char::isDigit) }, "Harga di nota per ${item?.purchaseUnit} (Rp)", number = true)
            Field(invoice, { invoice = it }, "Nomor nota (opsional)")
            Picker("Lokasi simpan", locations, place, { it.name }) { location = it }
        }
    }
    cancelling?.let { order ->
        ConfirmDialog("Batalkan PO-${order.id}", "Sisa barang tidak akan bisa diterima.", { cancelling = null }, confirmLabel = "Batalkan pesanan") {
            repo.cancelOrder(order.id)
        }
    }
}

@Composable
private fun OrderDialog(
    repo: KitchenRepository,
    suppliers: List<SupplierEntity>,
    ingredients: List<IngredientEntity>,
    onDismiss: () -> Unit
) {
    var supplier by remember { mutableStateOf<SupplierEntity?>(null) }
    var lines by remember { mutableStateOf(emptyList<OrderLineDraft>()) }
    var selected by remember { mutableStateOf<IngredientEntity?>(null) }
    var quantity by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var lineError by remember { mutableStateOf<String?>(null) }

    FormDialog("Pesanan beli", onDismiss, {
        // Accept the last completed line directly on Save as well as through
        // "Tambah ke PO". This avoids silently losing the line when users
        // expect the primary Save action to include the values still in fields.
        val pendingLine = if (selected != null || quantity.isNotBlank() || price.isNotBlank()) {
            val item = requireNotNull(selected) { "Pilih bahan untuk baris terakhir." }
            val amount = Input.decimal(quantity)
            require(amount != null && amount > 0.0) { "Jumlah pesanan harus lebih besar dari nol." }
            val unitPrice = price.toLongOrNull()
            require(unitPrice != null && unitPrice >= 0L) { "Isi harga per unit beli yang valid." }
            OrderLineDraft(item.id, amount, unitPrice)
        } else null
        val finalLines = lines + listOfNotNull(pendingLine)
        require(finalLines.isNotEmpty()) { "Tambahkan minimal satu bahan ke pesanan." }
        repo.createOrder(requireNotNull(supplier) { "Pilih supplier." }.id, finalLines)
    }) {
        Picker("Supplier", suppliers, supplier, { it.name }) { supplier = it }
        FormNote("Satu bahan: isi lalu Simpan. Lebih dari satu: tekan Tambah bahan lain setelah tiap bahan.")
        lines.forEachIndexed { index, line ->
            val item = ingredients.firstOrNull { it.id == line.ingredientId }
            DraftLine("${item?.name}: ${Input.quantity(line.quantity)} ${item?.purchaseUnit}") { lines = lines.filterIndexed { i, _ -> i != index } }
        }
        Picker("Bahan", ingredients, selected, { it.name }) {
            selected = it
            price = it.purchasePriceRupiah.toString()
        }
        Field(quantity, { quantity = it }, "Jumlah (${selected?.purchaseUnit ?: "unit beli"})", number = true)
        Field(price, { price = it.filter(Char::isDigit) }, "Harga per unit beli (Rp)", number = true)
        lineError?.let { Text(it, color = Negative) }
        TextButton(onClick = {
            val item = selected
            val amount = Input.decimal(quantity)
            val unitPrice = price.toLongOrNull()
            if (item == null || amount == null || amount <= 0 || unitPrice == null) {
                lineError = "Pilih bahan, isi jumlah dan harga."
            } else {
                lines = lines + OrderLineDraft(item.id, amount, unitPrice)
                selected = null
                quantity = ""
                price = ""
                lineError = null
            }
        }) { Text("Tambah bahan lain") }
    }
}
