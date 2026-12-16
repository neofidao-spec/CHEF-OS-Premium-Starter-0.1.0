package com.chefos.app.domain.ingredients

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class IngredientValidatorTest {
    private fun valid() = IngredientDraft(
        name = "Chicken breast", category = "Meat & Poultry",
        purchaseUnit = "kg", baseUnit = "g",
        purchasePriceRupiah = 68000, baseUnitsPerPurchaseUnit = 1000.0,
        parLevelBaseUnits = 3000.0
    )

    @Test fun acceptsValidIngredient() {
        assertNull(IngredientValidator.validate(valid()))
    }

    @Test fun rejectsBlankName() {
        assertNotNull(IngredientValidator.validate(valid().copy(name = " ")))
    }

    @Test fun rejectsZeroConversion() {
        assertNotNull(IngredientValidator.validate(valid().copy(baseUnitsPerPurchaseUnit = 0.0)))
    }

    @Test fun calculatesUnitCostFromPurchasePack() {
        assertEquals(68.0, IngredientValidator.costPerBaseUnit(68000, 1000.0), 0.0001)
    }
}
