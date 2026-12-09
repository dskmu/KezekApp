package kz.kezek.booking.data.repository

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import kz.kezek.booking.data.model.Review
import kz.kezek.booking.data.remote.Fs
import kz.kezek.booking.data.remote.toBooking
import kz.kezek.booking.data.remote.toReview
import kz.kezek.booking.domain.AppException
import kz.kezek.booking.domain.BookingRules

class ReviewRepository(private val db: FirebaseFirestore) {

    /**
     * Отзыв и пересчёт рейтинга в одной транзакции.
     * id отзыва совпадает с id записи, поэтому на одну запись возможен только один отзыв.
     * Рейтинг хранится как сумма оценок и их количество: среднее = sum / count,
     * пересчитывать все отзывы не нужно.
     */
    suspend fun submitReview(bookingId: String, rating: Int, text: String, clientName: String) {
        val bookingRef = db.collection(Fs.BOOKINGS).document(bookingId)
        db.runTransaction { tx ->
            val snapshot = tx.get(bookingRef)
            if (!snapshot.exists()) throw AppException("Запись не найдена")
            val booking = snapshot.toBooking()
            if (!BookingRules.canReview(booking)) {
                throw AppException("Отзыв можно оставить один раз и только после выполненного визита")
            }

            val reviewRef = db.collection(Fs.REVIEWS).document(booking.id)
            val masterRef = db.collection(Fs.MASTERS).document(booking.masterId)

            tx.set(
                reviewRef,
                mapOf(
                    "masterId" to booking.masterId,
                    "clientId" to booking.clientId,
                    "clientName" to clientName,
                    "rating" to rating.coerceIn(1, 5),
                    "text" to text,
                    "createdAt" to System.currentTimeMillis()
                )
            )
            tx.update(bookingRef, "reviewed", true)
            tx.update(
                masterRef,
                mapOf(
                    "ratingSum" to FieldValue.increment(rating.coerceIn(1, 5).toLong()),
                    "ratingCount" to FieldValue.increment(1L)
                )
            )
            true
        }.await()
    }

    suspend fun getReviews(masterId: String, limit: Int = 20): List<Review> =
        db.collection(Fs.REVIEWS).whereEqualTo("masterId", masterId).get().await()
            .documents.map { it.toReview() }
            .sortedByDescending { it.createdAt }
            .take(limit)
}
