package com.chefos.app.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "suppliers", indices = [Index(value = ["name"], unique = true)])
data class SupplierEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String
)

@Entity(tableName = "recipes", indices = [Index(value = ["name"], unique = true)])
data class RecipeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val portions: Double,
    /** Zero means no selling price has been set. */
    val sellingPriceRupiah: Long,
    val createdAtEpochMillis: Long
)

@Entity(
    tableName = "recipe_items",
    foreignKeys = [
        ForeignKey(entity = RecipeEntity::class, parentColumns = ["id"], childColumns = ["recipeId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = IngredientEntity::class, parentColumns = ["id"], childColumns = ["ingredientId"], onDelete = ForeignKey.RESTRICT)
    ],
    indices = [Index("recipeId"), Index("ingredientId")]
)
data class RecipeItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val recipeId: Long,
    val ingredientId: Long,
    val quantityBaseUnits: Double,
    val yieldPercent: Double
)

@Entity(
    tableName = "stock_batches",
    foreignKeys = [ForeignKey(entity = IngredientEntity::class, parentColumns = ["id"], childColumns = ["ingredientId"], onDelete = ForeignKey.RESTRICT)],
    indices = [Index("ingredientId")]
)
data class StockBatchEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ingredientId: Long,
    val quantityRemaining: Double,
    /** Rupiah per base unit at the time the batch entered stock. */
    val unitCost: Double,
    val receivedAtEpochMillis: Long,
    val expiryEpochDay: Long?,
    val reference: String
)

enum class MovementType { OPENING, RECEIPT, PRODUCTION, WASTE, ADJUSTMENT }

@Entity(
    tableName = "stock_movements",
    foreignKeys = [ForeignKey(entity = IngredientEntity::class, parentColumns = ["id"], childColumns = ["ingredientId"], onDelete = ForeignKey.RESTRICT)],
    indices = [Index("ingredientId")]
)
data class StockMovementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ingredientId: Long,
    val batchId: Long,
    val type: String,
    /** Signed: positive enters stock, negative leaves it. */
    val quantity: Double,
    val unit: String,
    val unitCost: Double,
    val atEpochMillis: Long,
    val reference: String,
    val actor: String
)

object OrderStatus {
    const val OPEN = "OPEN"
    const val RECEIVED = "RECEIVED"
    const val CANCELLED = "CANCELLED"
}

@Entity(
    tableName = "purchase_orders",
    foreignKeys = [ForeignKey(entity = SupplierEntity::class, parentColumns = ["id"], childColumns = ["supplierId"], onDelete = ForeignKey.RESTRICT)],
    indices = [Index("supplierId")]
)
data class PurchaseOrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val supplierId: Long,
    val status: String,
    val createdAtEpochMillis: Long
)

@Entity(
    tableName = "purchase_order_lines",
    foreignKeys = [
        ForeignKey(entity = PurchaseOrderEntity::class, parentColumns = ["id"], childColumns = ["orderId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = IngredientEntity::class, parentColumns = ["id"], childColumns = ["ingredientId"], onDelete = ForeignKey.RESTRICT)
    ],
    indices = [Index("orderId"), Index("ingredientId")]
)
data class PurchaseOrderLineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val orderId: Long,
    val ingredientId: Long,
    /** In purchase units. */
    val quantity: Double,
    val pricePerUnitRupiah: Long,
    val baseUnitsPerPurchaseUnit: Double,
    val receivedQuantity: Double
)

/** Cost snapshot: later price changes never rewrite these rows. */
@Entity(tableName = "productions")
data class ProductionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val recipeId: Long,
    val recipeName: String,
    val portions: Double,
    val totalCost: Double,
    val atEpochMillis: Long,
    val actor: String
)

@Entity(tableName = "waste_logs")
data class WasteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ingredientId: Long,
    val ingredientName: String,
    val quantity: Double,
    val unit: String,
    val cost: Double,
    val reason: String,
    val atEpochMillis: Long,
    val actor: String
)

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val station: String,
    val assignee: String,
    val dueEpochDay: Long?,
    val completedAtEpochMillis: Long?,
    val completedBy: String?
)

@Entity(tableName = "food_safety_logs")
data class FoodSafetyLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val station: String,
    val checkName: String,
    val value: Double,
    val minValue: Double,
    val maxValue: Double,
    val passed: Boolean,
    val correctiveAction: String,
    val atEpochMillis: Long,
    val actor: String
)

@Entity(tableName = "audit_events")
data class AuditEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val atEpochMillis: Long,
    val actor: String,
    val action: String,
    val detail: String
)
