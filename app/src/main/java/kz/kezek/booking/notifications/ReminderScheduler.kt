package kz.kezek.booking.notifications

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import kz.kezek.booking.data.model.Booking
import kz.kezek.booking.util.DateTimeUtils
import java.util.concurrent.TimeUnit

/**
 * Локальные напоминания за час до визита через WorkManager.
 * WorkManager переживает перезапуск приложения и перезагрузку телефона.
 * Push с сервера не используется: для него нужны Cloud Functions (платный тариф).
 */
class ReminderScheduler(private val context: Context) {

    fun schedule(booking: Booking, replaceExisting: Boolean = true) {
        val triggerAt = booking.startAtMillis - TimeUnit.MINUTES.toMillis(REMIND_BEFORE_MINUTES)
        val delay = triggerAt - System.currentTimeMillis()
        if (delay <= 0) return

        val data = workDataOf(
            ReminderWorker.KEY_BOOKING_ID to booking.id,
            ReminderWorker.KEY_TITLE to "Через час: ${booking.serviceTitle}",
            ReminderWorker.KEY_TEXT to "Начало в ${DateTimeUtils.formatMinutes(booking.startMin)} · " +
                "${booking.masterName}, ${booking.masterAddress}"
        )

        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(data)
            .addTag(TAG)
            .build()

        val policy = if (replaceExisting) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP
        WorkManager.getInstance(context).enqueueUniqueWork(workName(booking.id), policy, request)
    }

    fun cancel(bookingId: String) {
        WorkManager.getInstance(context).cancelUniqueWork(workName(bookingId))
    }

    fun cancelAll() {
        WorkManager.getInstance(context).cancelAllWorkByTag(TAG)
    }

    private fun workName(bookingId: String) = "reminder_$bookingId"

    private companion object {
        const val TAG = "booking_reminder"
        const val REMIND_BEFORE_MINUTES = 60L
    }
}
