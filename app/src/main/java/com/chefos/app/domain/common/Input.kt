package com.chefos.app.domain.common

import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Parsing and formatting that follows Indonesian number conventions. */
object Input {
    private val locale = Locale("id", "ID")
    private val dateFormat = DateTimeFormatter.ofPattern("d MMM yyyy", locale)

    /** "1.234,5": dots group thousands and the comma marks decimals. */
    private val groupedWithComma = Regex("""-?\d{1,3}(\.\d{3})+,\d+""")

    /** "1.234.567": two or more thousand groups cannot be a decimal. */
    private val groupedOnly = Regex("""-?\d{1,3}(\.\d{3}){2,}""")

    /** One dot followed by exactly three digits, e.g. "12.500": is it 12,5 or 12500? */
    private val ambiguousDot = Regex("""-?[1-9]\d{0,2}\.\d{3}""")

    const val AMBIGUOUS_MESSAGE =
        "angka ambigu. Pakai koma untuk desimal (12,5) atau tulis ribuan tanpa titik (12500)."

    /** True for input such as "1.500" that could mean 1,5 or 1500. Such input is never guessed. */
    fun isAmbiguous(text: String): Boolean = ambiguousDot.matches(text.trim())

    /**
     * Accepts "1,5", "1.5", "0.125", "1.125,5" and "1.234.567".
     * Returns null for invalid or ambiguous input ("1.500"), so a quantity is never silently
     * multiplied by a thousand.
     */
    fun decimal(text: String): Double? {
        val t = text.trim().replace(" ", "")
        if (t.isEmpty() || isAmbiguous(t)) return null
        val normalized = when {
            groupedWithComma.matches(t) || groupedOnly.matches(t) -> t.replace(".", "").replace(',', '.')
            t.count { it == ',' } == 1 && '.' !in t -> t.replace(',', '.')
            ',' !in t && t.count { it == '.' } <= 1 -> t
            else -> return null
        }
        return normalized.toDoubleOrNull()?.takeIf { it.isFinite() }
    }

    private fun parsed(text: String, label: String): Double? {
        require(!isAmbiguous(text)) { "$label: $AMBIGUOUS_MESSAGE" }
        return decimal(text)
    }

    fun positive(text: String, label: String): Double {
        val value = parsed(text, label)
        require(value != null && value > 0.0) { "$label harus lebih besar dari nol." }
        return value
    }

    fun nonNegative(text: String, label: String): Double {
        val value = parsed(text, label)
        require(value != null && value >= 0.0) { "$label harus angka nol atau lebih." }
        return value
    }

    /** A required number that may be negative, such as a freezer temperature. */
    fun number(text: String, label: String): Double =
        requireNotNull(parsed(text, label)) { "Isi $label dengan angka." }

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

    /** ISO date used inside forms, files and backups. */
    fun date(epochDay: Long): String = LocalDate.ofEpochDay(epochDay).toString()

    /** Human date for screens, for example "17 Des 2026". */
    fun displayDate(epochDay: Long): String = LocalDate.ofEpochDay(epochDay).format(dateFormat)

    fun rupiah(value: Double): String =
        NumberFormat.getCurrencyInstance(locale).apply { maximumFractionDigits = 0 }.format(value)

    fun quantity(value: Double): String =
        NumberFormat.getNumberInstance(locale).apply { maximumFractionDigits = 3 }.format(value)

    /** "39,7%". */
    fun percent(value: Double): String =
        NumberFormat.getNumberInstance(locale).apply { maximumFractionDigits = 1 }.format(value) + "%"
}
