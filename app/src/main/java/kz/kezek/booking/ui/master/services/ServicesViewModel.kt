package kz.kezek.booking.ui.master.services

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kz.kezek.booking.data.model.Service
import kz.kezek.booking.di.AppContainer
import kz.kezek.booking.di.appContainer
import kz.kezek.booking.util.UiState
import kz.kezek.booking.util.toUserMessage

@OptIn(ExperimentalCoroutinesApi::class)
class ServicesViewModel(container: AppContainer) : ViewModel() {

    private val uid = container.authRepository.currentUid.orEmpty()
    private val retryTrigger = MutableStateFlow(0)

    val state: StateFlow<UiState<List<Service>>> = retryTrigger.flatMapLatest {
        container.serviceRepository.observeServices(uid)
            .map<List<Service>, UiState<List<Service>>> { UiState.Success(it) }
            .onStart { emit(UiState.Loading) }
            .catch { emit(UiState.Error(it.toUserMessage())) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    fun retry() {
        retryTrigger.value++
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { ServicesViewModel(appContainer()) }
        }
    }
}
