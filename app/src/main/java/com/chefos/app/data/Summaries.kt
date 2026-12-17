package com.chefos.app.data

import com.chefos.app.domain.costing.RecipeCost
import com.chefos.app.domain.costing.RecipeCosting
import com.chefos.app.domain.costing.RecipeLineInput
import com.chefos.app.domain.reports.Performance

data class IngredientUsage(val ingredientId: Long, val theoretical: Double, val actual: Double, val actualCost: Double)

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

    // Stock-count adjustments are inventory corrections, not ingredient consumption.
    // Including them here distorts actual food cost and theoretical-vs-actual usage.
    private val usageTypes = setOf(MovementType.PRODUCTION.name, MovementType.WASTE.name)

    /** [movements] must already be limited to the same period that starts on [fromDay]. */
    fun performance(
        sales: List<SaleEntity>,
        movements: List<StockMovementEntity>,
        shifts: List<ShiftEntity>,
        fromDay: Long,
        throughDay: Long = Long.MAX_VALUE,
        throughEpochMillisExclusive: Long = Long.MAX_VALUE
    ): Performance {
        val period = sales.filter { it.epochDay >= fromDay && it.epochDay <= throughDay }
        return Performance(
            revenue = period.sumOf { it.portions * it.pricePerPortionRupiah },
            theoreticalCost = period.sumOf { it.theoreticalCost },
            actualCost = -movements.filter {
                it.type in usageTypes && it.atEpochMillis < throughEpochMillisExclusive
            }.sumOf { it.quantity * it.unitCost },
            labourCost = shifts.filter {
                it.epochDay >= fromDay && it.epochDay <= throughDay
            }.sumOf { it.hours * it.hourlyRateRupiah }
        )
    }

    fun usage(
        sales: List<SaleEntity>,
        lines: List<SaleLineEntity>,
        movements: List<StockMovementEntity>,
        fromDay: Long,
        throughDay: Long = Long.MAX_VALUE,
        throughEpochMillisExclusive: Long = Long.MAX_VALUE
    ): List<IngredientUsage> {
        val inPeriod = sales.filter { it.epochDay >= fromDay && it.epochDay <= throughDay }.map { it.id }.toSet()
        val theoretical = lines.filter { it.saleId in inPeriod }.groupBy { it.ingredientId }
        val actual = movements.filter {
            it.type in usageTypes && it.atEpochMillis < throughEpochMillisExclusive
        }.groupBy { it.ingredientId }
        return (theoretical.keys + actual.keys).map { id ->
            IngredientUsage(
                ingredientId = id,
                theoretical = theoretical[id].orEmpty().sumOf { it.quantity },
                actual = -actual[id].orEmpty().sumOf { it.quantity },
                actualCost = -actual[id].orEmpty().sumOf { it.quantity * it.unitCost }
            )
        }
    }

    /** Batches that expire within [days] days, including already expired ones. */
    fun expiring(batches: List<StockBatchEntity>, today: Long, days: Long = 7): List<StockBatchEntity> =
        batches.filter {
            it.quantityRemaining > 1e-6 && it.expiryEpochDay != null && it.expiryEpochDay <= today + days
        }.sortedBy { it.expiryEpochDay }
}
