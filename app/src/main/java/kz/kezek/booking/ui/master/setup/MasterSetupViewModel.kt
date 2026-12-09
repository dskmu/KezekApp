package kz.kezek.booking.ui.master.setup

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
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
import kz.kezek.booking.data.model.Category
import kz.kezek.booking.data.model.MasterProfile
import kz.kezek.booking.data.model.User
import kz.kezek.booking.di.AppContainer
import kz.kezek.booking.di.appContainer
import kz.kezek.booking.domain.AppException
import kz.kezek.booking.util.UiState
import kz.kezek.booking.util.toUserMessage
import kz.kezek.booking.util.uiStateOf

data class SetupData(val user: User, val master: MasterProfile?)

sealed interface SetupEvent {
    data class Message(val text: String) : SetupEvent
    data object Saved : SetupEvent
}

/** Первичная настройка и редактирование публичного профиля мастера. */
class MasterSetupViewModel(
    private val container: AppContainer,
    handle: SavedStateHandle
) : ViewModel() {

    val isInitial: Boolean = handle.get<Boolean>("initial") ?: false

    private val _state = MutableStateFlow<UiState<SetupData>>(UiState.Loading)
    val state: StateFlow<UiState<SetupData>> = _state.asStateFlow()

    private val _saving = MutableStateFlow(false)
    val saving: StateFlow<Boolean> = _saving.asStateFlow()

    private val _events = Channel<SetupEvent>(Channel.BUFFERED)
    val events: Flow<SetupEvent> = _events.receiveAsFlow()

    /** Форма заполняется данными из базы только один раз (не затирает ввод после поворота). */
    var formFilled = false
    var selectedCategory: Category? = null

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.value = UiState.Loading
            _state.value = uiStateOf {
                val uid = container.authRepository.requireUid()
                val user = container.userRepository.getUser(uid) ?: throw AppException("Профиль не найден")
                SetupData(user, container.masterRepository.getMaster(uid))
            }
        }
    }

    fun save(address: String, description: String, slotStep: Int) {
        val data = (_state.value as? UiState.Success)?.data ?: return
        val category = selectedCategory
        if (category == null) {
            _events.trySend(SetupEvent.Message("Выберите категорию"))
            return
        }
        if (_saving.value) return

        viewModelScope.launch {
            _saving.value = true
            try {
                val existing = data.master
                val profile = existing?.copy(
                    name = data.user.name,
                    phone = data.user.phone,
                    category = category,
                    address = address.trim(),
                    description = description.trim(),
                    slotStep = slotStep,
                    active = true
                ) ?: MasterProfile(
                    id = data.user.uid,
                    name = data.user.name,
                    phone = data.user.phone,
                    category = category,
                    description = description.trim(),
                    address = address.trim(),
                    slotStep = slotStep
                )
                container.masterRepository.saveProfile(profile, isNew = existing == null)
                _events.send(SetupEvent.Saved)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.send(SetupEvent.Message(e.toUserMessage()))
            } finally {
                _saving.value = false
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { MasterSetupViewModel(appContainer(), createSavedStateHandle()) }
        }
    }
}
