package kz.kezek.booking

import android.app.Application
import kz.kezek.booking.di.AppContainer
import kz.kezek.booking.notifications.NotificationHelper

/**
 * Точка входа приложения. Создаётся системой раньше любой Activity.
 * Здесь создаётся контейнер зависимостей (репозитории, настройки),
 * который потом используют все ViewModel.
 */
class KezekApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationHelper.createChannel(this)
    }
}
