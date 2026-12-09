package kz.kezek.booking.ui.common.profile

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
import kz.kezek.booking.data.model.User
import kz.kezek.booking.di.AppContainer
import kz.kezek.booking.di.appContainer
import kz.kezek.booking.domain.AppException
import kz.kezek.booking.ui.master.services.EditEvent
import kz.kezek.booking.util.UiState
import kz.kezek.booking.util.toUserMessage
import kz.kezek.booking.util.uiStateOf

class EditProfileViewModel(private val container: AppContainer) : ViewModel() {

    private val _state = MutableStateFlow<UiState<User>>(UiState.Loading)
    val state: StateFlow<UiState<User>> = _state.asStateFlow()

    private val _saving = MutableStateFlow(false)
    val saving: StateFlow<Boolean> = _saving.asStateFlow()

    private val _events = Channel<EditEvent>(Channel.BUFFERED)
    val events: Flow<EditEvent> = _events.receiveAsFlow()

    var formFilled = false

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.value = UiState.Loading
            _state.value = uiStateOf {
                val uid = container.authRepository.requireUid()
                container.userRepository.getUser(uid) ?: throw AppException("Профиль не найден")
            }
        }
    }

    /** Имя и телефон обновляются в users и, для мастера, в публичном профиле masters. */
    fun save(name: String, phone: String) {
        val user = (_state.value as? UiState.Success)?.data ?: return
        if (_saving.value) return
        viewModelScope.launch {
            _saving.value = true
            try {
                container.userRepository.updateContact(user.uid, name.trim(), phone)
                if (user.role == Role.MASTER) {
                    container.masterRepository.updateContact(user.uid, name.trim(), phone)
                }
                _events.send(EditEvent.Done("Данные сохранены"))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.send(EditEvent.Message(e.toUserMessage()))
            } finally {
                _saving.value = false
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { EditProfileViewModel(appContainer()) }
        }
    }
}
