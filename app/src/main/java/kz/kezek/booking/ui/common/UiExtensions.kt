package kz.kezek.booking.ui.common

import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.net.Uri
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kz.kezek.booking.R
import kz.kezek.booking.data.model.BookingStatus

/**
 * Безопасный сбор Flow во фрагменте: подписка активна только пока
 * экран виден (STARTED) и автоматически снимается при уничтожении View.
 */
fun <T> Fragment.collectWhenStarted(flow: Flow<T>, action: suspend (T) -> Unit) {
    viewLifecycleOwner.lifecycleScope.launch {
        viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            flow.collect { action(it) }
        }
    }
}

/** Snackbar над нижним меню, если оно видно. */
fun Fragment.showMessage(text: String) {
    val root = view ?: return
    val snackbar = Snackbar.make(root, text, Snackbar.LENGTH_LONG)
    activity?.findViewById<View>(R.id.bottomNav)?.let { nav ->
        if (nav.visibility == View.VISIBLE) snackbar.anchorView = nav
    }
    snackbar.show()
}

fun Fragment.setToolbarTitle(title: String) {
    (activity as? AppCompatActivity)?.supportActionBar?.title = title
}

fun View.hideKeyboard() {
    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
    imm.hideSoftInputFromWindow(windowToken, 0)
}

/** Текст из поля ввода Material. */
val TextInputLayout.value: String
    get() = editText?.text?.toString().orEmpty()

fun Fragment.dial(phone: String) {
    if (phone.isBlank()) return
    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + phone.filter { it.isDigit() || it == '+' }))
    runCatching { startActivity(intent) }
}

// ---------- Аватар с инициалами ----------

private val avatarColors = intArrayOf(
    0xFF0B6E69.toInt(), 0xFF3F51B5.toInt(), 0xFFD9822B.toInt(),
    0xFF7E57C2.toInt(), 0xFF2E7D32.toInt(), 0xFFC2185B.toInt()
)

fun initialsOf(name: String): String =
    name.trim().split(Regex("\\s+"))
        .filter { it.isNotEmpty() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifEmpty { "?" }

fun TextView.setAvatar(name: String) {
    text = initialsOf(name)
    backgroundTintList = ColorStateList.valueOf(avatarColors[Math.floorMod(name.hashCode(), avatarColors.size)])
}

// ---------- Плашка статуса записи ----------

fun statusColor(context: Context, status: BookingStatus): Int = ContextCompat.getColor(
    context,
    when (status) {
        BookingStatus.PENDING -> R.color.kz_status_pending
        BookingStatus.CONFIRMED -> R.color.kz_status_confirmed
        BookingStatus.COMPLETED -> R.color.kz_status_completed
        BookingStatus.NO_SHOW -> R.color.kz_status_no_show
        BookingStatus.CANCELLED -> R.color.kz_status_cancelled
    }
)

fun TextView.applyStatus(status: BookingStatus) {
    val color = statusColor(context, status)
    text = status.title
    setTextColor(color)
    backgroundTintList = ColorStateList.valueOf(ColorUtils.setAlphaComponent(color, 38))
}
