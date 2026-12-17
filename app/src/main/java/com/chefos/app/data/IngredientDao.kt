package com.chefos.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface IngredientDao {
    @Query("SELECT * FROM ingredients ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<IngredientEntity>>

    @Query("SELECT * FROM ingredients WHERE id = :id")
    suspend fun byId(id: Long): IngredientEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(ingredient: IngredientEntity): Long

    @Update(onConflict = OnConflictStrategy.ABORT)
    suspend fun update(ingredient: IngredientEntity)

    @Query(
        "SELECT (SELECT COUNT(*) FROM recipe_items WHERE ingredientId = :id)" +
            " + (SELECT COUNT(*) FROM stock_movements WHERE ingredientId = :id)" +
            " + (SELECT COUNT(*) FROM purchase_order_lines WHERE ingredientId = :id)" +
            " + (SELECT COUNT(*) FROM stock_batches WHERE ingredientId = :id)" +
            " + (SELECT COUNT(*) FROM waste_logs WHERE ingredientId = :id)" +
            " + (SELECT COUNT(*) FROM sale_lines WHERE ingredientId = :id)"
    )
    suspend fun usageCount(id: Long): Int

    @Query(
        "SELECT COUNT(*) FROM purchase_order_lines l JOIN purchase_orders o ON o.id = l.orderId" +
            " WHERE l.ingredientId = :id AND o.status = 'OPEN'"
    )
    suspend fun openOrderCount(id: Long): Int

    @Query("DELETE FROM ingredients WHERE id = :id")
    suspend fun deleteById(id: Long)
}
