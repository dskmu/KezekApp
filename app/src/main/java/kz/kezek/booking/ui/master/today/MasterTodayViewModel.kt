package kz.kezek.booking.ui.master.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kz.kezek.booking.data.model.Booking
import kz.kezek.booking.data.model.BookingStatus
import kz.kezek.booking.di.AppContainer
import kz.kezek.booking.di.appContainer
import kz.kezek.booking.util.DateTimeUtils
import kz.kezek.booking.util.UiState
import kz.kezek.booking.util.toUserMessage
import java.time.LocalDate

/**
 * Экран «Сегодня» мастера: записи на текущий день в реальном времени.
 * Новая запись клиента появляется здесь сразу, без обновления.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MasterTodayViewModel(private val container: AppContainer) : ViewModel() {

    private val uid = container.authRepository.currentUid.orEmpty()
    val today: LocalDate = LocalDate.now()
    private val retryTrigger = MutableStateFlow(0)

    val state: StateFlow<UiState<List<Booking>>> = retryTrigger.flatMapLatest {
        container.bookingRepository.observeMasterBookings(uid, DateTimeUtils.dateKey(today))
            .map<List<Booking>, UiState<List<Booking>>> { list ->
                UiState.Success(list.filter { it.status != BookingStatus.CANCELLED })
            }
            .onStart { emit(UiState.Loading) }
            .catch { emit(UiState.Error(it.toUserMessage())) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    /** null — ещё не проверено; false — услуг нет, показываем подсказку. */
    private val _hasServices = MutableStateFlow<Boolean?>(null)
    val hasServices: StateFlow<Boolean?> = _hasServices.asStateFlow()

    fun retry() {
        retryTrigger.value++
    }

    fun checkServices() {
        viewModelScope.launch {
            _hasServices.value = try {
                container.serviceRepository.getServices(uid).any { it.active }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { MasterTodayViewModel(appContainer()) }
        }
    }
}
