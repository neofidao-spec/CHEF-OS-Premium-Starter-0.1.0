package com.chefos.app.domain

import com.chefos.app.data.MovementType
import com.chefos.app.data.StockBatchEntity
import com.chefos.app.data.StockMovementEntity
import com.chefos.app.data.Summaries
import com.chefos.app.domain.auth.Access
import com.chefos.app.domain.auth.Permission
import com.chefos.app.domain.auth.PinHasher
import com.chefos.app.domain.auth.Role
import com.chefos.app.domain.common.Input
import com.chefos.app.ui.Labels
import com.chefos.app.domain.costing.RecipeCosting
import com.chefos.app.domain.costing.RecipeLineInput
import com.chefos.app.domain.inventory.BatchStock
import com.chefos.app.domain.inventory.ReceivingRules
import com.chefos.app.domain.inventory.StockAllocator
import com.chefos.app.domain.reports.DailySale
import com.chefos.app.domain.reports.Forecast
import com.chefos.app.domain.reports.Performance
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
        assertNull(Input.decimal("1.500"))            // ambiguous: 1,5 or 1500, never guessed
        assertNull(Input.decimal("12.500"))
assertTrue(Input.isAmbiguous("1.500"))
assertEquals(1500.0, Input.decimal("1.500,0")!!, 0.0)
assertThrows(IllegalArgumentException::class.java) { Input.positive("1.500", "Jumlah") }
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

    @Test fun staffOnlyOperatesAndChefCannotManageUsers() {
        assertEquals(listOf(Permission.OPERATE), Permission.entries.filter { Access.can(Role.STAFF, it) })
        assertFalse(Access.can(Role.CHEF, Permission.MANAGE_USERS))
        assertFalse(Access.can(Role.CHEF, Permission.BACKUP_RESTORE))
        assertTrue(Permission.entries.all { Access.can(Role.ADMIN, it) })
    }

    @Test fun pinIsSaltedAndVerified() {
        val first = PinHasher.newSalt()
        val second = PinHasher.newSalt()
        val hash = PinHasher.hash("123456", first)
        assertTrue(PinHasher.matches("123456", first, hash))
        assertFalse(PinHasher.matches("123457", first, hash))
        assertFalse(PinHasher.matches("123456", second, hash))
        assertThrows(IllegalArgumentException::class.java) { PinHasher.requireValid("1234") }
    }

    @Test fun foodSafetyRejectsNonFiniteReadingsAndLimits() {
        assertThrows(IllegalArgumentException::class.java) {
            FoodSafetyRules.evaluate(Double.NaN, 0.0, 5.0, "Periksa ulang")
        }
        assertThrows(IllegalArgumentException::class.java) {
            FoodSafetyRules.evaluate(2.0, Double.NEGATIVE_INFINITY, 5.0, "")
        }
        assertThrows(IllegalArgumentException::class.java) {
            FoodSafetyRules.evaluate(2.0, 0.0, Double.POSITIVE_INFINITY, "")
        }
    }

    @Test fun forecastsFromSameWeekdayThenRecentDays() {
        val sales = listOf(DailySale(1, 93, 10.0), DailySale(1, 86, 20.0), DailySale(2, 99, 7.0))
        assertEquals(mapOf(1L to 15.0, 2L to 7.0), Forecast.portions(sales, today = 100))
        assertTrue(Forecast.portions(emptyList(), 100).isEmpty())
    }

    @Test fun performancePercentagesNeedRevenue() {
        val result = Performance(200.0, 60.0, 70.0, 40.0)
        assertEquals(30.0, result.theoreticalFoodCostPercent!!, 0.0)
        assertEquals(35.0, result.actualFoodCostPercent!!, 0.0)
        assertEquals(10.0, result.variance, 0.0)
        assertEquals(90.0, result.margin, 0.0)
        assertNull(Performance(0.0, 1.0, 1.0, 1.0).actualFoodCostPercent)
    }

    @Test fun ambiguousThousandsAreRejected() {
        assertFalse(Input.isAmbiguous("12500"))
        assertFalse(Input.isAmbiguous("1.234.567"))
        assertFalse(Input.isAmbiguous("1,5"))
        assertTrue(Input.isAmbiguous("1.500"))
        assertNull(Input.decimal("1.500"))
        assertEquals(1234567.0, Input.decimal("1.234.567")!!, 0.0)
        assertEquals(1125.5, Input.decimal("1.125,5")!!, 0.0)
    }

    @Test fun labelsMapLegacyCategories() {
        assertEquals("Bahan Kering", Labels.category("Dry Goods"))
        assertEquals("Daging & Unggas", Labels.category("Meat & Poultry"))
        assertEquals("Sayuran", Labels.category("Sayuran"))
    }
}
