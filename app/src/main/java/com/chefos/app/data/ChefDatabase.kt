package com.chefos.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        IngredientEntity::class, SupplierEntity::class, RecipeEntity::class, RecipeItemEntity::class,
        StockBatchEntity::class, StockMovementEntity::class, PurchaseOrderEntity::class,
        PurchaseOrderLineEntity::class, ProductionEntity::class, WasteEntity::class, TaskEntity::class,
        FoodSafetyLogEntity::class, AuditEventEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class ChefDatabase : RoomDatabase() {
    abstract fun ingredientDao(): IngredientDao
    abstract fun kitchenDao(): KitchenDao

    companion object {
        const val NAME = "chef-os.db"

        @Volatile private var INSTANCE: ChefDatabase? = null

        fun getInstance(context: Context): ChefDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(context.applicationContext, ChefDatabase::class.java, NAME)
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
