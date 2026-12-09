package kz.kezek.booking.ui.master.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kz.kezek.booking.data.model.Booking
import kz.kezek.booking.di.AppContainer
import kz.kezek.booking.di.appContainer
import kz.kezek.booking.domain.MasterStats
import kz.kezek.booking.domain.StatsCalculator
import kz.kezek.booking.domain.StatsPeriod
import kz.kezek.booking.util.UiState
import kz.kezek.booking.util.uiStateOf
import java.time.LocalDate

/** Статистика: записи грузятся один раз, период переключается без запроса к базе. */
class MasterStatsViewModel(private val container: AppContainer) : ViewModel() {

    private val uid = container.authRepository.currentUid.orEmpty()
    private val bookings = MutableStateFlow<UiState<List<Booking>>>(UiState.Loading)

    private val _period = MutableStateFlow(StatsPeriod.WEEK)
    val period: StateFlow<StatsPeriod> = _period.asStateFlow()

    val state: StateFlow<UiState<MasterStats>> = combine(bookings, _period) { state, period ->
        when (state) {
            is UiState.Success -> UiState.Success(
                StatsCalculator.calculate(state.data, period, LocalDate.now(), System.currentTimeMillis())
            )
            is UiState.Error -> state
            UiState.Loading -> UiState.Loading
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, UiState.Loading)

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            bookings.value = UiState.Loading
            bookings.value = uiStateOf { container.bookingRepository.getMasterBookings(uid) }
        }
    }

    fun setPeriod(period: StatsPeriod) {
        _period.value = period
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { MasterStatsViewModel(appContainer()) }
        }
    }
}
