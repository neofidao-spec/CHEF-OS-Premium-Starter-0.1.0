package com.chefos.app.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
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
}
