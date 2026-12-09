package kz.kezek.booking.ui.client.booking

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kz.kezek.booking.data.model.Booking
import kz.kezek.booking.data.model.MasterProfile
import kz.kezek.booking.data.model.Service
import kz.kezek.booking.di.AppContainer
import kz.kezek.booking.di.appContainer
import kz.kezek.booking.domain.AppException
import kz.kezek.booking.domain.SlotCalculator
import kz.kezek.booking.domain.SlotTakenException
import kz.kezek.booking.ui.common.DateUi
import kz.kezek.booking.util.DateTimeUtils
import kz.kezek.booking.util.UiState
import kz.kezek.booking.util.findCause
import kz.kezek.booking.util.toUserMessage
import kz.kezek.booking.util.uiStateOf
import java.time.LocalDate
import java.time.LocalDateTime

data class BookingHeader(val master: MasterProfile, val service: Service)
data class SlotUi(val startMin: Int, val selected: Boolean)

sealed interface BookingEvent {
    data class Message(val text: String) : BookingEvent
    data class Booked(val booking: Booking) : BookingEvent
}

/**
 * Экран записи: дата → свободный слот → подтверждение.
 * Свободные слоты пересчитываются при каждой смене даты
 * по актуальной занятости из daySchedules.
 */
class BookingViewModel(
    private val container: AppContainer,
    handle: SavedStateHandle
) : ViewModel() {

    private val masterId: String = handle.get<String>("masterId").orEmpty()
    private val serviceId: String = handle.get<String>("serviceId").orEmpty()

    private val _header = MutableStateFlow<UiState<BookingHeader>>(UiState.Loading)
    val header: StateFlow<UiState<BookingHeader>> = _header.asStateFlow()

    private val selectedDate = MutableStateFlow<LocalDate?>(null)
    private val selectedSlot = MutableStateFlow<Int?>(null)
    private val rawSlots = MutableStateFlow<UiState<List<Int>>>(UiState.Loading)

    private val _isBooking = MutableStateFlow(false)
    val isBooking: StateFlow<Boolean> = _isBooking.asStateFlow()

    private val _events = Channel<BookingEvent>(Channel.BUFFERED)
    val events: Flow<BookingEvent> = _events.receiveAsFlow()

    private var slotsJob: Job? = null

    val dates: StateFlow<List<DateUi>> = combine(_header, selectedDate) { header, selected ->
        val master = (header as? UiState.Success)?.data?.master ?: return@combine emptyList<DateUi>()
        horizon().map { date ->
            DateUi(date = date, enabled = SlotCalculator.isWorkingDate(master, date), selected = date == selected)
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val slots: StateFlow<UiState<List<SlotUi>>> = combine(rawSlots, selectedSlot) { state, selected ->
        when (state) {
            is UiState.Success -> UiState.Success(state.data.map { SlotUi(it, it == selected) })
            is UiState.Error -> state
            UiState.Loading -> UiState.Loading
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, UiState.Loading)

    /** Выбранные дата и время (null, пока время не выбрано). */
    val selection: StateFlow<Pair<LocalDate, Int>?> = combine(selectedDate, selectedSlot) { date, slot ->
        if (date != null && slot != null) date to slot else null
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    init {
        loadHeader()
    }

    private fun horizon(): List<LocalDate> {
        val today = LocalDate.now()
        return (0 until SlotCalculator.BOOKING_HORIZON_DAYS).map { today.plusDays(it.toLong()) }
    }

    fun loadHeader() {
        viewModelScope.launch {
            _header.value = UiState.Loading
            val result = uiStateOf {
                val master = container.masterRepository.getMaster(masterId)
                    ?: throw AppException("Мастер не найден")
                val service = container.serviceRepository.getService(masterId, serviceId)
                    ?: throw AppException("Услуга не найдена")
                if (!service.active) throw AppException("Услуга временно недоступна")
                BookingHeader(master, service)
            }
            _header.value = result
            if (result is UiState.Success) {
                val firstWorking = selectedDate.value
                    ?: horizon().firstOrNull { SlotCalculator.isWorkingDate(result.data.master, it) }
                if (firstWorking != null) {
                    selectedDate.value = firstWorking
                    loadSlots()
                } else {
                    rawSlots.value = UiState.Success(emptyList())
                }
            }
        }
    }

    fun selectDate(date: LocalDate) {
        if (selectedDate.value == date) return
        selectedDate.value = date
        selectedSlot.value = null
        loadSlots()
    }

    fun selectSlot(startMin: Int) {
        selectedSlot.value = startMin
    }

    fun loadSlots() {
        val header = (_header.value as? UiState.Success)?.data ?: return
        val date = selectedDate.value ?: return
        slotsJob?.cancel()
        slotsJob = viewModelScope.launch {
            rawSlots.value = UiState.Loading
            rawSlots.value = uiStateOf {
                val busy = container.bookingRepository.getBusyIntervals(header.master.id, DateTimeUtils.dateKey(date))
                SlotCalculator.availableSlots(header.master, date, header.service.durationMin, busy, LocalDateTime.now())
            }
        }
    }

    fun book() {
        val header = (_header.value as? UiState.Success)?.data ?: return
        val (date, start) = selection.value ?: return
        if (_isBooking.value) return

        viewModelScope.launch {
            _isBooking.value = true
            try {
                val uid = container.authRepository.requireUid()
                val client = container.userRepository.getUser(uid) ?: throw AppException("Профиль не найден")
                val booking = container.bookingRepository.createBooking(client, header.master, header.service, date, start)
                if (container.settings.remindersEnabled) container.reminderScheduler.schedule(booking)
                _events.send(BookingEvent.Booked(booking))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.send(BookingEvent.Message(e.toUserMessage()))
                if (e.findCause<SlotTakenException>() != null) {
                    selectedSlot.value = null
                    loadSlots()
                }
            } finally {
                _isBooking.value = false
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { BookingViewModel(appContainer(), createSavedStateHandle()) }
        }
    }
}
