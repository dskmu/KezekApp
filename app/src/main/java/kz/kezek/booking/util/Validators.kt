package kz.kezek.booking.util

import android.util.Patterns

/** Проверка ввода. Возвращает текст ошибки или null, если всё верно. */
object Validators {

    fun name(value: String): String? =
        if (value.trim().length < 2) "Введите имя (минимум 2 символа)" else null

    fun email(value: String): String? =
        if (!Patterns.EMAIL_ADDRESS.matcher(value.trim()).matches()) "Некорректный email" else null

    fun password(value: String): String? =
        if (value.length < 6) "Минимум 6 символов" else null

    /** Казахстанский номер: 11 цифр, начинается с 7 или 8. */
    fun phone(value: String): String? {
        val digits = value.filter { it.isDigit() }
        val ok = digits.length == 11 && (digits.startsWith("7") || digits.startsWith("8"))
        return if (ok) null else "Формат: +7 7XX XXX XX XX"
    }

    fun required(value: String, field: String): String? =
        if (value.isBlank()) "Заполните поле «$field»" else null

    fun price(value: String): String? {
        val number = value.trim().toLongOrNull()
        return when {
            number == null -> "Введите цену числом"
            number <= 0 -> "Цена должна быть больше нуля"
            number > 10_000_000 -> "Слишком большая цена"
            else -> null
        }
    }
}
