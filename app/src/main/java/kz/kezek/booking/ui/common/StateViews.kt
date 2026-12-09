package kz.kezek.booking.ui.common

import androidx.annotation.DrawableRes
import androidx.core.view.isVisible
import kz.kezek.booking.R
import kz.kezek.booking.databinding.LayoutStateBinding

/*
 * Общий блок состояний (layout_state.xml): загрузка, пусто, ошибка.
 * Подключается через <include> на каждом экране со списком или загрузкой,
 * поэтому состояния выглядят одинаково во всём приложении.
 */

fun LayoutStateBinding.showLoading() {
    root.isVisible = true
    progress.isVisible = true
    messageBox.isVisible = false
}

fun LayoutStateBinding.hide() {
    root.isVisible = false
}

fun LayoutStateBinding.showEmpty(
    title: String,
    subtitle: String? = null,
    @DrawableRes icon: Int = R.drawable.ic_inbox
) {
    root.isVisible = true
    progress.isVisible = false
    messageBox.isVisible = true
    messageIcon.setImageResource(icon)
    messageTitle.text = title
    messageSubtitle.text = subtitle.orEmpty()
    messageSubtitle.isVisible = !subtitle.isNullOrBlank()
    retryButton.isVisible = false
}

fun LayoutStateBinding.showError(message: String, onRetry: (() -> Unit)?) {
    root.isVisible = true
    progress.isVisible = false
    messageBox.isVisible = true
    messageIcon.setImageResource(R.drawable.ic_cloud_off)
    messageTitle.setText(R.string.state_error_title)
    messageSubtitle.text = message
    messageSubtitle.isVisible = true
    retryButton.isVisible = onRetry != null
    retryButton.setOnClickListener { onRetry?.invoke() }
}
