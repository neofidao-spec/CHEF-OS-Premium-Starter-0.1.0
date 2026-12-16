package com.chefos.app.data

import androidx.room.withTransaction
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
    private val actorProvider: () -> String,
    private val clock: () -> Long = System::currentTimeMillis,
    private val zone: ZoneId = ZoneId.systemDefault()
) {
    val ingredients = db.ingredientDao()
    val kitchen = db.kitchenDao()

    fun today(): Long = Instant.ofEpochMilli(clock()).atZone(zone).toLocalDate().toEpochDay()

    private fun actor(): String = actorProvider().trim().also {
        require(it.isNotEmpty()) { "Isi nama petugas di halaman Overview terlebih dahulu." }
    }

    private suspend fun audit(action: String, detail: String) =
        kitchen.insertAudit(AuditEventEntity(atEpochMillis = clock(), actor = actor(), action = action, detail = detail))

    private suspend fun ingredient(id: Long): IngredientEntity =
        requireNotNull(ingredients.byId(id)) { "Bahan tidak ditemukan." }

    // Ingredients -----------------------------------------------------------

    suspend fun saveIngredient(id: Long, draft: IngredientDraft) = db.withTransaction {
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
        val item = ingredient(id)
        require(ingredients.usageCount(id) == 0) { "${item.name} masih dipakai resep, stok, atau pesanan." }
        ingredients.deleteById(id)
        audit("Hapus bahan", item.name)
    }

    // Recipes ---------------------------------------------------------------

    suspend fun saveRecipe(id: Long, name: String, portions: Double, sellingPrice: Long, lines: List<RecipeLineDraft>) =
        db.withTransaction {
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
        val recipe = requireNotNull(kitchen.recipe(id)) { "Resep tidak ditemukan." }
        kitchen.deleteRecipe(id)
        audit("Hapus resep", recipe.name)
    }

    // Stock -----------------------------------------------------------------

    private suspend fun addBatch(
        item: IngredientEntity, quantity: Double, unitCost: Double, expiry: Long?,
        type: MovementType, reference: String
    ) {
        val now = clock()
        val batchId = kitchen.insertBatch(
            StockBatchEntity(ingredientId = item.id, quantityRemaining = quantity, unitCost = unitCost,
                receivedAtEpochMillis = now, expiryEpochDay = expiry, reference = reference)
        )
        kitchen.insertMovement(
            StockMovementEntity(ingredientId = item.id, batchId = batchId, type = type.name, quantity = quantity,
                unit = item.baseUnit, unitCost = unitCost, atEpochMillis = now, reference = reference, actor = actor())
        )
    }

    /** Draws stock FEFO/FIFO and returns the total cost of what was taken. */
    private suspend fun consume(
        item: IngredientEntity, quantity: Double, type: MovementType, reference: String, includeExpired: Boolean
    ): Double {
        val batches = kitchen.batches(item.id).map {
            BatchStock(it.id, it.quantityRemaining, it.unitCost, it.receivedAtEpochMillis, it.expiryEpochDay)
        }
        val takes = try {
            StockAllocator.allocate(batches, quantity, today(), includeExpired)
        } catch (e: IllegalArgumentException) {
            throw IllegalArgumentException("${item.name}: ${e.message}")
        }
        for (take in takes) {
            kitchen.reduceBatch(take.batchId, take.quantity)
            kitchen.insertMovement(
                StockMovementEntity(ingredientId = item.id, batchId = take.batchId, type = type.name, quantity = -take.quantity,
                    unit = item.baseUnit, unitCost = take.unitCost, atEpochMillis = clock(), reference = reference, actor = actor())
            )
        }
        return takes.sumOf { it.quantity * it.unitCost }
    }

    private fun currentUnitCost(item: IngredientEntity): Double =
        IngredientValidator.costPerBaseUnit(item.purchasePriceRupiah, item.baseUnitsPerPurchaseUnit)

    suspend fun addOpeningStock(ingredientId: Long, quantity: Double, expiry: Long?) = db.withTransaction {
        require(quantity.isFinite() && quantity > 0.0) { "Jumlah harus lebih besar dari nol." }
        val item = ingredient(ingredientId)
        addBatch(item, quantity, currentUnitCost(item), expiry, MovementType.OPENING, "Stok awal")
        audit("Stok awal", "${item.name}: ${Input.quantity(quantity)} ${item.baseUnit}")
    }

    /** Sets on-hand stock to the counted value by recording an adjustment. */
    suspend fun stockCount(ingredientId: Long, counted: Double) = db.withTransaction {
        require(counted.isFinite() && counted >= 0.0) { "Hasil hitung tidak boleh negatif." }
        val item = ingredient(ingredientId)
        val onHand = kitchen.batches(ingredientId).sumOf { it.quantityRemaining }
        val difference = counted - onHand
        when {
            difference > StockAllocator.EPSILON ->
                addBatch(item, difference, currentUnitCost(item), null, MovementType.ADJUSTMENT, "Stock opname")
            difference < -StockAllocator.EPSILON ->
                consume(item, -difference, MovementType.ADJUSTMENT, "Stock opname", includeExpired = true)
        }
        audit("Stock opname", "${item.name}: ${Input.quantity(onHand)} → ${Input.quantity(counted)} ${item.baseUnit}")
    }

    // Purchasing ------------------------------------------------------------

    suspend fun addSupplier(name: String, phone: String) = db.withTransaction {
        require(name.isNotBlank()) { "Nama supplier wajib diisi." }
        kitchen.insertSupplier(SupplierEntity(name = name.trim(), phone = phone.trim()))
        audit("Tambah supplier", name.trim())
    }

    suspend fun createOrder(supplierId: Long, lines: List<OrderLineDraft>) = db.withTransaction {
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
        val order = requireNotNull(kitchen.order(orderId)) { "Pesanan tidak ditemukan." }
        require(order.status == OrderStatus.OPEN) { "Hanya pesanan terbuka yang bisa dibatalkan." }
        kitchen.updateOrder(order.copy(status = OrderStatus.CANCELLED))
        audit("Batalkan PO", "PO-$orderId")
    }

    /** Receives goods: stock, movement, latest price and order status change together. */
    suspend fun receive(lineId: Long, quantity: Double, expiry: Long?) = db.withTransaction {
        val line = requireNotNull(kitchen.orderLine(lineId)) { "Baris pesanan tidak ditemukan." }
        val order = requireNotNull(kitchen.order(line.orderId)) { "Pesanan tidak ditemukan." }
        require(order.status == OrderStatus.OPEN) { "Pesanan sudah ditutup." }
        ReceivingRules.validate(line.quantity, line.receivedQuantity, quantity)
        val item = ingredient(line.ingredientId)
        addBatch(item, quantity * line.baseUnitsPerPurchaseUnit,
            line.pricePerUnitRupiah / line.baseUnitsPerPurchaseUnit, expiry, MovementType.RECEIPT, "PO-${order.id}")
        kitchen.updateOrderLine(line.copy(receivedQuantity = line.receivedQuantity + quantity))
        val latestPrice = Math.round(line.pricePerUnitRupiah / line.baseUnitsPerPurchaseUnit * item.baseUnitsPerPurchaseUnit)
        ingredients.update(item.copy(purchasePriceRupiah = latestPrice))
        if (kitchen.orderLines(order.id).all { ReceivingRules.isComplete(it.quantity, it.receivedQuantity) }) {
            kitchen.updateOrder(order.copy(status = OrderStatus.RECEIVED))
        }
        audit("Terima barang", "PO-${order.id}: ${item.name} ${Input.quantity(quantity)} ${item.purchaseUnit}")
    }

    // Production and waste --------------------------------------------------

    suspend fun produce(recipeId: Long, portions: Double) = db.withTransaction {
        val recipe = requireNotNull(kitchen.recipe(recipeId)) { "Resep tidak ditemukan." }
        val items = kitchen.recipeItems(recipeId)
        require(items.isNotEmpty()) { "Resep belum memiliki bahan." }
        var total = 0.0
        for (line in items) {
            val needed = RecipeCosting.required(line.quantityBaseUnits, line.yieldPercent, recipe.portions, portions)
            total += consume(ingredient(line.ingredientId), needed, MovementType.PRODUCTION, "Produksi ${recipe.name}", includeExpired = false)
        }
        kitchen.insertProduction(
            ProductionEntity(recipeId = recipeId, recipeName = recipe.name, portions = portions,
                totalCost = total, atEpochMillis = clock(), actor = actor())
        )
        audit("Produksi", "${recipe.name}: ${Input.quantity(portions)} porsi")
    }

    suspend fun recordWaste(ingredientId: Long, quantity: Double, reason: String) = db.withTransaction {
        require(reason.isNotBlank()) { "Alasan waste wajib diisi." }
        val item = ingredient(ingredientId)
        val cost = consume(item, quantity, MovementType.WASTE, reason.trim(), includeExpired = true)
        kitchen.insertWaste(
            WasteEntity(ingredientId = item.id, ingredientName = item.name, quantity = quantity, unit = item.baseUnit,
                cost = cost, reason = reason.trim(), atEpochMillis = clock(), actor = actor())
        )
        audit("Waste", "${item.name}: ${Input.quantity(quantity)} ${item.baseUnit} (${reason.trim()})")
    }

    // Tasks and food safety -------------------------------------------------

    suspend fun addTask(title: String, station: String, assignee: String, due: Long?) = db.withTransaction {
        require(title.isNotBlank()) { "Judul tugas wajib diisi." }
        kitchen.insertTask(TaskEntity(title = title.trim(), station = station.trim(), assignee = assignee.trim(),
            dueEpochDay = due, completedAtEpochMillis = null, completedBy = null))
        audit("Tambah tugas", title.trim())
    }

    suspend fun setTaskDone(taskId: Long, done: Boolean) = db.withTransaction {
        val task = requireNotNull(kitchen.task(taskId)) { "Tugas tidak ditemukan." }
        kitchen.updateTask(task.copy(
            completedAtEpochMillis = if (done) clock() else null,
            completedBy = if (done) actor() else null
        ))
        audit(if (done) "Selesaikan tugas" else "Buka kembali tugas", task.title)
    }

    suspend fun recordSafety(station: String, check: String, value: Double, min: Double, max: Double, corrective: String) =
        db.withTransaction {
            require(station.isNotBlank() && check.isNotBlank()) { "Station dan jenis pemeriksaan wajib diisi." }
            val passed = FoodSafetyRules.evaluate(value, min, max, corrective)
            kitchen.insertSafetyLog(
                FoodSafetyLogEntity(station = station.trim(), checkName = check.trim(), value = value, minValue = min,
                    maxValue = max, passed = passed, correctiveAction = corrective.trim(), atEpochMillis = clock(), actor = actor())
            )
            audit("Food safety", "${station.trim()} ${check.trim()}: ${if (passed) "lolos" else "GAGAL"}")
        }
}
