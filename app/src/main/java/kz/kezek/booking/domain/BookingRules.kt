package kz.kezek.booking.domain

import kz.kezek.booking.data.model.Booking
import kz.kezek.booking.data.model.BookingStatus

/**
 * Бизнес-правила жизненного цикла записи. Используются и в UI
 * (какие кнопки показать), и в репозитории (проверка перед изменением).
 *
 *   PENDING ──мастер──▶ CONFIRMED ──мастер, после начала──▶ COMPLETED / NO_SHOW
 *      └──────────── CANCELLED ◀────────────┘
 */
object BookingRules {

    const val CANCEL_LIMIT_HOURS = 2
    const val MAX_ACTIVE_BOOKINGS = 3
    private const val CANCEL_LIMIT_MILLIS = CANCEL_LIMIT_HOURS * 60 * 60 * 1000L

    /** Клиент может отменить активную запись не позднее чем за 2 часа до начала. */
    fun canClientCancel(booking: Booking, nowMillis: Long): Boolean =
        booking.status.isActive && booking.startAtMillis - nowMillis >= CANCEL_LIMIT_MILLIS

    /** Мастер может отменить любую активную запись. */
    fun canMasterCancel(booking: Booking): Boolean = booking.status.isActive

    fun canConfirm(booking: Booking): Boolean = booking.status == BookingStatus.PENDING

    /** Отметить «выполнено» или «неявка» можно только после начала визита. */
    fun canFinish(booking: Booking, nowMillis: Long): Boolean =
        booking.status == BookingStatus.CONFIRMED && nowMillis >= booking.startAtMillis

    fun canReview(booking: Booking): Boolean =
        booking.status == BookingStatus.COMPLETED && !booking.reviewed
}
