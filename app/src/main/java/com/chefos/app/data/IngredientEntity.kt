package com.chefos.app.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "ingredients",
    indices = [Index(value = ["name"], unique = true)]
)
data class IngredientEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String,
    val purchaseUnit: String,
    val baseUnit: String,
    val purchasePriceRupiah: Long,
    /** Number of base units in one purchase unit. Example: 1 kg = 1000 g. */
    val baseUnitsPerPurchaseUnit: Double,
    val parLevelBaseUnits: Double = 0.0,
    val createdAtEpochMillis: Long = System.currentTimeMillis()
)
