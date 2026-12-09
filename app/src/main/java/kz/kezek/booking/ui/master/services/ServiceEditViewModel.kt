package kz.kezek.booking.ui.master.services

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
import kz.kezek.booking.data.model.Service
import kz.kezek.booking.di.AppContainer
import kz.kezek.booking.di.appContainer
import kz.kezek.booking.domain.AppException
import kz.kezek.booking.util.UiState
import kz.kezek.booking.util.toUserMessage
import kz.kezek.booking.util.uiStateOf

sealed interface EditEvent {
    data class Message(val text: String) : EditEvent
    data class Done(val text: String) : EditEvent
}

/** Создание (serviceId == null) или редактирование услуги. */
class ServiceEditViewModel(
    private val container: AppContainer,
    handle: SavedStateHandle
) : ViewModel() {

    private val uid = container.authRepository.currentUid.orEmpty()
    private val serviceId: String? = handle.get<String>("serviceId")?.takeIf { it.isNotBlank() }
    val isNew: Boolean = serviceId == null

    private val _state = MutableStateFlow<UiState<Service?>>(UiState.Loading)
    val state: StateFlow<UiState<Service?>> = _state.asStateFlow()

    private val _saving = MutableStateFlow(false)
    val saving: StateFlow<Boolean> = _saving.asStateFlow()

    private val _events = Channel<EditEvent>(Channel.BUFFERED)
    val events: Flow<EditEvent> = _events.receiveAsFlow()

    var formFilled = false
    var duration: Int = 60

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.value = UiState.Loading
            _state.value = uiStateOf {
                val id = serviceId ?: return@uiStateOf null
                container.serviceRepository.getService(uid, id) ?: throw AppException("Услуга не найдена")
            }
        }
    }

    fun save(title: String, price: Long, active: Boolean) = launchAction {
        container.serviceRepository.save(
            Service(
                id = serviceId.orEmpty(),
                masterId = uid,
                title = title.trim(),
                durationMin = duration,
                price = price,
                active = active
            )
        )
        if (isNew) "Услуга добавлена" else "Изменения сохранены"
    }

    fun delete() = launchAction {
        val id = serviceId ?: throw AppException("Услуга ещё не создана")
        container.serviceRepository.delete(uid, id)
        "Услуга удалена"
    }

    private fun launchAction(block: suspend () -> String) {
        if (_saving.value) return
        viewModelScope.launch {
            _saving.value = true
            try {
                _events.send(EditEvent.Done(block()))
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
        val DURATIONS = listOf(15, 30, 45, 60, 75, 90, 120, 150, 180, 240)

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { ServiceEditViewModel(appContainer(), createSavedStateHandle()) }
        }
    }
}
