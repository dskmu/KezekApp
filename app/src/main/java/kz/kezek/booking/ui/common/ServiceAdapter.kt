package kz.kezek.booking.ui.common

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import kz.kezek.booking.data.model.Service
import kz.kezek.booking.databinding.ItemServiceBinding
import kz.kezek.booking.util.DateTimeUtils
import kz.kezek.booking.util.Formatters

/**
 * Список услуг. Один адаптер для двух экранов:
 * клиент видит кнопку «Записаться», мастер — пометку «скрыта» и переход к редактированию.
 */
class ServiceAdapter(
    private val forMaster: Boolean,
    private val onClick: (Service) -> Unit
) : ListAdapter<Service, ServiceAdapter.Holder>(Diff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
        Holder(ItemServiceBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(getItem(position))

    inner class Holder(private val binding: ItemServiceBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(service: Service) {
            binding.tvTitle.text = service.title
            binding.tvMeta.text = "${DateTimeUtils.formatDuration(service.durationMin)} · ${Formatters.price(service.price)}"
            binding.btnBook.isVisible = !forMaster
            binding.ivChevron.isVisible = forMaster
            binding.tvHidden.isVisible = forMaster && !service.active
            binding.root.alpha = if (forMaster && !service.active) 0.6f else 1f
            binding.btnBook.setOnClickListener { onClick(service) }
            binding.root.setOnClickListener { onClick(service) }
        }
    }

    private object Diff : DiffUtil.ItemCallback<Service>() {
        override fun areItemsTheSame(oldItem: Service, newItem: Service) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Service, newItem: Service) = oldItem == newItem
    }
}
