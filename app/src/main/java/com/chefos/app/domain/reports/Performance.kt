package com.chefos.app.domain.reports

/** Money figures for one reporting period. */
data class Performance(
    val revenue: Double,
    /** What the sold portions should have cost according to the recipes. */
    val theoreticalCost: Double,
    /** What actually left stock through production, waste and count adjustments. */
    val actualCost: Double,
    val labourCost: Double
) {
    val theoreticalFoodCostPercent: Double? get() = percentOfRevenue(theoreticalCost)
    val actualFoodCostPercent: Double? get() = percentOfRevenue(actualCost)
    val labourPercent: Double? get() = percentOfRevenue(labourCost)
    val variance: Double get() = actualCost - theoreticalCost
    val margin: Double get() = revenue - actualCost - labourCost

    private fun percentOfRevenue(cost: Double): Double? =
        if (revenue > 0.0) Math.round(cost / revenue * 1000.0) / 10.0 else null
}

data class DailySale(val recipeId: Long, val epochDay: Long, val portions: Double)

object Forecast {
    /**
     * Portions expected on [today]: the average of the same weekday in the last four weeks,
     * or of the last seven days when that weekday has no history.
     */
    fun portions(sales: List<DailySale>, today: Long): Map<Long, Double> =
        sales.groupBy { it.recipeId }.mapNotNull { (recipeId, own) ->
            val first = own.minOf { it.epochDay }
            val sameWeekday = (1..4).map { today - 7L * it }.filter { it >= first }
            var expected = average(own, sameWeekday)
            if (expected <= 0.0) expected = average(own, (1..7).map { today - it }.filter { it >= first })
            if (expected > 0.0) recipeId to Math.ceil(expected) else null
        }.toMap()

    private fun average(sales: List<DailySale>, days: List<Long>): Double =
        if (days.isEmpty()) 0.0 else sales.filter { it.epochDay in days }.sumOf { it.portions } / days.size
}
