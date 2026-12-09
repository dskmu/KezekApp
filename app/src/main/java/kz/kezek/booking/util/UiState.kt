package kz.kezek.booking.util

import kotlinx.coroutines.CancellationException

/**
 * Единое состояние экрана: загрузка, данные или ошибка.
 * Пустое состояние определяет фрагмент: Success с пустым списком.
 */
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

/** Выполняет запрос и заворачивает результат в UiState. Отмену корутины не глотает. */
suspend fun <T> uiStateOf(block: suspend () -> T): UiState<T> = try {
    UiState.Success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    UiState.Error(e.toUserMessage())
}
