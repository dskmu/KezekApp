package kz.kezek.booking.domain

import kz.kezek.booking.data.model.Booking
import kz.kezek.booking.data.model.BookingStatus
import java.time.LocalDate

enum class StatsPeriod(val days: Int) {
    WEEK(7),
    MONTH(30)
}

data class MasterStats(
    val revenue: Long,
    val completed: Int,
    val noShows: Int,
    val cancelled: Int,
    val noShowRate: Int,
    val averageCheck: Long,
    val upcomingRevenue: Long,
    /** Выручка по дням недели: индекс 0 = понедельник, 6 = воскресенье. */
    val revenueByWeekday: List<Long>
)

/** Подсчёт статистики мастера за период. Чистая функция, покрыта тестами. */
object StatsCalculator {

    fun calculate(
        bookings: List<Booking>,
        period: StatsPeriod,
        today: LocalDate,
        nowMillis: Long
    ): MasterStats {
        val from = today.minusDays((period.days - 1).toLong())

        val inPeriod = bookings.mapNotNull { booking ->
            val date = runCatching { LocalDate.parse(booking.date) }.getOrNull()
            if (date == null || date.isBefore(from) || date.isAfter(today)) null else booking to date
        }

        val completed = inPeriod.filter { it.first.status == BookingStatus.COMPLETED }
        val noShows = inPeriod.count { it.first.status == BookingStatus.NO_SHOW }
        val cancelled = inPeriod.count { it.first.status == BookingStatus.CANCELLED }
        val revenue = completed.sumOf { it.first.price }

        val byWeekday = MutableList(7) { 0L }
        completed.forEach { (booking, date) ->
            byWeekday[date.dayOfWeek.value - 1] += booking.price
        }

        val finished = completed.size + noShows
        val noShowRate = if (finished == 0) 0 else noShows * 100 / finished
        val averageCheck = if (completed.isEmpty()) 0L else revenue / completed.size

        val upcoming = bookings
            .filter { it.status.isActive && it.startAtMillis > nowMillis }
            .sumOf { it.price }

        return MasterStats(
            revenue = revenue,
            completed = completed.size,
            noShows = noShows,
            cancelled = cancelled,
            noShowRate = noShowRate,
            averageCheck = averageCheck,
            upcomingRevenue = upcoming,
            revenueByWeekday = byWeekday
        )
    }
}
