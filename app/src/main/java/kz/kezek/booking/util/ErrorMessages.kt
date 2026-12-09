package kz.kezek.booking.util

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FirebaseFirestoreException
import kz.kezek.booking.domain.AppException

/** Ищет в цепочке причин исключение нужного типа (транзакции Firestore могут его обернуть). */
inline fun <reified T : Throwable> Throwable.findCause(): T? {
    var current: Throwable? = this
    var depth = 0
    while (current != null && depth < 10) {
        if (current is T) return current
        current = current.cause
        depth++
    }
    return null
}

/** Переводит технические исключения в понятные пользователю сообщения. */
fun Throwable.toUserMessage(): String {
    findCause<AppException>()?.let { return it.message ?: "Ошибка" }
    return when (this) {
        is FirebaseAuthWeakPasswordException -> "Слишком простой пароль (минимум 6 символов)"
        is FirebaseAuthUserCollisionException -> "Этот email уже зарегистрирован"
        is FirebaseAuthInvalidUserException -> "Пользователь с таким email не найден"
        is FirebaseAuthInvalidCredentialsException -> "Неверный email или пароль"
        is FirebaseNetworkException -> "Нет подключения к интернету"
        is FirebaseFirestoreException -> when (code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED -> "Недостаточно прав. Проверьте правила Firestore"
            FirebaseFirestoreException.Code.UNAVAILABLE -> "Сервер недоступен. Проверьте интернет"
            FirebaseFirestoreException.Code.ABORTED -> "Данные изменились. Попробуйте ещё раз"
            else -> "Ошибка базы данных (${code.name})"
        }
        else -> message ?: "Неизвестная ошибка"
    }
}
