package com.chefos.app.domain.costing

import java.math.BigDecimal
import java.math.RoundingMode

data class RecipeLineInput(
    val ingredientName: String,
    val quantityBaseUnits: Double,
    val yieldPercent: Double,
    val purchasePriceRupiah: Long,
    val baseUnitsPerPurchaseUnit: Double
)

object RecipeCosting {
    fun cost(lines: List<RecipeLineInput>, portions: Double, sellingPriceRupiah: Long): RecipeCost =
        RecipeCostCalculator.calculate(
            lines = lines.map {
                CostLine(
                    ingredientName = it.ingredientName,
                    recipeQuantity = BigDecimal.valueOf(it.quantityBaseUnits),
                    costPerBaseUnit = BigDecimal.valueOf(it.purchasePriceRupiah).divide(
                        BigDecimal.valueOf(it.baseUnitsPerPurchaseUnit), 8, RoundingMode.HALF_UP
                    ),
                    edibleYield = BigDecimal.valueOf(it.yieldPercent).movePointLeft(2)
                )
            },
            portions = BigDecimal.valueOf(portions),
            sellingPricePerPortion = sellingPriceRupiah.takeIf { it > 0 }?.let { BigDecimal.valueOf(it) }
        )

    /** Raw quantity to draw from stock, including trim loss, for the requested portions. */
    fun required(quantityBaseUnits: Double, yieldPercent: Double, recipePortions: Double, portions: Double): Double {
        require(recipePortions > 0.0 && portions > 0.0) { "Porsi harus lebih besar dari nol." }
        require(yieldPercent > 0.0 && yieldPercent <= 100.0) { "Yield harus di antara 0 dan 100%." }
        return quantityBaseUnits / (yieldPercent / 100.0) * (portions / recipePortions)
    }
}
