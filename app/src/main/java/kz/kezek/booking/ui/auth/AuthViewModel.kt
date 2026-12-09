package kz.kezek.booking.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kz.kezek.booking.data.model.Role
import kz.kezek.booking.di.AppContainer
import kz.kezek.booking.di.appContainer
import kz.kezek.booking.domain.AppException
import kz.kezek.booking.util.toUserMessage

/** Результат входа: куда вести пользователя дальше. */
data class SessionInfo(val role: Role, val needsSetup: Boolean)

/**
 * Общая ViewModel для экранов входа и регистрации (живёт в AuthActivity).
 * - loading: идёт ли запрос (блокируем кнопки);
 * - session: заполняется после успешного входа, Activity открывает главный экран;
 * - messages: одноразовые сообщения об ошибках (Channel, чтобы не повторялись при повороте).
 */
class AuthViewModel(private val container: AppContainer) : ViewModel() {

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private val _session = MutableStateFlow<SessionInfo?>(null)
    val session: StateFlow<SessionInfo?> = _session.asStateFlow()

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages: Flow<String> = _messages.receiveAsFlow()

    /** Пока true, системная заставка (splash) остаётся на экране. */
    @Volatile
    var isCheckingSession: Boolean = true
        private set

    init {
        checkExistingSession()
    }

    private fun checkExistingSession() {
        val uid = container.authRepository.currentUid
        if (uid == null) {
            isCheckingSession = false
            return
        }
        viewModelScope.launch {
            try {
                resolveSession(uid)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _messages.send(e.toUserMessage())
            } finally {
                isCheckingSession = false
            }
        }
    }

    /** Загружает профиль и определяет, нужна ли мастеру первичная настройка. */
    private suspend fun resolveSession(uid: String) {
        val user = container.userRepository.getUser(uid)
        if (user == null) {
            container.authRepository.logout()
            throw AppException("Профиль не найден. Зарегистрируйтесь заново")
        }
        val needsSetup = user.role == Role.MASTER && container.masterRepository.getMaster(uid) == null
        _session.value = SessionInfo(user.role, needsSetup)
    }

    fun login(email: String, password: String) = launchRequest {
        val uid = container.authRepository.login(email, password)
        resolveSession(uid)
    }

    fun register(name: String, phone: String, email: String, password: String, role: Role) = launchRequest {
        val user = container.authRepository.register(name, phone, email, password, role)
        _session.value = SessionInfo(user.role, needsSetup = user.role == Role.MASTER)
    }

    fun resetPassword(email: String) = launchRequest {
        container.authRepository.sendPasswordReset(email)
        _messages.send("Письмо для сброса пароля отправлено на $email")
    }

    private fun launchRequest(block: suspend () -> Unit) {
        if (_loading.value) return
        viewModelScope.launch {
            _loading.value = true
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _messages.send(e.toUserMessage())
            } finally {
                _loading.value = false
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { AuthViewModel(appContainer()) }
        }
    }
}
