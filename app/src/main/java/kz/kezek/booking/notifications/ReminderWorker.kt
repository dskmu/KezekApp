package kz.kezek.booking.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import kz.kezek.booking.data.model.BookingStatus
import kz.kezek.booking.data.remote.Fs
import kz.kezek.booking.util.AppSettings

/**
 * Срабатывает за час до визита. Перед показом проверяет в базе, что запись
 * ещё активна: мастер мог отменить её с другого устройства.
 */
class ReminderWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val bookingId = inputData.getString(KEY_BOOKING_ID) ?: return Result.success()
        if (!AppSettings(applicationContext).remindersEnabled) return Result.success()

        val stillActive = try {
            val snapshot = FirebaseFirestore.getInstance()
                .collection(Fs.BOOKINGS).document(bookingId).get().await()
            snapshot.exists() && BookingStatus.from(snapshot.getString("status")).isActive
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            true // нет сети: лучше напомнить, чем промолчать
        }

        if (stillActive) {
            NotificationHelper.show(
                context = applicationContext,
                notificationId = bookingId.hashCode(),
                title = inputData.getString(KEY_TITLE) ?: "Напоминание о записи",
                text = inputData.getString(KEY_TEXT) ?: ""
            )
        }
        return Result.success()
    }

    companion object {
        const val KEY_BOOKING_ID = "booking_id"
        const val KEY_TITLE = "title"
        const val KEY_TEXT = "text"
    }
}
