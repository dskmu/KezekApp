package kz.kezek.booking.domain

/** Ошибка бизнес-логики с понятным пользователю текстом. */
open class AppException(message: String) : Exception(message)

/** Выбранное время успели занять, пока клиент оформлял запись. */
class SlotTakenException : AppException("Это время только что заняли. Выберите другое.")
