package com.chefos.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

@Database(
    entities = [
        IngredientEntity::class, SupplierEntity::class, RecipeEntity::class, RecipeItemEntity::class,
        StockBatchEntity::class, StockMovementEntity::class, PurchaseOrderEntity::class,
        PurchaseOrderLineEntity::class, ProductionEntity::class, WasteEntity::class, TaskEntity::class,
        FoodSafetyLogEntity::class, AuditEventEntity::class, LocationEntity::class, UserEntity::class,
        PurchaseReceiptEntity::class, SaleEntity::class, SaleLineEntity::class, ShiftEntity::class,
        TrainingEntity::class
    ],
    version = 3,
    exportSchema = true
)
abstract class ChefDatabase : RoomDatabase() {
    abstract fun ingredientDao(): IngredientDao
    abstract fun kitchenDao(): KitchenDao

    companion object {
        const val NAME = "chef-os.db"

        @Volatile private var INSTANCE: ChefDatabase? = null

        /** Test-only injection point; production always uses the encrypted open path. */
        @Volatile internal var testDatabaseFactory: ((Context) -> ChefDatabase)? = null

        fun getInstance(context: Context): ChefDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: (testDatabaseFactory?.invoke(context.applicationContext)
                    ?: openEncryptedDatabase(context.applicationContext)).also { INSTANCE = it }
            }

        private fun openEncryptedDatabase(context: Context): ChefDatabase {
            val encryption = DatabaseEncryption()
            val passphrase = encryption.prepare(context)
            var database: ChefDatabase? = null
            try {
                database = configure(
                    Room.databaseBuilder(context, ChefDatabase::class.java, NAME)
                        .openHelperFactory(SupportOpenHelperFactory(passphrase))
                ).build()

                // Force SQLCipher open and Room schema migrations before discarding recovery data.
                database.openHelper.writableDatabase
                encryption.complete(context)
                return database
            } catch (error: Exception) {
                database?.close()
                throw error
            } finally {
                passphrase.fill(0)
            }
        }

        /** Migrations plus the data every new database needs. */
        fun configure(builder: Builder<ChefDatabase>): Builder<ChefDatabase> =
            builder.addMigrations(MIGRATION_1_2, MIGRATION_2_3).addCallback(object : Callback() {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(INSERT_DEFAULT_LOCATION)
                }
            })
    }
}
