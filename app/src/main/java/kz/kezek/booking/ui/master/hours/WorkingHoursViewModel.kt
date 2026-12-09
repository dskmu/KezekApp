package kz.kezek.booking.ui.master.hours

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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kz.kezek.booking.data.model.WorkingDay
import kz.kezek.booking.di.AppContainer
import kz.kezek.booking.di.appContainer
import kz.kezek.booking.domain.AppException
import kz.kezek.booking.ui.master.services.EditEvent
import kz.kezek.booking.util.DateTimeUtils
import kz.kezek.booking.util.UiState
import kz.kezek.booking.util.toUserMessage
import kz.kezek.booking.util.uiStateOf
import java.time.LocalDate

/**
 * Рабочий график мастера. Изменения копятся в ViewModel
 * (переживают поворот экрана) и записываются в базу кнопкой «Сохранить».
 */
class WorkingHoursViewModel(private val container: AppContainer) : ViewModel() {

    private val uid = container.authRepository.currentUid.orEmpty()

    private val _loadState = MutableStateFlow<UiState<Unit>>(UiState.Loading)
    val loadState: StateFlow<UiState<Unit>> = _loadState.asStateFlow()

    private val _week = MutableStateFlow<Map<Int, WorkingDay>>(emptyMap())
    val week: StateFlow<Map<Int, WorkingDay>> = _week.asStateFlow()

    private val _daysOff = MutableStateFlow<List<String>>(emptyList())
    val daysOff: StateFlow<List<String>> = _daysOff.asStateFlow()

    private val _saving = MutableStateFlow(false)
    val saving: StateFlow<Boolean> = _saving.asStateFlow()

    private val _events = Channel<EditEvent>(Channel.BUFFERED)
    val events: Flow<EditEvent> = _events.receiveAsFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _loadState.value = UiState.Loading
            _loadState.value = uiStateOf {
                val master = container.masterRepository.getMaster(uid)
                    ?: throw AppException("Сначала заполните профиль мастера")
                _week.value = master.workingHours
                val today = DateTimeUtils.dateKey(LocalDate.now())
                // Прошедшие выходные больше не нужны — не показываем их.
                _daysOff.value = master.daysOff.filter { it >= today }.sorted()
            }
        }
    }

    fun setEnabled(day: Int, enabled: Boolean) = updateDay(day) { it.copy(enabled = enabled) }

    fun setStart(day: Int, minutes: Int) = updateDay(day) { it.copy(startMin = minutes) }

    fun setEnd(day: Int, minutes: Int) = updateDay(day) { it.copy(endMin = minutes) }

    private fun updateDay(day: Int, change: (WorkingDay) -> WorkingDay) {
        _week.update { week ->
            val current = week[day] ?: WorkingDay(false, 9 * 60, 18 * 60)
            week + (day to change(current))
        }
    }

    fun addDayOff(date: LocalDate) {
        val key = DateTimeUtils.dateKey(date)
        _daysOff.update { (it + key).distinct().sorted() }
    }

    fun removeDayOff(key: String) {
        _daysOff.update { it - key }
    }

    fun save() {
        val invalid = _week.value.entries
            .sortedBy { it.key }
            .firstOrNull { (_, wd) -> wd.enabled && wd.endMin - wd.startMin < 30 }
        if (invalid != null) {
            _events.trySend(
                EditEvent.Message(
                    "${DateTimeUtils.weekdayFull(invalid.key)}: окончание должно быть позже начала минимум на 30 минут"
                )
            )
            return
        }
        if (_saving.value) return

        viewModelScope.launch {
            _saving.value = true
            try {
                container.masterRepository.saveSchedule(uid, _week.value, _daysOff.value)
                _events.send(EditEvent.Done("График сохранён"))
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
            initializer { WorkingHoursViewModel(appContainer()) }
        }
    }
}
