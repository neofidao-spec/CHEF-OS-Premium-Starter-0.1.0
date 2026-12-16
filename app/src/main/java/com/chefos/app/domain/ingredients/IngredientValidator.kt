package com.chefos.app.domain.ingredients

data class IngredientDraft(
    val name: String,
    val category: String,
    val purchaseUnit: String,
    val baseUnit: String,
    val purchasePriceRupiah: Long,
    val baseUnitsPerPurchaseUnit: Double,
    val parLevelBaseUnits: Double
)

object IngredientValidator {
    fun validate(draft: IngredientDraft): String? {
        if (draft.name.isBlank()) return "Nama bahan wajib diisi."
        if (draft.category.isBlank()) return "Kategori wajib diisi."
        if (draft.purchasePriceRupiah < 0) return "Harga beli tidak boleh negatif."
        if (!draft.baseUnitsPerPurchaseUnit.isFinite() || draft.baseUnitsPerPurchaseUnit <= 0.0) {
            return "Konversi satuan harus lebih besar dari nol."
        }
        if (!draft.parLevelBaseUnits.isFinite() || draft.parLevelBaseUnits < 0.0) {
            return "Par level tidak boleh negatif."
        }
        return null
    }

    fun costPerBaseUnit(priceRupiah: Long, baseUnitsPerPurchaseUnit: Double): Double {
        require(priceRupiah >= 0) { "Price cannot be negative." }
        require(baseUnitsPerPurchaseUnit.isFinite() && baseUnitsPerPurchaseUnit > 0.0) {
            "Conversion must be greater than zero."
        }
        return priceRupiah.toDouble() / baseUnitsPerPurchaseUnit
    }
}
