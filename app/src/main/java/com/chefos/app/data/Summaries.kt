package com.chefos.app.data

import com.chefos.app.domain.costing.RecipeCost
import com.chefos.app.domain.costing.RecipeCosting
import com.chefos.app.domain.costing.RecipeLineInput

/** Read-only calculations shared by the dashboard, recipe and report screens. */
object Summaries {
    fun recipeCost(recipe: RecipeEntity, items: List<RecipeItemEntity>, ingredients: Map<Long, IngredientEntity>): RecipeCost? {
        val lines = items.filter { it.recipeId == recipe.id }.map { item ->
            val ingredient = ingredients[item.ingredientId] ?: return null
            RecipeLineInput(ingredient.name, item.quantityBaseUnits, item.yieldPercent,
                ingredient.purchasePriceRupiah, ingredient.baseUnitsPerPurchaseUnit)
        }
        return if (lines.isEmpty()) null else RecipeCosting.cost(lines, recipe.portions, recipe.sellingPriceRupiah)
    }

    fun onHand(batches: List<StockBatchEntity>): Map<Long, Double> =
        batches.groupBy { it.ingredientId }.mapValues { entry -> entry.value.sumOf { it.quantityRemaining } }

    fun stockValue(batches: List<StockBatchEntity>): Double = batches.sumOf { it.quantityRemaining * it.unitCost }

    fun belowPar(ingredients: List<IngredientEntity>, batches: List<StockBatchEntity>): List<Pair<IngredientEntity, Double>> {
        val stock = onHand(batches)
        return ingredients.mapNotNull {
            val shortfall = it.parLevelBaseUnits - (stock[it.id] ?: 0.0)
            if (shortfall > 1e-6) it to shortfall else null
        }
    }

    /** Batches that expire within [days] days, including already expired ones. */
    fun expiring(batches: List<StockBatchEntity>, today: Long, days: Long = 7): List<StockBatchEntity> =
        batches.filter { it.expiryEpochDay != null && it.expiryEpochDay <= today + days }.sortedBy { it.expiryEpochDay }
}
