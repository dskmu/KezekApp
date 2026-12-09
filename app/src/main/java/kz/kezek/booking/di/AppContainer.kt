package kz.kezek.booking.di

import android.content.Context
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kz.kezek.booking.KezekApp
import kz.kezek.booking.data.model.Role
import kz.kezek.booking.data.repository.AuthRepository
import kz.kezek.booking.data.repository.BookingRepository
import kz.kezek.booking.data.repository.MasterRepository
import kz.kezek.booking.data.repository.ReviewRepository
import kz.kezek.booking.data.repository.ServiceRepository
import kz.kezek.booking.data.repository.UserRepository
import kz.kezek.booking.notifications.ReminderScheduler
import kz.kezek.booking.util.AppSettings

/**
 * Ручное внедрение зависимостей (Dependency Injection).
 * Все репозитории создаются один раз на всё приложение и переиспользуются.
 * Это проще, чем Hilt/Koin, и достаточно для проекта такого размера.
 */
class AppContainer(context: Context) {

    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()

    val authRepository = AuthRepository(auth, db)
    val userRepository = UserRepository(db)
    val masterRepository = MasterRepository(db)
    val serviceRepository = ServiceRepository(db)
    val bookingRepository = BookingRepository(db)
    val reviewRepository = ReviewRepository(db)

    val settings = AppSettings(context.applicationContext)
    val reminderScheduler = ReminderScheduler(context.applicationContext)

    /** Роль текущего пользователя. Устанавливается в MainActivity при запуске. */
    var currentRole: Role = Role.CLIENT
}

/** Достаёт контейнер внутри фабрики ViewModel. */
fun CreationExtras.appContainer(): AppContainer =
    (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as KezekApp).container
