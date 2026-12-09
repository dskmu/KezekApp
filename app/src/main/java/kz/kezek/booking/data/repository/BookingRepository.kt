package kz.kezek.booking.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kz.kezek.booking.data.model.Booking
import kz.kezek.booking.data.model.BookingStatus
import kz.kezek.booking.data.model.MasterProfile
import kz.kezek.booking.data.model.Role
import kz.kezek.booking.data.model.Service
import kz.kezek.booking.data.model.TimeInterval
import kz.kezek.booking.data.model.User
import kz.kezek.booking.data.remote.Fs
import kz.kezek.booking.data.remote.asFlow
import kz.kezek.booking.data.remote.toBooking
import kz.kezek.booking.data.remote.toBusyIntervals
import kz.kezek.booking.data.remote.toMap
import kz.kezek.booking.domain.AppException
import kz.kezek.booking.domain.BookingRules
import kz.kezek.booking.domain.SlotTakenException
import kz.kezek.booking.util.DateTimeUtils
import java.time.LocalDate

/**
 * Работа с записями.
 *
 * Занятость дня хранится отдельно в daySchedules/{masterId}_{date}: там только
 * интервалы, без личных данных. Клиент читает этот документ, чтобы увидеть
 * свободное время, но не видит, кто записан к мастеру.
 */
class BookingRepository(private val db: FirebaseFirestore) {

    private val bookings get() = db.collection(Fs.BOOKINGS)

    private fun dayRef(masterId: String, date: String) =
        db.collection(Fs.DAY_SCHEDULES).document(Fs.dayId(masterId, date))

    suspend fun getBusyIntervals(masterId: String, date: String): List<TimeInterval> =
        dayRef(masterId, date).get().await().toBusyIntervals()

    /**
     * Создание записи с защитой от двойного бронирования.
     *
     * Транзакция Firestore читает документ дня, проверяет пересечение
     * и только потом записывает бронь. Если два клиента нажмут одновременно,
     * Firestore перезапустит транзакцию второго, тот увидит пересечение
     * и получит SlotTakenException.
     */
    suspend fun createBooking(
        client: User,
        master: MasterProfile,
        service: Service,
        date: LocalDate,
        startMin: Int
    ): Booking {
        val now = System.currentTimeMillis()

        val activeCount = bookings.whereEqualTo("clientId", client.uid).get().await()
            .documents.map { it.toBooking() }
            .count { it.status.isActive && it.endAtMillis > now }
        if (activeCount >= BookingRules.MAX_ACTIVE_BOOKINGS) {
            throw AppException("Можно иметь не более ${BookingRules.MAX_ACTIVE_BOOKINGS} активных записей одновременно")
        }

        val dateKey = DateTimeUtils.dateKey(date)
        val endMin = startMin + service.durationMin
        val bookingRef = bookings.document()
        val day = dayRef(master.id, dateKey)

        val booking = Booking(
            id = bookingRef.id,
            clientId = client.uid,
            clientName = client.name,
            clientPhone = client.phone,
            masterId = master.id,
            masterName = master.name,
            masterPhone = master.phone,
            masterAddress = master.address,
            serviceId = service.id,
            serviceTitle = service.title,
            price = service.price,
            durationMin = service.durationMin,
            date = dateKey,
            startMin = startMin,
            endMin = endMin,
            startAtMillis = DateTimeUtils.toMillis(date, startMin),
            status = BookingStatus.PENDING,
            createdAt = now
        )

        return db.runTransaction { tx ->
            val busy = tx.get(day).toBusyIntervals()
            if (busy.any { it.overlaps(startMin, endMin) }) throw SlotTakenException()

            val updatedBusy = busy + TimeInterval(booking.id, startMin, endMin)
            tx.set(bookingRef, booking.toMap())
            tx.set(
                day,
                mapOf(
                    "masterId" to master.id,
                    "date" to dateKey,
                    "busy" to updatedBusy.map { it.toMap() }
                )
            )
            booking
        }.await()
    }

    /** Отмена записи: меняет статус и освобождает интервал в расписании дня. */
    suspend fun cancelBooking(bookingId: String, by: Role, reason: String): Booking {
        val ref = bookings.document(bookingId)
        return db.runTransaction { tx ->
            val snapshot = tx.get(ref)
            if (!snapshot.exists()) throw AppException("Запись не найдена")
            val booking = snapshot.toBooking()

            if (!booking.status.isActive) throw AppException("Эту запись уже нельзя отменить")
            if (by == Role.CLIENT && !BookingRules.canClientCancel(booking, System.currentTimeMillis())) {
                throw AppException("Отменить запись можно не позднее чем за ${BookingRules.CANCEL_LIMIT_HOURS} часа до начала")
            }

            val day = dayRef(booking.masterId, booking.date)
            val daySnapshot = tx.get(day)
            val remaining = daySnapshot.toBusyIntervals().filterNot { it.bookingId == booking.id }

            tx.update(
                ref,
                mapOf(
                    "status" to BookingStatus.CANCELLED.name,
                    "cancelledBy" to by.name,
                    "cancelReason" to reason
                )
            )
            if (daySnapshot.exists()) {
                tx.update(day, "busy", remaining.map { it.toMap() })
            }
            booking.copy(status = BookingStatus.CANCELLED, cancelledBy = by.name, cancelReason = reason)
        }.await()
    }

    suspend fun updateStatus(bookingId: String, status: BookingStatus) {
        bookings.document(bookingId).update("status", status.name).await()
    }

    fun observeClientBookings(clientId: String): Flow<List<Booking>> =
        bookings.whereEqualTo("clientId", clientId).asFlow()
            .map { snapshot -> snapshot.documents.map { it.toBooking() } }

    fun observeMasterBookings(masterId: String, date: String): Flow<List<Booking>> =
        bookings.whereEqualTo("masterId", masterId).whereEqualTo("date", date).asFlow()
            .map { snapshot -> snapshot.documents.map { it.toBooking() }.sortedBy { it.startMin } }

    fun observeBooking(bookingId: String): Flow<Booking?> =
        bookings.document(bookingId).asFlow()
            .map { if (it.exists()) it.toBooking() else null }

    suspend fun getMasterBookings(masterId: String): List<Booking> =
        bookings.whereEqualTo("masterId", masterId).get().await().documents.map { it.toBooking() }
}
