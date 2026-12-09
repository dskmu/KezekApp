package kz.kezek.booking.ui.client.mybookings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kz.kezek.booking.data.model.Booking
import kz.kezek.booking.di.AppContainer
import kz.kezek.booking.di.appContainer
import kz.kezek.booking.util.UiState
import kz.kezek.booking.util.toUserMessage

/**
 * «Мои записи» клиента в реальном времени.
 * Вкладка 0 — предстоящие, вкладка 1 — история.
 * Заодно синхронизирует локальные напоминания с актуальными статусами.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MyBookingsViewModel(private val container: AppContainer) : ViewModel() {

    private val uid = container.authRepository.currentUid.orEmpty()
    private val retryTrigger = MutableStateFlow(0)

    private val _tab = MutableStateFlow(0)
    val tab: StateFlow<Int> = _tab.asStateFlow()

    private val source: Flow<UiState<List<Booking>>> = retryTrigger.flatMapLatest {
        container.bookingRepository.observeClientBookings(uid)
            .map<List<Booking>, UiState<List<Booking>>> { list ->
                syncReminders(list)
                UiState.Success(list)
            }
            .onStart { emit(UiState.Loading) }
            .catch { emit(UiState.Error(it.toUserMessage())) }
    }

    val state: StateFlow<UiState<List<Booking>>> = combine(source, _tab) { state, tab ->
        if (state is UiState.Success) UiState.Success(split(state.data, tab)) else state
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    fun selectTab(index: Int) {
        _tab.value = index
    }

    fun retry() {
        retryTrigger.value++
    }

    private fun split(list: List<Booking>, tab: Int): List<Booking> {
        val now = System.currentTimeMillis()
        val upcoming = list.filter { it.status.isActive && it.endAtMillis > now }
        return if (tab == 0) {
            upcoming.sortedBy { it.startAtMillis }
        } else {
            (list - upcoming.toSet()).sortedByDescending { it.startAtMillis }
        }
    }

    /** Ставит напоминания на активные будущие записи и снимает с отменённых. */
    private fun syncReminders(list: List<Booking>) {
        if (!container.settings.remindersEnabled) return
        val now = System.currentTimeMillis()
        list.forEach { booking ->
            if (booking.status.isActive && booking.startAtMillis > now) {
                container.reminderScheduler.schedule(booking, replaceExisting = false)
            } else {
                container.reminderScheduler.cancel(booking.id)
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { MyBookingsViewModel(appContainer()) }
        }
    }
}
