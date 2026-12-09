package kz.kezek.booking.ui.client.masterdetails

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kz.kezek.booking.data.model.MasterProfile
import kz.kezek.booking.data.model.Review
import kz.kezek.booking.data.model.Service
import kz.kezek.booking.di.AppContainer
import kz.kezek.booking.di.appContainer
import kz.kezek.booking.domain.AppException
import kz.kezek.booking.util.UiState
import kz.kezek.booking.util.uiStateOf

data class MasterDetails(
    val master: MasterProfile,
    val services: List<Service>,
    val reviews: List<Review>
)

class MasterDetailsViewModel(
    private val container: AppContainer,
    handle: SavedStateHandle
) : ViewModel() {

    /** Аргумент навигации masterId приходит через SavedStateHandle. */
    private val masterId: String = handle.get<String>("masterId").orEmpty()

    private val _state = MutableStateFlow<UiState<MasterDetails>>(UiState.Loading)
    val state: StateFlow<UiState<MasterDetails>> = _state.asStateFlow()

    init {
        load()
    }

    /** Профиль, услуги и отзывы загружаются параллельно (async). */
    fun load() {
        viewModelScope.launch {
            _state.value = UiState.Loading
            _state.value = uiStateOf {
                coroutineScope {
                    val master = async { container.masterRepository.getMaster(masterId) }
                    val services = async { container.serviceRepository.getServices(masterId) }
                    val reviews = async { container.reviewRepository.getReviews(masterId) }
                    MasterDetails(
                        master = master.await() ?: throw AppException("Мастер не найден"),
                        services = services.await().filter { it.active },
                        reviews = reviews.await()
                    )
                }
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { MasterDetailsViewModel(appContainer(), createSavedStateHandle()) }
        }
    }
}
