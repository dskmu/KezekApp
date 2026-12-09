package kz.kezek.booking.domain

import kz.kezek.booking.data.model.Booking
import kz.kezek.booking.data.model.BookingStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class BookingRulesTest {

    private val hour = 60 * 60 * 1000L
    private val now = 1_000_000_000_000L

    private fun booking(status: BookingStatus, startsIn: Long, reviewed: Boolean = false) = Booking(
        id = "b", clientId = "c", clientName = "Клиент", clientPhone = "",
        masterId = "m", masterName = "Мастер", masterPhone = "", masterAddress = "",
        serviceId = "s", serviceTitle = "Стрижка", price = 4000, durationMin = 60,
        date = "2030-01-15", startMin = 600, endMin = 660,
        startAtMillis = now + startsIn, status = status, reviewed = reviewed
    )

    @Test
    fun `client can cancel only 2 hours before start`() {
        assertTrue(BookingRules.canClientCancel(booking(BookingStatus.PENDING, 3 * hour), now))
        assertTrue(BookingRules.canClientCancel(booking(BookingStatus.CONFIRMED, 2 * hour), now))
        assertFalse(BookingRules.canClientCancel(booking(BookingStatus.CONFIRMED, hour), now))
        assertFalse(BookingRules.canClientCancel(booking(BookingStatus.CANCELLED, 5 * hour), now))
    }

    @Test
    fun `visit can be finished only after start`() {
        assertFalse(BookingRules.canFinish(booking(BookingStatus.CONFIRMED, hour), now))
        assertTrue(BookingRules.canFinish(booking(BookingStatus.CONFIRMED, -hour), now))
        assertFalse(BookingRules.canFinish(booking(BookingStatus.PENDING, -hour), now))
    }

    @Test
    fun `review only once for completed visit`() {
        assertTrue(BookingRules.canReview(booking(BookingStatus.COMPLETED, -hour)))
        assertFalse(BookingRules.canReview(booking(BookingStatus.COMPLETED, -hour, reviewed = true)))
        assertFalse(BookingRules.canReview(booking(BookingStatus.NO_SHOW, -hour)))
    }

    @Test
    fun `stats count revenue and no show rate`() {
        val today = LocalDate.of(2030, 1, 15) // вторник
        val list = listOf(
            booking(BookingStatus.COMPLETED, -hour).copy(id = "1", price = 5000),
            booking(BookingStatus.COMPLETED, -hour).copy(id = "2", price = 3000),
            booking(BookingStatus.NO_SHOW, -hour).copy(id = "3"),
            booking(BookingStatus.CANCELLED, -hour).copy(id = "4")
        )
        val stats = StatsCalculator.calculate(list, StatsPeriod.WEEK, today, now)
        assertEquals(8000L, stats.revenue)
        assertEquals(2, stats.completed)
        assertEquals(33, stats.noShowRate)
        assertEquals(4000L, stats.averageCheck)
        assertEquals(8000L, stats.revenueByWeekday[1])
    }
}
