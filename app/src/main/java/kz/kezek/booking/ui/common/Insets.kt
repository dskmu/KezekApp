package kz.kezek.booking.ui.common

import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import kotlin.math.max

/**
 * Начиная с Android 15 приложение рисуется под системными панелями (edge-to-edge).
 * Добавляем отступы, чтобы контент не уходил под строку состояния,
 * панель навигации и клавиатуру.
 */
fun View.applySystemBarsPadding() {
    ViewCompat.setOnApplyWindowInsetsListener(this) { view, insets ->
        val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
        val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
        view.setPadding(bars.left, bars.top, bars.right, max(bars.bottom, ime.bottom))
        insets
    }
}
