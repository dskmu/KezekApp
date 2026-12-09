package kz.kezek.booking.util

import android.content.Context

/** Локальные настройки пользователя (SharedPreferences). */
class AppSettings(context: Context) {

    private val prefs = context.getSharedPreferences("kezek_settings", Context.MODE_PRIVATE)

    var remindersEnabled: Boolean
        get() = prefs.getBoolean(KEY_REMINDERS, true)
        set(value) = prefs.edit().putBoolean(KEY_REMINDERS, value).apply()

    private companion object {
        const val KEY_REMINDERS = "reminders_enabled"
    }
}
