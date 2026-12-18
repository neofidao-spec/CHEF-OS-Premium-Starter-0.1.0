package com.chefos.app.data

import androidx.room.withTransaction
import com.chefos.app.domain.auth.Access
import com.chefos.app.domain.auth.Permission
import com.chefos.app.domain.auth.UserSession
import com.chefos.app.domain.common.Input
import com.chefos.app.domain.costing.RecipeCosting
import com.chefos.app.domain.ingredients.IngredientDraft
import com.chefos.app.domain.ingredients.IngredientValidator
import com.chefos.app.domain.inventory.BatchStock
import com.chefos.app.domain.inventory.ReceivingRules
import com.chefos.app.domain.inventory.StockAllocator
import com.chefos.app.domain.safety.FoodSafetyRules
import java.time.Instant
import java.time.ZoneId

data class RecipeLineDraft(val ingredientId: Long, val quantityBaseUnits: Double, val yieldPercent: Double)
data class OrderLineDraft(val ingredientId: Long, val quantity: Double, val pricePerUnitRupiah: Long)

/**
 * All writes go through here so that every multi-step change is one transaction
 * with a responsible person and an audit trail.
 */
class KitchenRepository(
    private val db: ChefDatabase,
    private val currentUser: () -> UserSession?,
    private val clock: () -> Long = System::currentTimeMillis,
    private val zone: ZoneId = ZoneId.systemDefault()
) {
    val ingredients = db.ingredientDao()
    val kitchen = db.kitchenDao()

    fun today(): Long = Instant.ofEpochMilli(clock()).atZone(zone).toLocalDate().toEpochDay()

    private fun actor(): String = requireNotNull(currentUser()) { "Silakan masuk terlebih dahulu." }.name

    /** Rights are enforced here, not only by hiding buttons. */
    private suspend fun authorize(permission: Permission): UserSession {
        val session = requireNotNull(currentUser()) { "Silakan masuk terlebih dahulu." }
        val persisted = requireNotNull(kitchen.user(session.userId)) { "Akun tidak lagi tersedia. Silakan masuk kembali." }
        require(persisted.active) { "Akun ini telah dinonaktifkan. Silakan masuk kembali." }
        val role = com.chefos.app.domain.auth.Role.valueOf(persisted.role)
        require(Access.can(role, permission)) { "Peran ${role.label} tidak diizinkan untuk tindakan ini." }
        return UserSession(persisted.id, persisted.name, role)
    }

    private suspend fun audit(action: String, detail: String) =
        kitchen.insertAudit(AuditEventEntity(atEpochMillis = clock(), actor = actor(), action = action, detail = detail))

    private suspend fun ingredient(id: Long): IngredientEntity =
        requireNotNull(ingredients.byId(id)) { "Bahan tidak ditemukan." }

    // Ingredients -----------------------------------------------------------

    suspend fun saveIngredient(id: Long, draft: IngredientDraft) = db.withTransaction {
        authorize(Permission.MANAGE_MASTER)
        IngredientValidator.validate(draft)?.let { throw IllegalArgumentException(it) }
        val old = if (id == 0L) null else ingredient(id)
        if (old != null && old.baseUnit != draft.baseUnit) {
            require(ingredients.usageCount(id) == 0) { "Unit dasar tidak bisa diubah karena bahan sudah dipakai." }
        }
        if (old != null && (old.purchaseUnit != draft.purchaseUnit || old.baseUnitsPerPurchaseUnit != draft.baseUnitsPerPurchaseUnit)) {
            require(ingredients.openOrderCount(id) == 0) { "Selesaikan atau batalkan PO terbuka sebelum mengubah satuan beli." }
        }
        val entity = IngredientEntity(
            id = id,
            name = draft.name.trim(),
            category = draft.category,
            purchaseUnit = draft.purchaseUnit,
            baseUnit = draft.baseUnit,
            purchasePriceRupiah = draft.purchasePriceRupiah,
            baseUnitsPerPurchaseUnit = draft.baseUnitsPerPurchaseUnit,
            parLevelBaseUnits = draft.parLevelBaseUnits,
            createdAtEpochMillis = old?.createdAtEpochMillis ?: clock()
        )
        if (old == null) ingredients.insert(entity) else ingredients.update(entity)
        audit(if (old == null) "Tambah bahan" else "Ubah bahan", "${entity.name}: ${entity.purchasePriceRupiah}/${entity.purchaseUnit}")
    }

    suspend fun deleteIngredient(id: Long) = db.withTransaction {
        authorize(Permission.MANAGE_MASTER)
        val item = ingredient(id)
        require(ingredients.usageCount(id) == 0) { "${item.name} masih dipakai resep, stok, atau pesanan." }
        ingredients.deleteById(id)
        audit("Hapus bahan", item.name)
    }

    // Recipes ---------------------------------------------------------------

    suspend fun saveRecipe(id: Long, name: String, portions: Double, sellingPrice: Long, lines: List<RecipeLineDraft>) =
        db.withTransaction {
        authorize(Permission.MANAGE_MASTER)
            require(name.isNotBlank()) { "Nama resep wajib diisi." }
            require(portions.isFinite() && portions > 0.0) { "Porsi harus lebih besar dari nol." }
            require(sellingPrice >= 0) { "Harga jual tidak boleh negatif." }
            require(lines.isNotEmpty()) { "Resep memerlukan minimal satu bahan." }
            lines.forEach {
                require(it.quantityBaseUnits.isFinite() && it.quantityBaseUnits > 0.0) { "Jumlah bahan harus lebih besar dari nol." }
                require(it.yieldPercent > 0.0 && it.yieldPercent <= 100.0) { "Yield harus di antara 0 dan 100%." }
            }
            val old = if (id == 0L) null else requireNotNull(kitchen.recipe(id)) { "Resep tidak ditemukan." }
            val entity = RecipeEntity(id, name.trim(), portions, sellingPrice, old?.createdAtEpochMillis ?: clock())
            val recipeId = if (old == null) {
                kitchen.insertRecipe(entity)
            } else {
                kitchen.updateRecipe(entity)
                kitchen.deleteRecipeItems(id)
                id
            }
            kitchen.insertRecipeItems(lines.map {
                RecipeItemEntity(recipeId = recipeId, ingredientId = it.ingredientId, quantityBaseUnits = it.quantityBaseUnits, yieldPercent = it.yieldPercent)
            })
            audit(if (old == null) "Tambah resep" else "Ubah resep", entity.name)
        }

    suspend fun deleteRecipe(id: Long) = db.withTransaction {
        authorize(Permission.MANAGE_MASTER)
        val recipe = requireNotNull(kitchen.recipe(id)) { "Resep tidak ditemukan." }
        kitchen.deleteRecipe(id)
        audit("Hapus resep", recipe.name)
    }

    // Stock -----------------------------------------------------------------

    private suspend fun location(id: Long): LocationEntity =
        requireNotNull(kitchen.location(id)) { "Lokasi tidak ditemukan." }

    suspend fun addLocation(name: String) = db.withTransaction {
        authorize(Permission.MANAGE_MASTER)
        require(name.isNotBlank()) { "Nama lokasi wajib diisi." }
        kitchen.insertLocation(LocationEntity(name = name.trim()))
        audit("Tambah lokasi", name.trim())
    }

    private suspend fun move(
        item: IngredientEntity, batchId: Long, quantity: Double, unitCost: Double,
        type: MovementType, reference: String, locationId: Long
    ) = kitchen.insertMovement(
        StockMovementEntity(ingredientId = item.id, batchId = batchId, type = type.name, quantity = quantity,
            unit = item.baseUnit, unitCost = unitCost, atEpochMillis = clock(), reference = reference,
            actor = actor(), locationId = locationId)
    )

    private suspend fun addBatch(
        item: IngredientEntity, quantity: Double, unitCost: Double, expiry: Long?,
        type: MovementType, reference: String, locationId: Long, receivedAt: Long = clock()
    ) {
        location(locationId)
        val batchId = kitchen.insertBatch(
            StockBatchEntity(ingredientId = item.id, quantityRemaining = quantity, unitCost = unitCost,
                receivedAtEpochMillis = receivedAt, expiryEpochDay = expiry, reference = reference, locationId = locationId)
        )
        move(item, batchId, quantity, unitCost, type, reference, locationId)
    }

    /** Draws stock FEFO/FIFO, optionally from one location, and returns the batches used with their cost. */
    private suspend fun consume(
        item: IngredientEntity, quantity: Double, type: MovementType, reference: String,
        includeExpired: Boolean, locationId: Long? = null
    ): List<Pair<StockBatchEntity, Double>> {
        val batches = kitchen.batches(item.id).filter { locationId == null || it.locationId == locationId }
        val takes = try {
            StockAllocator.allocate(
                batches.map { BatchStock(it.id, it.quantityRemaining, it.unitCost, it.receivedAtEpochMillis, it.expiryEpochDay) },
                quantity, today(), includeExpired
            )
        } catch (e: IllegalArgumentException) {
            throw IllegalArgumentException("${item.name}: ${e.message}")
        }
        val byId = batches.associateBy { it.id }
        return takes.map { take ->
            val batch = byId.getValue(take.batchId)
            kitchen.reduceBatch(take.batchId, take.quantity)
            move(item, take.batchId, -take.quantity, take.unitCost, type, reference, batch.locationId)
            batch to take.quantity
        }
    }

    private fun List<Pair<StockBatchEntity, Double>>.cost(): Double = sumOf { (batch, used) -> batch.unitCost * used }

    private fun currentUnitCost(item: IngredientEntity): Double =
        IngredientValidator.costPerBaseUnit(item.purchasePriceRupiah, item.baseUnitsPerPurchaseUnit)

    suspend fun addOpeningStock(ingredientId: Long, quantity: Double, expiry: Long?, locationId: Long = DEFAULT_LOCATION_ID) =
        db.withTransaction {
            authorize(Permission.ADJUST_STOCK)
            require(quantity.isFinite() && quantity > 0.0) { "Jumlah harus lebih besar dari nol." }
            val item = ingredient(ingredientId)
            addBatch(item, quantity, currentUnitCost(item), expiry, MovementType.OPENING, "Stok awal", locationId)
            audit("Stok awal", "${item.name}: ${Input.quantity(quantity)} ${item.baseUnit}")
        }

    /** Sets the on-hand stock of one location to the counted value by recording an adjustment. */
    suspend fun stockCount(ingredientId: Long, counted: Double, locationId: Long = DEFAULT_LOCATION_ID) = db.withTransaction {
        authorize(Permission.ADJUST_STOCK)
        require(counted.isFinite() && counted >= 0.0) { "Hasil hitung tidak boleh negatif." }
        val item = ingredient(ingredientId)
        val place = location(locationId)
        val onHand = kitchen.batches(ingredientId).filter { it.locationId == locationId }.sumOf { it.quantityRemaining }
        val difference = counted - onHand
        when {
            difference > StockAllocator.EPSILON ->
                addBatch(item, difference, currentUnitCost(item), null, MovementType.ADJUSTMENT, "Stock opname", locationId)
            difference < -StockAllocator.EPSILON ->
                consume(item, -difference, MovementType.ADJUSTMENT, "Stock opname", includeExpired = true, locationId = locationId)
        }
        audit("Stock opname", "${item.name} @${place.name}: ${Input.quantity(onHand)} → ${Input.quantity(counted)} ${item.baseUnit}")
    }

    /** Moves stock between locations; expiry date, cost and age travel with it. */
    suspend fun transfer(ingredientId: Long, quantity: Double, fromId: Long, toId: Long) = db.withTransaction {
        authorize(Permission.OPERATE)
        require(fromId != toId) { "Lokasi asal dan tujuan harus berbeda." }
        val item = ingredient(ingredientId)
        val from = location(fromId)
        val to = location(toId)
        val reference = "${from.name} → ${to.name}"
        consume(item, quantity, MovementType.TRANSFER, reference, includeExpired = true, locationId = fromId)
            .forEach { (batch, used) ->
                addBatch(item, used, batch.unitCost, batch.expiryEpochDay, MovementType.TRANSFER, reference, toId,
                    receivedAt = batch.receivedAtEpochMillis)
            }
        audit("Transfer stok", "${item.name}: ${Input.quantity(quantity)} ${item.baseUnit}, $reference")
    }

    // Purchasing ------------------------------------------------------------

    suspend fun addSupplier(name: String, phone: String) = db.withTransaction {
        authorize(Permission.PURCHASE)
        require(name.isNotBlank()) { "Nama supplier wajib diisi." }
        kitchen.insertSupplier(SupplierEntity(name = name.trim(), phone = phone.trim()))
        audit("Tambah supplier", name.trim())
    }

    suspend fun updateSupplier(supplier: SupplierEntity) = db.withTransaction {
        authorize(Permission.PURCHASE)
        require(supplier.name.isNotBlank()) { "Nama supplier wajib diisi." }
        kitchen.updateSupplier(supplier.copy(name = supplier.name.trim(), phone = supplier.phone.trim()))
        audit("Ubahu supplier", supplier.name.trim())
    }

    suspend fun deleteSupplier(supplier: SupplierEntity) = db.withTransaction {
        authorize(Permission.PURCHASE)
        val inUse = kitchen.orderLinesForSupplier(supplier.id).isNotEmpty()
        require(!inUse) { "Supplier masih dipakai pada pesanan." }
        kitchen.deleteSupplier(supplier.id)
        audit("Hapus supplier", supplier.name.trim())
    }

    suspend fun createOrder(supplierId: Long, lines: List<OrderLineDraft>) = db.withTransaction {
        authorize(Permission.PURCHASE)
        require(lines.isNotEmpty()) { "Pesanan memerlukan minimal satu bahan." }
        val orderId = kitchen.insertOrder(PurchaseOrderEntity(supplierId = supplierId, status = OrderStatus.OPEN, createdAtEpochMillis = clock()))
        for (line in lines) {
            require(line.quantity.isFinite() && line.quantity > 0.0) { "Jumlah pesanan harus lebih besar dari nol." }
            require(line.pricePerUnitRupiah >= 0) { "Harga tidak boleh negatif." }
            val item = ingredient(line.ingredientId)
            kitchen.insertOrderLine(
                PurchaseOrderLineEntity(orderId = orderId, ingredientId = item.id, quantity = line.quantity,
                    pricePerUnitRupiah = line.pricePerUnitRupiah,
                    baseUnitsPerPurchaseUnit = item.baseUnitsPerPurchaseUnit, receivedQuantity = 0.0)
            )
        }
        audit("Buat PO", "PO-$orderId (${lines.size} bahan)")
    }

    suspend fun cancelOrder(orderId: Long) = db.withTransaction {
        authorize(Permission.PURCHASE)
        val order = requireNotNull(kitchen.order(orderId)) { "Pesanan tidak ditemukan." }
        require(order.status == OrderStatus.OPEN) { "Hanya pesanan terbuka yang bisa dibatalkan." }
        kitchen.updateOrder(order.copy(status = OrderStatus.CANCELLED))
        audit("Batalkan PO", "PO-$orderId")
    }

    /** Receives goods: stock, invoice record, latest price and order status change together. */
    suspend fun receive(
        lineId: Long, quantity: Double, expiry: Long?,
        invoicePriceRupiah: Long? = null, invoiceNumber: String = "", locationId: Long = DEFAULT_LOCATION_ID
    ) = db.withTransaction {
        val receiver = authorize(Permission.OPERATE)
        require(Access.can(receiver.role, Permission.VIEW_FINANCE) || invoicePriceRupiah == null) {
            "Hanya Chef atau Admin yang boleh mengubah harga invoice."
        }
        val line = requireNotNull(kitchen.orderLine(lineId)) { "Baris pesanan tidak ditemukan." }
        val order = requireNotNull(kitchen.order(line.orderId)) { "Pesanan tidak ditemukan." }
        require(order.status == OrderStatus.OPEN) { "Pesanan sudah ditutup." }
        ReceivingRules.validate(line.quantity, line.receivedQuantity, quantity)
        val price = invoicePriceRupiah ?: line.pricePerUnitRupiah
        require(price >= 0) { "Harga invoice tidak boleh negatif." }
        val item = ingredient(line.ingredientId)
        addBatch(item, quantity * line.baseUnitsPerPurchaseUnit, price / line.baseUnitsPerPurchaseUnit,
            expiry, MovementType.RECEIPT, "PO-${order.id}", locationId)
        kitchen.insertReceipt(
            PurchaseReceiptEntity(orderLineId = line.id, quantity = quantity, orderedPriceRupiah = line.pricePerUnitRupiah,
                invoicePriceRupiah = price, invoiceNumber = invoiceNumber.trim(), atEpochMillis = clock(), actor = actor())
        )
        kitchen.updateOrderLine(line.copy(receivedQuantity = line.receivedQuantity + quantity))
        val latestPrice = Math.round(price / line.baseUnitsPerPurchaseUnit * item.baseUnitsPerPurchaseUnit)
        ingredients.update(item.copy(purchasePriceRupiah = latestPrice))
        if (kitchen.orderLines(order.id).all { ReceivingRules.isComplete(it.quantity, it.receivedQuantity) }) {
            kitchen.updateOrder(order.copy(status = OrderStatus.RECEIVED))
        }
        audit("Terima barang", "PO-${order.id}: ${item.name} ${Input.quantity(quantity)} ${item.purchaseUnit}")
    }

    // Production and waste --------------------------------------------------

    suspend fun produce(recipeId: Long, portions: Double) = db.withTransaction {
        authorize(Permission.OPERATE)
        val recipe = requireNotNull(kitchen.recipe(recipeId)) { "Resep tidak ditemukan." }
        val items = kitchen.recipeItems(recipeId)
        require(items.isNotEmpty()) { "Resep belum memiliki bahan." }
        var total = 0.0
        for (line in items) {
            val needed = RecipeCosting.required(line.quantityBaseUnits, line.yieldPercent, recipe.portions, portions)
            total += consume(ingredient(line.ingredientId), needed, MovementType.PRODUCTION, "Produksi ${recipe.name}", includeExpired = false).cost()
        }
        kitchen.insertProduction(
            ProductionEntity(recipeId = recipeId, recipeName = recipe.name, portions = portions,
                totalCost = total, atEpochMillis = clock(), actor = actor())
        )
        audit("Produksi", "${recipe.name}: ${Input.quantity(portions)} porsi")
    }

    /**
     * Waste recorded by someone who may approve takes effect immediately. Otherwise it waits
     * for approval and stock is not touched yet. Returns true when it was applied.
     */
    suspend fun recordWaste(ingredientId: Long, quantity: Double, reason: String): Boolean = db.withTransaction {
        val user = authorize(Permission.OPERATE)
        require(reason.isNotBlank()) { "Alasan waste wajib diisi." }
        require(quantity.isFinite() && quantity > 0.0) { "Jumlah harus lebih besar dari nol." }
        val item = ingredient(ingredientId)
        val approved = Access.can(user.role, Permission.APPROVE_WASTE)
        val cost = if (approved) {
            consume(item, quantity, MovementType.WASTE, reason.trim(), includeExpired = true).cost()
        } else {
            quantity * currentUnitCost(item)
        }
        kitchen.insertWaste(
            WasteEntity(ingredientId = item.id, ingredientName = item.name, quantity = quantity, unit = item.baseUnit,
                cost = cost, reason = reason.trim(), atEpochMillis = clock(), actor = user.name,
                status = if (approved) WasteStatus.APPROVED else WasteStatus.PENDING,
                decidedBy = if (approved) user.name else null,
                decidedAtEpochMillis = if (approved) clock() else null)
        )
        audit(if (approved) "Waste" else "Ajukan waste", "${item.name}: ${Input.quantity(quantity)} ${item.baseUnit} (${reason.trim()})")
        approved
    }

    suspend fun decideWaste(wasteId: Long, approve: Boolean) = db.withTransaction {
        val user = authorize(Permission.APPROVE_WASTE)
        val waste = requireNotNull(kitchen.wasteById(wasteId)) { "Data waste tidak ditemukan." }
        require(waste.status == WasteStatus.PENDING) { "Waste ini sudah diputuskan." }
        val cost = if (approve) {
            consume(ingredient(waste.ingredientId), waste.quantity, MovementType.WASTE, waste.reason, includeExpired = true).cost()
        } else {
            waste.cost
        }
        kitchen.updateWaste(waste.copy(cost = cost, status = if (approve) WasteStatus.APPROVED else WasteStatus.REJECTED,
            decidedBy = user.name, decidedAtEpochMillis = clock()))
        audit(if (approve) "Setujui waste" else "Tolak waste", "${waste.ingredientName}: ${Input.quantity(waste.quantity)} ${waste.unit}")
    }

    // Sales, shifts and training --------------------------------------------

    /** Records what was sold and what it should have cost. Stock moves through production, not here. */
    suspend fun recordSale(recipeId: Long, portions: Double, pricePerPortion: Long, epochDay: Long) = db.withTransaction {
        authorize(Permission.RECORD_SALES)
        require(portions.isFinite() && portions > 0.0) { "Porsi harus lebih besar dari nol." }
        require(pricePerPortion > 0) { "Harga jual harus lebih besar dari nol." }
        require(epochDay <= today()) { "Tanggal penjualan tidak boleh di masa depan." }
        val recipe = requireNotNull(kitchen.recipe(recipeId)) { "Resep tidak ditemukan." }
        val lines = kitchen.recipeItems(recipeId).map {
            val needed = RecipeCosting.required(it.quantityBaseUnits, it.yieldPercent, recipe.portions, portions)
            SaleLineEntity(saleId = 0, ingredientId = it.ingredientId, quantity = needed,
                cost = needed * currentUnitCost(ingredient(it.ingredientId)))
        }
        val saleId = kitchen.insertSale(
            SaleEntity(recipeId = recipeId, recipeName = recipe.name, portions = portions, pricePerPortionRupiah = pricePerPortion,
                theoreticalCost = lines.sumOf { it.cost }, epochDay = epochDay, actor = actor())
        )
        kitchen.insertSaleLines(lines.map { it.copy(saleId = saleId) })
        audit("Penjualan", "${recipe.name}: ${Input.quantity(portions)} porsi")
    }

    suspend fun deleteSale(sale: SaleEntity) = db.withTransaction {
        authorize(Permission.RECORD_SALES)
        kitchen.deleteSale(sale.id)
        audit("Hapus penjualan", "${sale.recipeName}: ${Input.quantity(sale.portions)} porsi, ${Input.date(sale.epochDay)}")
    }

    suspend fun addShift(person: String, station: String, epochDay: Long, hours: Double, hourlyRate: Long) = db.withTransaction {
        authorize(Permission.MANAGE_LABOUR)
        require(person.isNotBlank()) { "Nama wajib diisi." }
        require(hours > 0.0 && hours <= 24.0) { "Jam kerja harus di antara 0 dan 24." }
        require(hourlyRate >= 0) { "Upah tidak boleh negatif." }
        require(epochDay <= today()) { "Tanggal shift tidak boleh di masa depan." }
        kitchen.insertShift(ShiftEntity(personName = person.trim(), station = station.trim(), epochDay = epochDay,
            hours = hours, hourlyRateRupiah = hourlyRate))
        audit("Tambah shift", "${person.trim()} ${Input.date(epochDay)}")
    }

    suspend fun deleteShift(shift: ShiftEntity) = db.withTransaction {
        authorize(Permission.MANAGE_LABOUR)
        kitchen.deleteShift(shift.id)
        audit("Hapus shift", "${shift.personName} ${Input.date(shift.epochDay)}")
    }

    suspend fun addTraining(person: String, topic: String, epochDay: Long, notes: String) = db.withTransaction {
        authorize(Permission.MANAGE_MASTER)
        require(person.isNotBlank() && topic.isNotBlank()) { "Nama dan materi wajib diisi." }
        kitchen.insertTraining(TrainingEntity(personName = person.trim(), topic = topic.trim(), epochDay = epochDay,
            trainer = actor(), notes = notes.trim()))
        audit("Training", "${person.trim()}: ${topic.trim()}")
    }

    // Tasks and food safety -------------------------------------------------

    suspend fun addTask(title: String, station: String, assignee: String, due: Long?) = db.withTransaction {
        authorize(Permission.OPERATE)
        require(title.isNotBlank()) { "Judul tugas wajib diisi." }
        kitchen.insertTask(TaskEntity(title = title.trim(), station = station.trim(), assignee = assignee.trim(),
            dueEpochDay = due, completedAtEpochMillis = null, completedBy = null))
        audit("Tambah tugas", title.trim())
    }

    suspend fun setTaskDone(taskId: Long, done: Boolean) = db.withTransaction {
        authorize(Permission.OPERATE)
        val task = requireNotNull(kitchen.task(taskId)) { "Tugas tidak ditemukan." }
        kitchen.updateTask(task.copy(
            completedAtEpochMillis = if (done) clock() else null,
            completedBy = if (done) actor() else null
        ))
        audit(if (done) "Selesaikan tugas" else "Buka kembali tugas", task.title)
    }

    suspend fun recordSafety(station: String, check: String, value: Double, min: Double, max: Double, corrective: String) =
        db.withTransaction {
        authorize(Permission.OPERATE)
            require(station.isNotBlank() && check.isNotBlank()) { "Station dan jenis pemeriksaan wajib diisi." }
            val passed = FoodSafetyRules.evaluate(value, min, max, corrective)
            kitchen.insertSafetyLog(
                FoodSafetyLogEntity(station = station.trim(), checkName = check.trim(), value = value, minValue = min,
                    maxValue = max, passed = passed, correctiveAction = corrective.trim(), atEpochMillis = clock(), actor = actor())
            )
            audit("Food safety", "${station.trim()} ${check.trim()}: ${if (passed) "lolos" else "GAGAL"}")
        }
}
