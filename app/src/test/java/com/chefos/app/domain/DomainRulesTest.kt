package com.chefos.app.domain

import com.chefos.app.domain.common.Input
import com.chefos.app.domain.costing.RecipeCosting
import com.chefos.app.domain.costing.RecipeLineInput
import com.chefos.app.domain.inventory.BatchStock
import com.chefos.app.domain.inventory.ReceivingRules
import com.chefos.app.domain.inventory.StockAllocator
import com.chefos.app.domain.safety.FoodSafetyRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainRulesTest {
    private val batches = listOf(
        BatchStock(1, 5.0, 10.0, receivedAtEpochMillis = 1, expiryEpochDay = null),
        BatchStock(2, 5.0, 20.0, receivedAtEpochMillis = 2, expiryEpochDay = 120),
        BatchStock(3, 5.0, 30.0, receivedAtEpochMillis = 3, expiryEpochDay = 110),
        BatchStock(4, 5.0, 40.0, receivedAtEpochMillis = 4, expiryEpochDay = 90)
    )

    @Test fun allocatesFefoThenFifoAndSkipsExpired() {
        val takes = StockAllocator.allocate(batches, 12.0, todayEpochDay = 100)
        assertEquals(listOf(3L, 2L, 1L), takes.map { it.batchId })
        assertEquals(2.0, takes.last().quantity, 1e-9)
    }

    @Test fun expiredStockCanBeWastedButNotProduced() {
        assertThrows(IllegalArgumentException::class.java) { StockAllocator.allocate(batches, 16.0, 100) }
        assertEquals(4L, StockAllocator.allocate(batches, 16.0, 100, includeExpired = true).first().batchId)
    }

    @Test fun rejectsOverReceipt() {
        ReceivingRules.validate(10.0, 4.0, 6.0)
        assertThrows(IllegalArgumentException::class.java) { ReceivingRules.validate(10.0, 4.0, 6.5) }
        assertThrows(IllegalArgumentException::class.java) { ReceivingRules.validate(10.0, 0.0, 0.0) }
    }

    @Test fun failedSafetyReadingNeedsCorrection() {
        assertTrue(FoodSafetyRules.evaluate(3.0, 0.0, 5.0, ""))
        assertFalse(FoodSafetyRules.evaluate(9.0, 0.0, 5.0, "Pindahkan bahan"))
        assertThrows(IllegalArgumentException::class.java) { FoodSafetyRules.evaluate(9.0, 0.0, 5.0, " ") }
    }

    @Test fun parsesIndonesianNumbers() {
        assertEquals(1.5, Input.decimal("1,5")!!, 0.0)
        assertEquals(1.5, Input.decimal("1.5")!!, 0.0)
        assertEquals(0.125, Input.decimal("0.125")!!, 0.0)
        assertEquals(1500.0, Input.decimal("1.500")!!, 0.0)
        assertEquals(1125.5, Input.decimal("1.125,5")!!, 0.0)
        assertEquals(-18.0, Input.decimal("-18")!!, 0.0)
        assertNull(Input.decimal("abc"))
        assertEquals(1.125, Input.decimal(Input.editable(1.125))!!, 0.0)
        assertEquals("1000", Input.editable(1000.0))
    }

    @Test fun costsRecipeWithYield() {
        val cost = RecipeCosting.cost(
            listOf(RecipeLineInput("Ayam", 800.0, 80.0, 60_000, 1000.0)),
            portions = 4.0, sellingPriceRupiah = 50_000
        )
        assertEquals(60_000.0, cost.ingredientTotal.toDouble(), 0.01)
        assertEquals(15_000.0, cost.portionCost.toDouble(), 0.01)
        assertEquals(30.0, cost.foodCostPercent!!.toDouble(), 0.01)
        assertEquals(2000.0, RecipeCosting.required(800.0, 80.0, 4.0, 8.0), 1e-9)
    }
}
