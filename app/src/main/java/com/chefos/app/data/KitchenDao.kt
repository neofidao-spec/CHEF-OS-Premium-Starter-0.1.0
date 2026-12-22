package com.chefos.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface KitchenDao {
    // Recipes
    @Query("SELECT * FROM recipes ORDER BY name COLLATE NOCASE")
    fun observeRecipes(): Flow<List<RecipeEntity>>

    @Query("SELECT * FROM recipe_items ORDER BY id")
    fun observeRecipeItems(): Flow<List<RecipeItemEntity>>

    @Query("SELECT * FROM recipes WHERE id = :id")
    suspend fun recipe(id: Long): RecipeEntity?

    @Query("SELECT * FROM recipe_items WHERE recipeId = :recipeId ORDER BY id")
    suspend fun recipeItems(recipeId: Long): List<RecipeItemEntity>

    @Insert suspend fun insertRecipe(recipe: RecipeEntity): Long
    @Update suspend fun updateRecipe(recipe: RecipeEntity)
    @Insert suspend fun insertRecipeItems(items: List<RecipeItemEntity>)

    @Query("DELETE FROM recipe_items WHERE recipeId = :recipeId")
    suspend fun deleteRecipeItems(recipeId: Long)

    @Query("DELETE FROM recipes WHERE id = :id")
    suspend fun deleteRecipe(id: Long)

    // Stock
    @Query("SELECT * FROM stock_batches WHERE quantityRemaining > 0.000001 ORDER BY ingredientId, expiryEpochDay")
    fun observeBatches(): Flow<List<StockBatchEntity>>

    @Query("SELECT * FROM stock_batches WHERE ingredientId = :ingredientId AND quantityRemaining > 0.000001")
    suspend fun batches(ingredientId: Long): List<StockBatchEntity>

    @Query("SELECT * FROM stock_movements ORDER BY atEpochMillis DESC, id DESC LIMIT :limit")
    fun observeMovements(limit: Int): Flow<List<StockMovementEntity>>

    @Query("SELECT * FROM stock_movements ORDER BY atEpochMillis, id")
    suspend fun allMovements(): List<StockMovementEntity>

    @Insert suspend fun insertBatch(batch: StockBatchEntity): Long

    @Query("UPDATE stock_batches SET quantityRemaining = quantityRemaining - :used WHERE id = :batchId")
    suspend fun reduceBatch(batchId: Long, used: Double)

    @Insert suspend fun insertMovement(movement: StockMovementEntity)

    // Purchasing
    @Query("SELECT * FROM suppliers ORDER BY name COLLATE NOCASE")
    fun observeSuppliers(): Flow<List<SupplierEntity>>

    @Insert suspend fun insertSupplier(supplier: SupplierEntity): Long

    @Update suspend fun updateSupplier(supplier: SupplierEntity)

    @Query("DELETE FROM suppliers WHERE id = :id")
    suspend fun deleteSupplier(id: Long)

    @Query("SELECT * FROM purchase_orders ORDER BY createdAtEpochMillis DESC, id DESC")
    fun observeOrders(): Flow<List<PurchaseOrderEntity>>

    @Query("SELECT * FROM purchase_order_lines ORDER BY id")
    fun observeOrderLines(): Flow<List<PurchaseOrderLineEntity>>

    @Query("SELECT * FROM purchase_orders WHERE id = :id")
    suspend fun order(id: Long): PurchaseOrderEntity?

    @Query("SELECT * FROM purchase_order_lines WHERE id = :id")
    suspend fun orderLine(id: Long): PurchaseOrderLineEntity?

    @Query("SELECT * FROM purchase_order_lines WHERE orderId = :orderId")
    suspend fun orderLines(orderId: Long): List<PurchaseOrderLineEntity>

    @Query("SELECT * FROM purchase_order_lines WHERE orderId IN (SELECT id FROM purchase_orders WHERE supplierId = :supplierId)")
    suspend fun orderLinesForSupplier(supplierId: Long): List<PurchaseOrderLineEntity>

    @Insert suspend fun insertOrder(order: PurchaseOrderEntity): Long
    @Update suspend fun updateOrder(order: PurchaseOrderEntity)
    @Insert suspend fun insertOrderLine(line: PurchaseOrderLineEntity): Long
    @Update suspend fun updateOrderLine(line: PurchaseOrderLineEntity)

    // Production and waste
    @Query("SELECT * FROM productions ORDER BY atEpochMillis DESC, id DESC")
    fun observeProductions(): Flow<List<ProductionEntity>>

    @Insert suspend fun insertProduction(production: ProductionEntity): Long

    @Query("SELECT * FROM waste_logs ORDER BY atEpochMillis DESC, id DESC")
    fun observeWaste(): Flow<List<WasteEntity>>

    @Insert suspend fun insertWaste(waste: WasteEntity): Long

    // Tasks and food safety
    @Query("SELECT * FROM tasks ORDER BY completedAtEpochMillis IS NOT NULL, dueEpochDay IS NULL, dueEpochDay, id")
    fun observeTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun task(id: Long): TaskEntity?

    @Insert suspend fun insertTask(task: TaskEntity): Long
    @Update suspend fun updateTask(task: TaskEntity)

    @Query("SELECT * FROM food_safety_logs ORDER BY atEpochMillis DESC, id DESC")
    fun observeSafetyLogs(): Flow<List<FoodSafetyLogEntity>>

    @Insert suspend fun insertSafetyLog(log: FoodSafetyLogEntity): Long

    // Locations and users
    @Query("SELECT * FROM locations ORDER BY id")
    fun observeLocations(): Flow<List<LocationEntity>>

    @Query("SELECT * FROM locations WHERE id = :id")
    suspend fun location(id: Long): LocationEntity?

    @Insert suspend fun insertLocation(location: LocationEntity): Long

    @Query("SELECT * FROM users ORDER BY name COLLATE NOCASE")
    fun observeUsers(): Flow<List<UserEntity>>

    @Query("SELECT COUNT(*) FROM users")
    suspend fun userCount(): Int

    @Query("SELECT COUNT(*) FROM users WHERE role = 'ADMIN' AND active = 1")
    suspend fun activeAdminCount(): Int

    @Query("SELECT * FROM users WHERE id = :id")
    suspend fun user(id: Long): UserEntity?

    @Query("SELECT * FROM users WHERE id = :id")
    fun observeUser(id: Long): Flow<UserEntity?>

    @Insert suspend fun insertUser(user: UserEntity): Long
    @Update suspend fun updateUser(user: UserEntity)

    // Receipts, waste approval, sales, shifts, training
    @Query("SELECT * FROM purchase_receipts ORDER BY atEpochMillis DESC, id DESC")
    fun observeReceipts(): Flow<List<PurchaseReceiptEntity>>

    @Insert suspend fun insertReceipt(receipt: PurchaseReceiptEntity)

    @Query("SELECT * FROM waste_logs WHERE id = :id")
    suspend fun wasteById(id: Long): WasteEntity?

    @Update suspend fun updateWaste(waste: WasteEntity)

    @Query("SELECT * FROM sales ORDER BY epochDay DESC, id DESC")
    fun observeSales(): Flow<List<SaleEntity>>

    @Query("SELECT * FROM sale_lines")
    fun observeSaleLines(): Flow<List<SaleLineEntity>>

    @Insert suspend fun insertSale(sale: SaleEntity): Long
    @Insert suspend fun insertSaleLines(lines: List<SaleLineEntity>)

    @Query("DELETE FROM sales WHERE id = :id")
    suspend fun deleteSale(id: Long)

    @Query("SELECT * FROM stock_movements WHERE atEpochMillis >= :since")
    fun observeMovementsSince(since: Long): Flow<List<StockMovementEntity>>

    @Query("SELECT * FROM shifts ORDER BY epochDay DESC, id DESC")
    fun observeShifts(): Flow<List<ShiftEntity>>

    @Insert suspend fun insertShift(shift: ShiftEntity)

    @Query("DELETE FROM shifts WHERE id = :id")
    suspend fun deleteShift(id: Long)

    @Query("SELECT * FROM training_records ORDER BY epochDay DESC, id DESC")
    fun observeTraining(): Flow<List<TrainingEntity>>

    @Insert suspend fun insertTraining(record: TrainingEntity)

    // Audit: insert and read only
    @Insert suspend fun insertAudit(event: AuditEventEntity)

    @Query("SELECT * FROM audit_events ORDER BY atEpochMillis DESC, id DESC LIMIT :limit")
    fun observeAudit(limit: Int): Flow<List<AuditEventEntity>>
}
