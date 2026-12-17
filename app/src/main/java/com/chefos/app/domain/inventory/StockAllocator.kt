package com.chefos.app.domain.inventory

data class BatchStock(
    val batchId: Long,
    val remaining: Double,
    val unitCost: Double,
    val receivedAtEpochMillis: Long,
    val expiryEpochDay: Long? = null
)

data class Take(val batchId: Long, val quantity: Double, val unitCost: Double)

/** FEFO for dated batches, FIFO for batches without an expiry date. */
object StockAllocator {
    const val EPSILON = 1e-6

    fun allocate(
        batches: List<BatchStock>,
        quantity: Double,
        todayEpochDay: Long,
        includeExpired: Boolean = false
    ): List<Take> {
        require(quantity.isFinite() && quantity > 0.0) { "Jumlah harus lebih besar dari nol." }
        val usable = batches
            .filter { it.remaining > EPSILON }
            .filter { includeExpired || it.expiryEpochDay == null || it.expiryEpochDay >= todayEpochDay }
            .sortedWith(
                compareBy<BatchStock> { it.expiryEpochDay ?: Long.MAX_VALUE }
                    .thenBy { it.receivedAtEpochMillis }
                    .thenBy { it.batchId }
            )
        var left = quantity
        val takes = mutableListOf<Take>()
        for (batch in usable) {
            if (left <= EPSILON) break
            val used = minOf(batch.remaining, left)
            takes += Take(batch.batchId, used, batch.unitCost)
            left -= used
        }
        require(left <= EPSILON) {
            if (includeExpired) "Stok tidak cukup." else "Stok layak pakai (belum kedaluwarsa) tidak cukup."
        }
        return takes
    }
}
