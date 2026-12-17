package com.chefos.app.data

import java.time.Instant

object CsvExport {
    fun movements(movements: List<StockMovementEntity>, ingredientNames: Map<Long, String>): String {
        val header = listOf("waktu", "bahan", "tipe", "jumlah", "unit", "biaya_per_unit", "nilai", "referensi", "petugas")
        val rows = movements.map {
            listOf(
                Instant.ofEpochMilli(it.atEpochMillis).toString(),
                text(ingredientNames[it.ingredientId] ?: "#${it.ingredientId}"),
                it.type,
                it.quantity.toString(),
                text(it.unit),
                it.unitCost.toString(),
                (it.quantity * it.unitCost).toString(),
                text(it.reference),
                text(it.actor)
            )
        }
        return (listOf(header) + rows).joinToString("\r\n", postfix = "\r\n") { it.joinToString(",") }
    }

    /** Quotes free text and neutralises spreadsheet formulas. */
    fun text(value: String): String {
        val safe = if (value.firstOrNull() in listOf('=', '+', '-', '@', '\t', '\r')) "'$value" else value
        return "\"" + safe.replace("\"", "\"\"") + "\""
    }
}
