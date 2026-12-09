package kz.kezek.booking.util

import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

/** Работа с датами и временем. Без Android-зависимостей, поэтому используется в тестах. */
object DateTimeUtils {

    private val ru: Locale = Locale.forLanguageTag("ru")

    private val weekdaysShort = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
    private val weekdaysFull = listOf(
        "Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота", "Воскресенье"
    )
    private val monthsGenitive = listOf(
        "января", "февраля", "марта", "апреля", "мая", "июня",
        "июля", "августа", "сентября", "октября", "ноября", "декабря"
    )
    private val monthsShort = listOf(
        "янв", "фев", "мар", "апр", "мая", "июн", "июл", "авг", "сен", "окт", "ноя", "дек"
    )

    /** Ключ даты для базы: 2026-12-15. */
    fun dateKey(date: LocalDate): String = date.toString()

    fun parseKey(key: String): LocalDate = LocalDate.parse(key)

    /** 600 -> "10:00". */
    fun formatMinutes(minutes: Int): String =
        String.format(Locale.US, "%02d:%02d", minutes / 60, minutes % 60)

    fun formatRange(start: Int, end: Int): String = "${formatMinutes(start)}–${formatMinutes(end)}"

    fun toMillis(date: LocalDate, minutes: Int): Long =
        date.atStartOfDay(ZoneId.systemDefault())
            .plusMinutes(minutes.toLong())
            .toInstant()
            .toEpochMilli()

    /** "Вторник, 15 декабря". */
    fun pretty(date: LocalDate): String =
        "${weekdaysFull[date.dayOfWeek.value - 1]}, ${date.dayOfMonth} ${monthsGenitive[date.monthValue - 1]}"

    fun pretty(key: String): String = runCatching { pretty(parseKey(key)) }.getOrDefault(key)

    /** "15 декабря". */
    fun dayMonth(date: LocalDate): String = "${date.dayOfMonth} ${monthsGenitive[date.monthValue - 1]}"

    fun weekdayShort(dayOfWeek: Int): String = weekdaysShort[dayOfWeek - 1]

    fun weekdayFull(dayOfWeek: Int): String = weekdaysFull[dayOfWeek - 1]

    fun monthShort(date: LocalDate): String = monthsShort[date.monthValue - 1]

    /** 90 -> "1 ч 30 мин". */
    fun formatDuration(minutes: Int): String {
        val h = minutes / 60
        val m = minutes % 60
        return when {
            h == 0 -> "$m мин"
            m == 0 -> "$h ч"
            else -> "$h ч $m мин"
        }
    }

    @Suppress("unused")
    fun locale(): Locale = ru
}
