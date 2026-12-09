package kz.kezek.booking.domain

import kz.kezek.booking.data.model.MasterProfile
import kz.kezek.booking.data.model.TimeInterval
import kz.kezek.booking.data.model.WorkingDay
import kz.kezek.booking.util.DateTimeUtils
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Расчёт свободного времени для записи. Чистый Kotlin без Android,
 * поэтому логика покрыта unit-тестами (SlotCalculatorTest).
 *
 * Алгоритм:
 * 1. Если день нерабочий или выходной, слотов нет.
 * 2. Проходим по рабочему времени с шагом slotStep (15 или 30 минут).
 * 3. Слот подходит, если услуга целиком помещается до конца рабочего дня
 *    и не пересекается ни с одной существующей записью.
 * 4. Для сегодняшнего дня убираем прошедшее время плюс 30 минут запаса.
 */
object SlotCalculator {

    const val MIN_LEAD_MINUTES = 30
    const val BOOKING_HORIZON_DAYS = 14

    fun isWorkingDate(master: MasterProfile, date: LocalDate): Boolean {
        val day = master.workingHours[date.dayOfWeek.value] ?: return false
        return day.enabled && day.endMin > day.startMin && DateTimeUtils.dateKey(date) !in master.daysOff
    }

    fun availableSlots(
        workingDay: WorkingDay?,
        isDayOff: Boolean,
        date: LocalDate,
        durationMin: Int,
        slotStep: Int,
        busy: List<TimeInterval>,
        now: LocalDateTime
    ): List<Int> {
        if (workingDay == null || !workingDay.enabled || isDayOff || durationMin <= 0) return emptyList()
        val today = now.toLocalDate()
        if (date.isBefore(today)) return emptyList()

        val earliest = if (date == today) now.hour * 60 + now.minute + MIN_LEAD_MINUTES else 0
        val step = slotStep.coerceAtLeast(5)
        val result = mutableListOf<Int>()

        var start = workingDay.startMin
        while (start + durationMin <= workingDay.endMin) {
            val end = start + durationMin
            if (start >= earliest && busy.none { it.overlaps(start, end) }) {
                result += start
            }
            start += step
        }
        return result
    }

    fun availableSlots(
        master: MasterProfile,
        date: LocalDate,
        durationMin: Int,
        busy: List<TimeInterval>,
        now: LocalDateTime
    ): List<Int> = availableSlots(
        workingDay = master.workingHours[date.dayOfWeek.value],
        isDayOff = DateTimeUtils.dateKey(date) in master.daysOff,
        date = date,
        durationMin = durationMin,
        slotStep = master.slotStep,
        busy = busy,
        now = now
    )
}
