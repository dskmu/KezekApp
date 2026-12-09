package kz.kezek.booking.data.model

/** Роль пользователя: клиент записывается, мастер принимает записи. */
enum class Role {
    CLIENT, MASTER;

    companion object {
        fun from(value: String?): Role = entries.firstOrNull { it.name == value } ?: CLIENT
    }
}

/** Категории услуг для фильтра в каталоге. */
enum class Category(val title: String) {
    BARBER("Барбершоп"),
    BEAUTY("Маникюр и красота"),
    CAR("Автомойка и сервис"),
    TUTOR("Репетитор"),
    MASSAGE("Массаж и SPA"),
    OTHER("Другое");

    companion object {
        fun from(value: String?): Category = entries.firstOrNull { it.name == value } ?: OTHER
        fun fromTitle(title: String): Category? = entries.firstOrNull { it.title == title }
    }
}

/** Аккаунт пользователя (коллекция users). */
data class User(
    val uid: String,
    val name: String,
    val phone: String,
    val email: String,
    val role: Role,
    val createdAt: Long = 0L
)

/**
 * Рабочий день мастера. Время хранится в минутах от полуночи:
 * 9:00 = 540, 18:00 = 1080. Так проще считать пересечения интервалов.
 */
data class WorkingDay(
    val enabled: Boolean,
    val startMin: Int,
    val endMin: Int
) {
    companion object {
        /** Ключи 1..7 = понедельник..воскресенье (как DayOfWeek.value). */
        fun defaultWeek(): Map<Int, WorkingDay> = (1..7).associateWith { day ->
            when (day) {
                in 1..5 -> WorkingDay(true, 9 * 60, 18 * 60)
                6 -> WorkingDay(true, 10 * 60, 16 * 60)
                else -> WorkingDay(false, 10 * 60, 16 * 60)
            }
        }
    }
}

/** Публичный профиль мастера (коллекция masters). */
data class MasterProfile(
    val id: String,
    val name: String,
    val phone: String,
    val category: Category,
    val description: String,
    val address: String,
    val slotStep: Int = 30,
    val workingHours: Map<Int, WorkingDay> = WorkingDay.defaultWeek(),
    val daysOff: List<String> = emptyList(),
    val ratingSum: Long = 0L,
    val ratingCount: Long = 0L,
    val active: Boolean = true
) {
    val rating: Double
        get() = if (ratingCount == 0L) 0.0 else ratingSum.toDouble() / ratingCount
}

/** Услуга мастера (подколлекция masters/{id}/services). */
data class Service(
    val id: String = "",
    val masterId: String,
    val title: String,
    val durationMin: Int,
    val price: Long,
    val active: Boolean = true
)

/** Жизненный цикл записи. */
enum class BookingStatus(val title: String) {
    PENDING("Ожидает подтверждения"),
    CONFIRMED("Подтверждена"),
    COMPLETED("Выполнена"),
    NO_SHOW("Неявка"),
    CANCELLED("Отменена");

    /** Активная запись занимает время в расписании мастера. */
    val isActive: Boolean
        get() = this == PENDING || this == CONFIRMED

    companion object {
        fun from(value: String?): BookingStatus = entries.firstOrNull { it.name == value } ?: PENDING
    }
}

/**
 * Запись клиента к мастеру (коллекция bookings).
 * Имена, телефоны и название услуги копируются в запись,
 * чтобы история не ломалась, если мастер потом изменит или удалит услугу.
 */
data class Booking(
    val id: String,
    val clientId: String,
    val clientName: String,
    val clientPhone: String,
    val masterId: String,
    val masterName: String,
    val masterPhone: String,
    val masterAddress: String,
    val serviceId: String,
    val serviceTitle: String,
    val price: Long,
    val durationMin: Int,
    val date: String,
    val startMin: Int,
    val endMin: Int,
    val startAtMillis: Long,
    val status: BookingStatus,
    val cancelledBy: String = "",
    val cancelReason: String = "",
    val reviewed: Boolean = false,
    val createdAt: Long = 0L
) {
    val endAtMillis: Long
        get() = startAtMillis + durationMin * 60_000L
}

/** Занятый интервал в расписании дня мастера (документ daySchedules). */
data class TimeInterval(
    val bookingId: String,
    val start: Int,
    val end: Int
) {
    /** Два интервала пересекаются, если каждый начинается раньше, чем заканчивается другой. */
    fun overlaps(otherStart: Int, otherEnd: Int): Boolean = otherStart < end && start < otherEnd
}

/** Отзыв клиента (коллекция reviews, id = id записи). */
data class Review(
    val id: String,
    val masterId: String,
    val clientId: String,
    val clientName: String,
    val rating: Int,
    val text: String,
    val createdAt: Long
)
