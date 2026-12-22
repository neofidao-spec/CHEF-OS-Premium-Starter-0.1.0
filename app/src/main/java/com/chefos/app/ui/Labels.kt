package com.chefos.app.ui

import com.chefos.app.data.MovementType
import com.chefos.app.data.OrderStatus
import com.chefos.app.data.WasteStatus

/**
 * Stored codes stay stable (they are in databases and backups); this is the only place that
 * turns them into Indonesian words and tones for the screen.
 */
enum class Tone { INFO, POSITIVE, WARNING, NEGATIVE, NEUTRAL }

data class StatusLabel(val text: String, val tone: Tone)

object Labels {
    fun order(status: String) = when (status) {
        OrderStatus.OPEN -> StatusLabel("Terbuka", Tone.INFO)
        OrderStatus.RECEIVED -> StatusLabel("Diterima", Tone.POSITIVE)
        OrderStatus.CANCELLED -> StatusLabel("Dibatalkan", Tone.NEUTRAL)
        else -> StatusLabel(status, Tone.NEUTRAL)
    }

    fun waste(status: String) = when (status) {
        WasteStatus.PENDING -> StatusLabel("Menunggu", Tone.WARNING)
        WasteStatus.REJECTED -> StatusLabel("Ditolak", Tone.NEGATIVE)
        else -> StatusLabel("Disetujui", Tone.POSITIVE)
    }

    fun movement(type: String) = when (runCatching { MovementType.valueOf(type) }.getOrNull()) {
        MovementType.OPENING -> StatusLabel("Stok awal", Tone.INFO)
        MovementType.RECEIPT -> StatusLabel("Penerimaan", Tone.POSITIVE)
        MovementType.PRODUCTION -> StatusLabel("Produksi", Tone.NEUTRAL)
        MovementType.WASTE -> StatusLabel("Waste", Tone.NEGATIVE)
        MovementType.ADJUSTMENT -> StatusLabel("Opname", Tone.WARNING)
        MovementType.TRANSFER -> StatusLabel("Transfer", Tone.INFO)
        null -> StatusLabel(type, Tone.NEUTRAL)
    }

    /** Ingredient categories. Older data stored English names; they are shown in Indonesian. */
    val categories = listOf(
        "Daging & Unggas", "Seafood", "Sayuran", "Buah", "Susu & Olahan", "Bahan Kering",
        "Bumbu & Rempah", "Minyak & Saus", "Roti & Pastry", "Minuman", "Lainnya"
    )

    private val legacyCategories = mapOf(
        "Meat & Poultry" to "Daging & Unggas",
        "Seafood" to "Seafood",
        "Vegetables" to "Sayuran",
        "Fruit" to "Buah",
        "Dairy" to "Susu & Olahan",
        "Dry Goods" to "Bahan Kering",
        "Bakery" to "Roti & Pastry",
        "Other" to "Lainnya"
    )

    fun category(stored: String): String = legacyCategories[stored] ?: stored

    val units = listOf("kg", "g", "L", "ml", "pcs", "pack", "btl", "kaleng", "ikat")

    /** Sensible default conversion when the purchase and base units are chosen. */
    fun defaultConversion(purchase: String, base: String): String? = when {
        purchase == base -> "1"
        purchase == "kg" && base == "g" -> "1000"
        purchase == "L" && base == "ml" -> "1000"
        else -> null
    }
}
