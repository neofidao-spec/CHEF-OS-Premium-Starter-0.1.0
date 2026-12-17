package com.chefos.app.data

import androidx.room.ColumnInfo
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
    val reference: String,
    @ColumnInfo(defaultValue = "1") val locationId: Long = DEFAULT_LOCATION_ID
)

enum class MovementType { OPENING, RECEIPT, PRODUCTION, WASTE, ADJUSTMENT, TRANSFER }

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
    val actor: String,
    @ColumnInfo(defaultValue = "1") val locationId: Long = DEFAULT_LOCATION_ID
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
    val actor: String,
    @ColumnInfo(defaultValue = "'APPROVED'") val status: String = WasteStatus.APPROVED,
    val decidedBy: String? = null,
    val decidedAtEpochMillis: Long? = null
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

const val DEFAULT_LOCATION_ID = 1L
const val DEFAULT_LOCATION_NAME = "Gudang Utama"

object WasteStatus {
    const val PENDING = "PENDING"
    const val APPROVED = "APPROVED"
    const val REJECTED = "REJECTED"
}

@Entity(tableName = "locations", indices = [Index(value = ["name"], unique = true)])
data class LocationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String
)

@Entity(tableName = "users", indices = [Index(value = ["name"], unique = true)])
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val role: String,
    val pinSalt: String,
    val pinHash: String,
    val active: Boolean,
    val failedAttempts: Int,
    val lockedUntilEpochMillis: Long
)

/** Ordered versus invoiced price for every delivery. */
@Entity(tableName = "purchase_receipts", indices = [Index("orderLineId")])
data class PurchaseReceiptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val orderLineId: Long,
    val quantity: Double,
    val orderedPriceRupiah: Long,
    val invoicePriceRupiah: Long,
    val invoiceNumber: String,
    val atEpochMillis: Long,
    val actor: String
)

@Entity(tableName = "sales", indices = [Index("epochDay")])
data class SaleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val recipeId: Long,
    val recipeName: String,
    val portions: Double,
    val pricePerPortionRupiah: Long,
    val theoreticalCost: Double,
    val epochDay: Long,
    val actor: String
)

@Entity(
    tableName = "sale_lines",
    foreignKeys = [ForeignKey(entity = SaleEntity::class, parentColumns = ["id"], childColumns = ["saleId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("saleId")]
)
data class SaleLineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val saleId: Long,
    val ingredientId: Long,
    val quantity: Double,
    val cost: Double
)

@Entity(tableName = "shifts", indices = [Index("epochDay")])
data class ShiftEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val personName: String,
    val station: String,
    val epochDay: Long,
    val hours: Double,
    val hourlyRateRupiah: Long
)

@Entity(tableName = "training_records")
data class TrainingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val personName: String,
    val topic: String,
    val epochDay: Long,
    val trainer: String,
    val notes: String
)
