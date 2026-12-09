package kz.kezek.booking.ui.common

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.color.MaterialColors
import kz.kezek.booking.R
import kz.kezek.booking.databinding.ItemDateBinding
import kz.kezek.booking.util.DateTimeUtils
import java.time.LocalDate

/**
 * Элемент горизонтальной ленты дат.
 * enabled = на эту дату можно нажать; dimmed = нерабочий день (бледнее).
 */
data class DateUi(
    val date: LocalDate,
    val enabled: Boolean,
    val selected: Boolean,
    val dimmed: Boolean = false
)

class DateAdapter(
    private val onClick: (LocalDate) -> Unit
) : ListAdapter<DateUi, DateAdapter.Holder>(Diff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
        Holder(ItemDateBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(getItem(position))

    inner class Holder(private val binding: ItemDateBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: DateUi) {
            val card = binding.root
            val context = card.context
            binding.tvWeekday.text = DateTimeUtils.weekdayShort(item.date.dayOfWeek.value)
            binding.tvDay.text = item.date.dayOfMonth.toString()
            binding.tvMonth.text = DateTimeUtils.monthShort(item.date)

            val textColor = if (item.selected) {
                ContextCompat.getColor(context, R.color.kz_on_primary)
            } else {
                MaterialColors.getColor(card, com.google.android.material.R.attr.colorOnSurface)
            }
            card.setCardBackgroundColor(
                if (item.selected) ContextCompat.getColor(context, R.color.kz_primary)
                else ContextCompat.getColor(context, R.color.kz_surface)
            )
            card.setStrokeColor(
                if (item.selected) ContextCompat.getColor(context, R.color.kz_primary)
                else ContextCompat.getColor(context, R.color.kz_outline_variant)
            )
            binding.tvWeekday.setTextColor(textColor)
            binding.tvDay.setTextColor(textColor)
            binding.tvMonth.setTextColor(textColor)

            card.alpha = when {
                !item.enabled -> 0.35f
                item.dimmed && !item.selected -> 0.55f
                else -> 1f
            }
            card.isEnabled = item.enabled
            card.setOnClickListener { if (item.enabled) onClick(item.date) }
        }
    }

    private object Diff : DiffUtil.ItemCallback<DateUi>() {
        override fun areItemsTheSame(oldItem: DateUi, newItem: DateUi) = oldItem.date == newItem.date
        override fun areContentsTheSame(oldItem: DateUi, newItem: DateUi) = oldItem == newItem
    }
}
