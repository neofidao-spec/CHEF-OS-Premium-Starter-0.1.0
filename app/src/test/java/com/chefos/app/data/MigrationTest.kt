package com.chefos.app.data

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MigrationTest {
    /** Room validates the migrated schema against the entities when it opens the file. */
    @Test fun version1DataSurvivesUpgrade() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = context.getDatabasePath("migration.db").apply { parentFile?.mkdirs() }
        android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(file, null).use { old ->
            old.execSQL(
                "CREATE TABLE IF NOT EXISTS `ingredients` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`name` TEXT NOT NULL, `category` TEXT NOT NULL, `purchaseUnit` TEXT NOT NULL, `baseUnit` TEXT NOT NULL, " +
                    "`purchasePriceRupiah` INTEGER NOT NULL, `baseUnitsPerPurchaseUnit` REAL NOT NULL, " +
                    "`parLevelBaseUnits` REAL NOT NULL, `createdAtEpochMillis` INTEGER NOT NULL)"
            )
            old.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_ingredients_name` ON `ingredients` (`name`)")
            old.execSQL("INSERT INTO ingredients VALUES (1,'Ayam','Meat & Poultry','kg','g',60000,1000.0,0.0,1)")
            old.version = 1
        }
        val db = ChefDatabase.configure(Room.databaseBuilder(context, ChefDatabase::class.java, "migration.db"))
            .allowMainThreadQueries().build()
        try {
            assertEquals("Ayam", db.ingredientDao().byId(1)?.name)
            assertEquals(DEFAULT_LOCATION_NAME, db.kitchenDao().location(DEFAULT_LOCATION_ID)?.name)
        } finally {
            db.close()
        }
    }
    /** A real v2 database must retain stock and waste while v3 adds location and approval fields. */
    @Test fun version2DataSurvivesUpgradeToVersion3() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "migration-v2.db"
        context.deleteDatabase(name)
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(name)
                .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            "CREATE TABLE IF NOT EXISTS `ingredients` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                                "`name` TEXT NOT NULL, `category` TEXT NOT NULL, `purchaseUnit` TEXT NOT NULL, `baseUnit` TEXT NOT NULL, " +
                                "`purchasePriceRupiah` INTEGER NOT NULL, `baseUnitsPerPurchaseUnit` REAL NOT NULL, " +
                                "`parLevelBaseUnits` REAL NOT NULL, `createdAtEpochMillis` INTEGER NOT NULL)"
                        )
                        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_ingredients_name` ON `ingredients` (`name`)")
                        db.execSQL("INSERT INTO ingredients VALUES (1,'Ayam','Meat & Poultry','kg','g',60000,1000.0,0.0,1)")
                    }
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
                        error("Unexpected helper upgrade")
                    }
                }).build()
        )
        val v2 = helper.writableDatabase
        try {
            MIGRATION_1_2.migrate(v2)
            v2.execSQL("INSERT INTO stock_batches (id,ingredientId,quantityRemaining,unitCost,receivedAtEpochMillis,expiryEpochDay,reference) VALUES (7,1,850.0,60.0,1000,30000,'opening')")
            v2.execSQL("INSERT INTO waste_logs (id,ingredientId,ingredientName,quantity,unit,cost,reason,atEpochMillis,actor) VALUES (9,1,'Ayam',150.0,'g',9000.0,'Rusak',2000,'Chef')")
            v2.version = 2
        } finally {
            helper.close()
        }

        val db = ChefDatabase.configure(Room.databaseBuilder(context, ChefDatabase::class.java, name))
            .allowMainThreadQueries().build()
        try {
            assertEquals("Ayam", db.ingredientDao().byId(1)?.name)
            assertEquals(DEFAULT_LOCATION_NAME, db.kitchenDao().location(DEFAULT_LOCATION_ID)?.name)
            db.openHelper.readableDatabase.query(
                "SELECT quantityRemaining, locationId FROM stock_batches WHERE id = 7"
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(850.0, cursor.getDouble(0), 0.001)
                assertEquals(DEFAULT_LOCATION_ID, cursor.getLong(1))
            }
            db.openHelper.readableDatabase.query(
                "SELECT status, decidedBy, decidedAtEpochMillis FROM waste_logs WHERE id = 9"
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("APPROVED", cursor.getString(0))
                assertTrue(cursor.isNull(1))
                assertTrue(cursor.isNull(2))
            }
        } finally {
            db.close()
            context.deleteDatabase(name)
        }
    }

}
