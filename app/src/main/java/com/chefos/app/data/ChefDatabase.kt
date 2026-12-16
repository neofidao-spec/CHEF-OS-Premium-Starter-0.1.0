package com.chefos.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [IngredientEntity::class],
    version = 1,
    exportSchema = true
)
abstract class ChefDatabase : RoomDatabase() {
    abstract fun ingredientDao(): IngredientDao

    companion object {
        @Volatile private var INSTANCE: ChefDatabase? = null

        fun getInstance(context: Context): ChefDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ChefDatabase::class.java,
                    "chef-os.db"
                ).build().also { INSTANCE = it }
            }
    }
}
