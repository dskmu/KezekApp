package kz.kezek.booking.domain

import kz.kezek.booking.data.model.TimeInterval
import kz.kezek.booking.data.model.WorkingDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

/** Unit-тесты алгоритма свободных слотов. Запуск: правый клик по файлу → Run. */
class SlotCalculatorTest {

    private val day = WorkingDay(enabled = true, startMin = 9 * 60, endMin = 12 * 60) // 09:00–12:00
    private val date = LocalDate.of(2030, 1, 15)
    private val morningBefore = LocalDateTime.of(2030, 1, 14, 8, 0) // накануне

    private fun slots(
        busy: List<TimeInterval> = emptyList(),
        duration: Int = 60,
        step: Int = 30,
        now: LocalDateTime = morningBefore,
        workingDay: WorkingDay? = day,
        dayOff: Boolean = false
    ) = SlotCalculator.availableSlots(workingDay, dayOff, date, duration, step, busy, now)

    @Test
    fun `free day gives slots with step until service fits`() {
        // 60-минутная услуга с шагом 30: 9:00, 9:30, 10:00, 10:30, 11:00 (11:30 уже не помещается)
        assertEquals(listOf(540, 570, 600, 630, 660), slots())
    }

    @Test
    fun `busy interval removes overlapping slots`() {
        // Занято 10:00–11:00. Не подходят 9:30 (до 10:30), 10:00 и 10:30.
        val busy = listOf(TimeInterval("b1", 600, 660))
        assertEquals(listOf(540, 660), slots(busy))
    }

    @Test
    fun `slot ending exactly at busy start is allowed`() {
        // Услуга 9:00–10:00 и занятость с 10:00 не пересекаются.
        val busy = listOf(TimeInterval("b1", 600, 720))
        assertEquals(listOf(540), slots(busy))
    }

    @Test
    fun `disabled day and day off give no slots`() {
        assertTrue(slots(workingDay = day.copy(enabled = false)).isEmpty())
        assertTrue(slots(dayOff = true).isEmpty())
        assertTrue(slots(workingDay = null).isEmpty())
    }

    @Test
    fun `today hides past time plus lead minutes`() {
        // Сейчас 9:40 того же дня → самое раннее начало 10:10 → первый слот 10:30.
        val now = LocalDateTime.of(2030, 1, 15, 9, 40)
        assertEquals(listOf(630, 660), slots(now = now))
    }

    @Test
    fun `past date gives no slots`() {
        val now = LocalDateTime.of(2030, 1, 16, 8, 0)
        assertTrue(slots(now = now).isEmpty())
    }

    @Test
    fun `service longer than working day gives no slots`() {
        assertTrue(slots(duration = 240).isEmpty())
    }

    @Test
    fun `interval overlap is symmetric`() {
        val interval = TimeInterval("x", 600, 660)
        assertTrue(interval.overlaps(630, 690))
        assertTrue(interval.overlaps(570, 630))
        assertFalse(interval.overlaps(660, 720))
        assertFalse(interval.overlaps(540, 600))
    }
}
