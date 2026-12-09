package kz.kezek.booking.ui.master.schedule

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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kz.kezek.booking.data.model.Booking
import kz.kezek.booking.data.model.BookingStatus
import kz.kezek.booking.data.model.MasterProfile
import kz.kezek.booking.di.AppContainer
import kz.kezek.booking.di.appContainer
import kz.kezek.booking.domain.SlotCalculator
import kz.kezek.booking.ui.common.DateUi
import kz.kezek.booking.util.DateTimeUtils
import kz.kezek.booking.util.UiState
import kz.kezek.booking.util.toUserMessage
import java.time.LocalDate

/** Расписание мастера: лента дат (неделя назад + 2 недели вперёд) и записи выбранного дня. */
@OptIn(ExperimentalCoroutinesApi::class)
class MasterScheduleViewModel(private val container: AppContainer) : ViewModel() {

    private val uid = container.authRepository.currentUid.orEmpty()
    private val today = LocalDate.now()
    val allDates: List<LocalDate> = (-PAST_DAYS until SlotCalculator.BOOKING_HORIZON_DAYS)
        .map { today.plusDays(it.toLong()) }
    val todayIndex: Int = PAST_DAYS

    private val _selectedDate = MutableStateFlow(today)
    val selectedDate: StateFlow<LocalDate> = _selectedDate.asStateFlow()

    private val master = MutableStateFlow<MasterProfile?>(null)
    private val retryTrigger = MutableStateFlow(0)

    val dates: StateFlow<List<DateUi>> = combine(_selectedDate, master) { selected, profile ->
        allDates.map { date ->
            DateUi(
                date = date,
                enabled = true,
                selected = date == selected,
                dimmed = profile != null && !SlotCalculator.isWorkingDate(profile, date)
            )
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val bookings: StateFlow<UiState<List<Booking>>> = combine(_selectedDate, retryTrigger) { date, _ -> date }
        .flatMapLatest { date ->
            container.bookingRepository.observeMasterBookings(uid, DateTimeUtils.dateKey(date))
                .map<List<Booking>, UiState<List<Booking>>> { list ->
                    // Отменённые — в конце списка.
                    UiState.Success(list.sortedWith(compareBy<Booking>({ it.status == BookingStatus.CANCELLED }, { it.startMin })))
                }
                .onStart { emit(UiState.Loading) }
                .catch { emit(UiState.Error(it.toUserMessage())) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    init {
        viewModelScope.launch {
            master.value = try {
                container.masterRepository.getMaster(uid)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
        }
    }

    fun selectDate(date: LocalDate) {
        _selectedDate.value = date
    }

    fun retry() {
        retryTrigger.value++
    }

    companion object {
        private const val PAST_DAYS = 7

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { MasterScheduleViewModel(appContainer()) }
        }
    }
}
