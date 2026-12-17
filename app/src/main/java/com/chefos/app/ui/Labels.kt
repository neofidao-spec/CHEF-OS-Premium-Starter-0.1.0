package com.chefos.app.ui

import androidx.compose.ui.graphics.Color
import com.chefos.app.data.MovementType
import com.chefos.app.data.OrderStatus
import com.chefos.app.data.WasteStatus
import com.chefos.app.ui.theme.Info
import com.chefos.app.ui.theme.Negative
import com.chefos.app.ui.theme.Neutral
import com.chefos.app.ui.theme.Positive
import com.chefos.app.ui.theme.Warning

/**
 * Stored codes stay stable (they are in databases and backups); this is the only place that
 * turns them into Indonesian words and colours for the screen.
 */
data class StatusLabel(val text: String, val color: Color)

object Labels {
    fun order(status: String) = when (status) {
        OrderStatus.OPEN -> StatusLabel("Terbuka", Info)
        OrderStatus.RECEIVED -> StatusLabel("Diterima", Positive)
        OrderStatus.CANCELLED -> StatusLabel("Dibatalkan", Neutral)
        else -> StatusLabel(status, Neutral)
    }

    fun waste(status: String) = when (status) {
        WasteStatus.PENDING -> StatusLabel("Menunggu", Warning)
        WasteStatus.REJECTED -> StatusLabel("Ditolak", Negative)
        else -> StatusLabel("Disetujui", Positive)
    }

    fun movement(type: String) = when (runCatching { MovementType.valueOf(type) }.getOrNull()) {
        MovementType.OPENING -> StatusLabel("Stok awal", Info)
        MovementType.RECEIPT -> StatusLabel("Penerimaan", Positive)
        MovementType.PRODUCTION -> StatusLabel("Produksi", Neutral)
        MovementType.WASTE -> StatusLabel("Waste", Negative)
        MovementType.ADJUSTMENT -> StatusLabel("Opname", Warning)
        MovementType.TRANSFER -> StatusLabel("Transfer", Info)
        null -> StatusLabel(type, Neutral)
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
