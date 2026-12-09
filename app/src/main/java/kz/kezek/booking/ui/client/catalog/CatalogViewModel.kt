package kz.kezek.booking.ui.client.catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kz.kezek.booking.data.model.Category
import kz.kezek.booking.data.model.MasterProfile
import kz.kezek.booking.di.AppContainer
import kz.kezek.booking.di.appContainer
import kz.kezek.booking.util.UiState
import kz.kezek.booking.util.uiStateOf

/**
 * Каталог мастеров. Список загружается один раз (и по свайпу вниз),
 * а поиск и фильтр по категории применяются к нему на лету через combine.
 */
class CatalogViewModel(private val container: AppContainer) : ViewModel() {

    private val allMasters = MutableStateFlow<UiState<List<MasterProfile>>>(UiState.Loading)
    private val query = MutableStateFlow("")
    private val _category = MutableStateFlow<Category?>(null)
    val category: StateFlow<Category?> = _category

    val state: StateFlow<UiState<List<MasterProfile>>> =
        combine(allMasters, query, _category) { masters, q, cat ->
            if (masters is UiState.Success) UiState.Success(filter(masters.data, q, cat)) else masters
        }.stateIn(viewModelScope, SharingStarted.Eagerly, UiState.Loading)

    val hasFilters: Boolean
        get() = query.value.isNotBlank() || _category.value != null

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            allMasters.value = UiState.Loading
            allMasters.value = uiStateOf {
                container.masterRepository.getActiveMasters()
                    .sortedWith(compareByDescending<MasterProfile> { it.rating }.thenBy { it.name })
            }
        }
    }

    fun setQuery(value: String) {
        query.value = value
    }

    fun setCategory(value: Category?) {
        _category.value = value
    }

    private fun filter(list: List<MasterProfile>, q: String, cat: Category?): List<MasterProfile> {
        val needle = q.trim().lowercase()
        return list.filter { master ->
            val matchesCategory = cat == null || master.category == cat
            val matchesQuery = needle.isEmpty() ||
                master.name.lowercase().contains(needle) ||
                master.address.lowercase().contains(needle) ||
                master.description.lowercase().contains(needle)
            matchesCategory && matchesQuery
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { CatalogViewModel(appContainer()) }
        }
    }
}
