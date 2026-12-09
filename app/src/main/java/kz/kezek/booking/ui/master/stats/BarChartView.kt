package kz.kezek.booking.ui.master.stats

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.util.TypedValue
import android.view.View
import androidx.core.graphics.ColorUtils
import com.google.android.material.color.MaterialColors

/**
 * Собственный View столбчатой диаграммы, нарисованный на Canvas.
 * Сторонняя библиотека графиков не нужна: столбцов всего 7.
 *
 * onDraw: для каждого дня рисуем «дорожку» (фон столбца), сам столбец
 * пропорционально максимуму, подпись дня снизу и значение сверху.
 */
class BarChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private var values: List<Long> = emptyList()
    private var labels: List<String> = emptyList()

    private val primary = MaterialColors.getColor(this, androidx.appcompat.R.attr.colorPrimary)
    private val onSurfaceVariant = MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnSurfaceVariant)

    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = primary }
    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ColorUtils.setAlphaComponent(primary, 28)
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = onSurfaceVariant
        textSize = sp(12f)
        textAlign = Paint.Align.CENTER
    }
    private val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = primary
        textSize = sp(11f)
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }
    private val rect = RectF()

    fun setData(values: List<Long>, labels: List<String>) {
        this.values = values
        this.labels = labels
        contentDescription = labels.zip(values).joinToString { (label, value) -> "$label: $value" }
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (values.isEmpty()) return

        val labelArea = dp(24f)
        val valueArea = dp(18f)
        val chartTop = paddingTop + valueArea
        val chartBottom = height - paddingBottom - labelArea
        val chartHeight = (chartBottom - chartTop).coerceAtLeast(1f)
        val slot = (width - paddingLeft - paddingRight).toFloat() / values.size
        val barWidth = slot * 0.5f
        val radius = barWidth / 2f
        val max = (values.maxOrNull() ?: 0L).coerceAtLeast(1L).toFloat()

        values.forEachIndexed { index, value ->
            val centerX = paddingLeft + slot * (index + 0.5f)
            val left = centerX - barWidth / 2f
            val right = centerX + barWidth / 2f

            rect.set(left, chartTop, right, chartBottom)
            canvas.drawRoundRect(rect, radius, radius, trackPaint)

            if (value > 0) {
                val barTop = chartBottom - chartHeight * (value / max)
                rect.set(left, barTop, right, chartBottom)
                canvas.drawRoundRect(rect, radius, radius, barPaint)
                canvas.drawText(compact(value), centerX, barTop - dp(4f), valuePaint)
            }
            labels.getOrNull(index)?.let {
                canvas.drawText(it, centerX, height - paddingBottom - dp(6f), labelPaint)
            }
        }
    }

    private fun compact(value: Long): String = when {
        value >= 1_000_000 -> "${value / 1_000_000}м"
        value >= 1_000 -> "${value / 1_000}к"
        else -> value.toString()
    }

    private fun dp(value: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, resources.displayMetrics)

    private fun sp(value: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, value, resources.displayMetrics)
}
