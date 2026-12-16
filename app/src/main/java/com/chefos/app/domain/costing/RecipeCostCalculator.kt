package com.chefos.app.domain.costing

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Pure domain calculator. Quantities and unit costs must already use the same
 * normalized base unit (for example, grams with cost per gram).
 */
data class CostLine(
    val ingredientName: String,
    val recipeQuantity: BigDecimal,
    val costPerBaseUnit: BigDecimal,
    /** Edible yield as a fraction: 0.80 means 80% usable yield. */
    val edibleYield: BigDecimal = BigDecimal.ONE
)

data class RecipeCost(
    val ingredientTotal: BigDecimal,
    val portionCost: BigDecimal,
    val foodCostPercent: BigDecimal?
)

object RecipeCostCalculator {
    fun calculate(
        lines: List<CostLine>,
        portions: BigDecimal,
        sellingPricePerPortion: BigDecimal? = null
    ): RecipeCost {
        require(lines.isNotEmpty()) { "A recipe must contain at least one ingredient." }
        require(portions > BigDecimal.ZERO) { "Portions must be greater than zero." }
        lines.forEach {
            require(it.ingredientName.isNotBlank()) { "Ingredient name cannot be blank." }
            require(it.recipeQuantity >= BigDecimal.ZERO) { "Ingredient quantity cannot be negative." }
            require(it.costPerBaseUnit >= BigDecimal.ZERO) { "Unit cost cannot be negative." }
            require(it.edibleYield > BigDecimal.ZERO && it.edibleYield <= BigDecimal.ONE) {
                "Edible yield must be greater than 0 and at most 1."
            }
        }
        val total = lines.fold(BigDecimal.ZERO) { acc, line ->
            val effectiveQty = line.recipeQuantity.divide(line.edibleYield, 8, RoundingMode.HALF_UP)
            acc + effectiveQty.multiply(line.costPerBaseUnit)
        }.setScale(2, RoundingMode.HALF_UP)

        val portionCost = total.divide(portions, 2, RoundingMode.HALF_UP)
        val foodCost = sellingPricePerPortion?.let {
            require(it > BigDecimal.ZERO) { "Selling price must be greater than zero." }
            portionCost.multiply(BigDecimal("100")).divide(it, 2, RoundingMode.HALF_UP)
        }
        return RecipeCost(total, portionCost, foodCost)
    }
}
