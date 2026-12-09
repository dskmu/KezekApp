package kz.kezek.booking.ui.common.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kz.kezek.booking.data.model.Role
import kz.kezek.booking.data.model.User
import kz.kezek.booking.di.AppContainer
import kz.kezek.booking.di.appContainer
import kz.kezek.booking.domain.AppException
import kz.kezek.booking.util.UiState
import kz.kezek.booking.util.uiStateOf

class ProfileViewModel(private val container: AppContainer) : ViewModel() {

    val role: Role = container.currentRole

    private val _state = MutableStateFlow<UiState<User>>(UiState.Loading)
    val state: StateFlow<UiState<User>> = _state.asStateFlow()

    var remindersEnabled: Boolean
        get() = container.settings.remindersEnabled
        set(value) {
            container.settings.remindersEnabled = value
            // При выключении снимаем все запланированные напоминания.
            if (!value) container.reminderScheduler.cancelAll()
        }

    fun load() {
        viewModelScope.launch {
            if (_state.value !is UiState.Success) _state.value = UiState.Loading
            _state.value = uiStateOf {
                val uid = container.authRepository.requireUid()
                container.userRepository.getUser(uid) ?: throw AppException("Профиль не найден")
            }
        }
    }

    fun logout() {
        container.reminderScheduler.cancelAll()
        container.authRepository.logout()
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { ProfileViewModel(appContainer()) }
        }
    }
}
