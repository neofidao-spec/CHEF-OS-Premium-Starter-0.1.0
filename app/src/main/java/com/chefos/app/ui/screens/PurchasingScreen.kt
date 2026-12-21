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
import com.chefos.app.ui.theme.Negative
import com.chefos.app.ui.theme.TextMuted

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
        item { Header("PEMBELIAN", "Pesanan", "${suppliers.size} supplier • ${orders.count { it.status == OrderStatus.OPEN }} PO terbuka") }
        item { InfoCard("Ikhtisar pengadaan", listOf("${suppliers.size} supplier terdaftar", "${orders.count { it.status == OrderStatus.OPEN }} purchase order terbuka", "${orders.count { it.status != OrderStatus.OPEN }} pesanan selesai atau dibatalkan", "${lines.count { it.receivedQuantity < it.quantity }} baris menunggu penerimaan"), badge = "PROCUREMENT") }
        item { SectionTitle("AKSI PENGADAAN") }
        if (canBuy) item { PrimaryButton("+  Tambah supplier") { addingSupplier = true } }
        if (canBuy) item { PrimaryButton("+  Buat purchase order", enabled = suppliers.isNotEmpty() && ingredients.isNotEmpty()) { addingOrder = true } }
        if (suppliers.isEmpty()) item { EmptyState("Belum ada supplier. Tambahkan supplier terlebih dahulu untuk membuat pesanan.") }
        if (canBuy) {
            item { SectionTitle("SUPPLIER") }
            if (suppliers.isEmpty()) item { Text("Belum ada supplier.", color = TextMuted) }
            items(suppliers, key = { "s${it.id}" }) { supplier ->
                InfoCard(
                    supplier.name,
                    listOfNotNull(supplier.phone.ifBlank { null }).ifEmpty { listOf("Telepon belum diisi") },
                    badge = "SUPPLIER"
                ) {
                    TextButton(onClick = { editingSupplier = supplier }) { Text("Ubah") }
                    TextButton(onClick = { deletingSupplier = supplier }) { Text("Hapus", color = Negative) }
                }
            }
        }
        if (orders.isEmpty()) item { EmptyState("Belum ada pesanan. Perlu minimal satu supplier dan satu bahan.") }
        items(orders, key = { it.id }) { order ->
            val own = lines.filter { it.orderId == order.id }
            InfoCard(
                title = "PO-${order.id} • ${suppliers.firstOrNull { it.id == order.supplierId }?.name ?: ""}",
                lines = listOfNotNull(
                    formatTime(order.createdAtEpochMillis),
                    "Total ${Input.rupiah(own.sumOf { it.quantity * it.pricePerUnitRupiah })}".takeIf { finance }
                ),
                badge = Labels.order(order.status)
            ) {
                if (canBuy && order.status == OrderStatus.OPEN) TextButton(onClick = { cancelling = order }) { Text("Batalkan", color = Negative) }
            }
            own.forEach { line ->
                val item = ingredients.firstOrNull { it.id == line.ingredientId }
                InfoCard(
                    title = item?.name ?: "",
                    lines = listOf("Diterima ${Input.quantity(line.receivedQuantity)} / ${Input.quantity(line.quantity)} ${item?.purchaseUnit}")
                ) {
                    if (order.status == OrderStatus.OPEN && line.receivedQuantity < line.quantity) {
                        TextButton(onClick = { receiving = line }) { Text("Terima barang") }
                    }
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
        ConfirmDialog("Hapus supplier", "${supplier.name} akan dihapus.", { deletingSupplier = null }) {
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
                if (finance) requireNotNull(price.toLongOrNull()) { "Isi harga invoice." } else null, invoice,
                place?.id ?: DEFAULT_LOCATION_ID
            )
        }) {
            Field(quantity, { quantity = it }, "Jumlah diterima (${item?.purchaseUnit})", number = true)
            DateField(expiry, { expiry = it }, "Kedaluwarsa (opsional)")
            if (finance) Field(price, { price = it.filter(Char::isDigit) }, "Harga invoice per unit (Rp)", number = true)
            Field(invoice, { invoice = it }, "Nomor invoice (opsional)")
            Picker("Lokasi simpan", locations, place, { it.name }) { location = it }
        }
    }
    cancelling?.let { order ->
        ConfirmDialog("Batalkan PO-${order.id}", "Sisa barang tidak akan bisa diterima.", { cancelling = null }) {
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

    FormDialog("Purchase order", onDismiss, {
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
        require(finalLines.isNotEmpty()) { "Tambahkan minimal satu bahan ke purchase order." }
        repo.createOrder(requireNotNull(supplier) { "Pilih supplier." }.id, finalLines)
    }) {
        Picker("Supplier", suppliers, supplier, { it.name }) { supplier = it }
        FormNote("Isi bahan, jumlah, dan harga. Tekan Simpan untuk menyimpan PO; tombol Tambah ke PO bisa dipakai untuk menambahkan beberapa bahan.")
        lines.forEachIndexed { index, line ->
            val item = ingredients.firstOrNull { it.id == line.ingredientId }
            TextButton(onClick = { lines = lines.filterIndexed { i, _ -> i != index } }) {
                DraftLine("${item?.name}: ${Input.quantity(line.quantity)} ${item?.purchaseUnit}") { lines = lines.filterIndexed { i, _ -> i != index } }
            }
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
        }) { Text("Tambah ke PO") }
    }
}
