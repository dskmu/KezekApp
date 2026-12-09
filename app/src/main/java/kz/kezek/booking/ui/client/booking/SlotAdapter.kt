package kz.kezek.booking.ui.client.booking

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.color.MaterialColors
import kz.kezek.booking.R
import kz.kezek.booking.databinding.ItemSlotBinding
import kz.kezek.booking.util.DateTimeUtils

class SlotAdapter(
    private val onClick: (Int) -> Unit
) : ListAdapter<SlotUi, SlotAdapter.Holder>(Diff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
        Holder(ItemSlotBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(getItem(position))

    inner class Holder(private val binding: ItemSlotBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(slot: SlotUi) {
            val card = binding.root
            val context = card.context
            binding.tvTime.text = DateTimeUtils.formatMinutes(slot.startMin)
            if (slot.selected) {
                card.setCardBackgroundColor(ContextCompat.getColor(context, R.color.kz_primary))
                card.setStrokeColor(ContextCompat.getColor(context, R.color.kz_primary))
                binding.tvTime.setTextColor(ContextCompat.getColor(context, R.color.kz_on_primary))
            } else {
                card.setCardBackgroundColor(ContextCompat.getColor(context, R.color.kz_surface))
                card.setStrokeColor(ContextCompat.getColor(context, R.color.kz_outline_variant))
                binding.tvTime.setTextColor(
                    MaterialColors.getColor(card, com.google.android.material.R.attr.colorOnSurface)
                )
            }
            card.setOnClickListener { onClick(slot.startMin) }
        }
    }

    private object Diff : DiffUtil.ItemCallback<SlotUi>() {
        override fun areItemsTheSame(oldItem: SlotUi, newItem: SlotUi) = oldItem.startMin == newItem.startMin
        override fun areContentsTheSame(oldItem: SlotUi, newItem: SlotUi) = oldItem == newItem
    }
}
