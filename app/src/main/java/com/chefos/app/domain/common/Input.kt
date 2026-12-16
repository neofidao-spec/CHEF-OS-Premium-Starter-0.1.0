package com.chefos.app.domain.common

import java.text.NumberFormat
import java.time.LocalDate
import java.util.Locale

/** Parsing and formatting that follows Indonesian number conventions. */
object Input {
    private val locale = Locale("id", "ID")
    private val grouped = Regex("""\d{1,3}(\.\d{3})+(,\d+)?""")

    /** Accepts "1,5", "1.5" and grouped values such as "1.500" (one thousand five hundred). */
    fun decimal(text: String): Double? {
        val t = text.trim()
        val normalized = when {
            grouped.matches(t) && !t.startsWith("0.") -> t.replace(".", "").replace(',', '.')
            else -> t.replace(',', '.')
        }
        return normalized.toDoubleOrNull()?.takeIf { it.isFinite() }
    }

    fun positive(text: String, label: String): Double {
        val value = decimal(text)
        require(value != null && value > 0.0) { "$label harus lebih besar dari nol." }
        return value
    }

    fun nonNegative(text: String, label: String): Double {
        val value = decimal(text)
        require(value != null && value >= 0.0) { "$label harus angka nol atau lebih." }
        return value
    }

    /** Blank means "no date"; otherwise the format is yyyy-mm-dd. */
    fun epochDay(text: String): Long? {
        if (text.isBlank()) return null
        return requireNotNull(runCatching { LocalDate.parse(text.trim()).toEpochDay() }.getOrNull()) {
            "Format tanggal harus yyyy-mm-dd."
        }
    }

    /** Text for pre-filling an input field; it parses back to the same value. */
    fun editable(value: Double): String =
        java.math.BigDecimal.valueOf(value).stripTrailingZeros().toPlainString().replace('.', ',')

    fun date(epochDay: Long): String = LocalDate.ofEpochDay(epochDay).toString()

    fun rupiah(value: Double): String =
        NumberFormat.getCurrencyInstance(locale).apply { maximumFractionDigits = 0 }.format(value)

    fun quantity(value: Double): String =
        NumberFormat.getNumberInstance(locale).apply { maximumFractionDigits = 3 }.format(value)
}
