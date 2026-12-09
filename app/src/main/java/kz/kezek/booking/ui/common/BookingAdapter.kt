package kz.kezek.booking.ui.common

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import kz.kezek.booking.data.model.Booking
import kz.kezek.booking.data.model.BookingStatus
import kz.kezek.booking.databinding.ItemBookingBinding
import kz.kezek.booking.util.DateTimeUtils
import kz.kezek.booking.util.Formatters

/** Карточка записи. Клиент видит имя мастера, мастер — имя клиента. */
class BookingAdapter(
    private val forMaster: Boolean,
    private val onClick: (Booking) -> Unit
) : ListAdapter<Booking, BookingAdapter.Holder>(Diff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
        Holder(ItemBookingBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(getItem(position))

    inner class Holder(private val binding: ItemBookingBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(booking: Booking) {
            val date = runCatching { DateTimeUtils.parseKey(booking.date) }.getOrNull()
            binding.tvDay.text = date?.dayOfMonth?.toString() ?: "—"
            binding.tvMonth.text = date?.let { DateTimeUtils.monthShort(it) } ?: ""
            binding.tvTitle.text = booking.serviceTitle
            binding.tvSubtitle.text = if (forMaster) booking.clientName else booking.masterName
            binding.tvTime.text = DateTimeUtils.formatRange(booking.startMin, booking.endMin)
            binding.tvPrice.text = Formatters.price(booking.price)
            binding.tvStatus.applyStatus(booking.status)
            binding.root.alpha = if (booking.status == BookingStatus.CANCELLED) 0.6f else 1f
            binding.root.setOnClickListener { onClick(booking) }
        }
    }

    private object Diff : DiffUtil.ItemCallback<Booking>() {
        override fun areItemsTheSame(oldItem: Booking, newItem: Booking) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Booking, newItem: Booking) = oldItem == newItem
    }
}
