package kz.kezek.booking.util

import java.util.Locale

object Formatters {

    /** 4000 -> "4 000 ₸" (неразрывные пробелы, чтобы сумма не переносилась). */
    fun price(value: Long): String {
        val grouped = String.format(Locale.US, "%,d", value).replace(',', ' ')
        return "$grouped ₸"
    }

    fun rating(value: Double): String = String.format(Locale.US, "%.1f", value)

    /** Формат телефона для отображения: +7 701 234 56 78. */
    fun phone(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        if (digits.length != 11) return raw
        val d = "7" + digits.substring(1)
        return "+${d[0]} ${d.substring(1, 4)} ${d.substring(4, 7)} ${d.substring(7, 9)} ${d.substring(9, 11)}"
    }

    /** "★★★★☆" для отзывов. */
    fun stars(rating: Int): String {
        val r = rating.coerceIn(0, 5)
        return "★".repeat(r) + "☆".repeat(5 - r)
    }
}
