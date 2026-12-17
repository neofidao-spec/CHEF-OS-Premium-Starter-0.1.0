package com.chefos.app.domain.safety

object FoodSafetyRules {
    /** Returns whether the reading passed. Failed readings need a corrective action. */
    fun evaluate(value: Double, min: Double, max: Double, correctiveAction: String): Boolean {
        require(min <= max) { "Batas minimum tidak boleh melebihi maksimum." }
        val passed = value in min..max
        require(passed || correctiveAction.isNotBlank()) {
            "Hasil di luar batas: tindakan koreksi wajib diisi."
        }
        return passed
    }
}
