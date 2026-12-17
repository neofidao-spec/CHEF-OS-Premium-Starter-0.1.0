package com.chefos.app.domain.inventory

object ReceivingRules {
    /** Over-receipt is rejected so the same order line cannot be received twice. */
    fun validate(ordered: Double, alreadyReceived: Double, incoming: Double) {
        require(incoming.isFinite() && incoming > 0.0) { "Jumlah diterima harus lebih besar dari nol." }
        require(incoming <= ordered - alreadyReceived + StockAllocator.EPSILON) {
            "Jumlah melebihi sisa pesanan."
        }
    }

    fun isComplete(ordered: Double, received: Double): Boolean =
        received >= ordered - StockAllocator.EPSILON
}
