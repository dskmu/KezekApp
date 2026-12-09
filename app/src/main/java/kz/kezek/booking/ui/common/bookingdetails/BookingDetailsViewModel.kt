package kz.kezek.booking.ui.common.bookingdetails

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kz.kezek.booking.data.model.Booking
import kz.kezek.booking.data.model.BookingStatus
import kz.kezek.booking.data.model.Role
import kz.kezek.booking.di.AppContainer
import kz.kezek.booking.di.appContainer
import kz.kezek.booking.domain.AppException
import kz.kezek.booking.domain.BookingRules
import kz.kezek.booking.util.UiState
import kz.kezek.booking.util.toUserMessage

/**
 * Детали записи — общий экран для клиента и мастера.
 * Запись наблюдается в реальном времени: если мастер подтвердит запись,
 * у клиента статус обновится без перезагрузки экрана.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class BookingDetailsViewModel(
    private val container: AppContainer,
    handle: SavedStateHandle
) : ViewModel() {

    private val bookingId: String = handle.get<String>("bookingId").orEmpty()
    val role: Role = container.currentRole

    private val retryTrigger = MutableStateFlow(0)

    val state: StateFlow<UiState<Booking>> = retryTrigger.flatMapLatest {
        container.bookingRepository.observeBooking(bookingId)
            .map<Booking?, UiState<Booking>> { booking ->
                if (booking == null) UiState.Error("Запись не найдена") else UiState.Success(booking)
            }
            .onStart { emit(UiState.Loading) }
            .catch { emit(UiState.Error(it.toUserMessage())) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages: Flow<String> = _messages.receiveAsFlow()

    private val current: Booking?
        get() = (state.value as? UiState.Success)?.data

    fun retry() {
        retryTrigger.value++
    }

    fun confirm() = action {
        val booking = current ?: return@action ""
        if (!BookingRules.canConfirm(booking)) throw AppException("Запись уже обработана")
        container.bookingRepository.updateStatus(booking.id, BookingStatus.CONFIRMED)
        "Запись подтверждена"
    }

    fun complete() = finish(BookingStatus.COMPLETED, "Визит отмечен как выполненный")

    fun markNoShow() = finish(BookingStatus.NO_SHOW, "Отмечена неявка клиента")

    private fun finish(status: BookingStatus, message: String) = action {
        val booking = current ?: return@action ""
        if (!BookingRules.canFinish(booking, System.currentTimeMillis())) {
            throw AppException("Отметить визит можно после его начала")
        }
        container.bookingRepository.updateStatus(booking.id, status)
        message
    }

    fun cancel(reason: String) = action {
        container.bookingRepository.cancelBooking(bookingId, role, reason.trim())
        container.reminderScheduler.cancel(bookingId)
        "Запись отменена"
    }

    fun submitReview(rating: Int, text: String) = action {
        if (rating !in 1..5) throw AppException("Поставьте оценку от 1 до 5")
        val uid = container.authRepository.requireUid()
        val name = container.userRepository.getUser(uid)?.name ?: "Клиент"
        container.reviewRepository.submitReview(bookingId, rating, text.trim(), name)
        "Спасибо за отзыв!"
    }

    /** Общая обёртка для действий: блокирует повторные нажатия и показывает результат. */
    private fun action(block: suspend () -> String) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            try {
                val message = block()
                if (message.isNotEmpty()) _messages.send(message)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _messages.send(e.toUserMessage())
            } finally {
                _busy.value = false
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { BookingDetailsViewModel(appContainer(), createSavedStateHandle()) }
        }
    }
}
