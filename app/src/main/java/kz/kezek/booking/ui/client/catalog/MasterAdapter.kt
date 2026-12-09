package kz.kezek.booking.ui.client.catalog

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import kz.kezek.booking.R
import kz.kezek.booking.data.model.MasterProfile
import kz.kezek.booking.databinding.ItemMasterBinding
import kz.kezek.booking.ui.common.setAvatar
import kz.kezek.booking.util.Formatters

/** ListAdapter сам вычисляет разницу списков (DiffUtil) и анимирует изменения. */
class MasterAdapter(
    private val onClick: (MasterProfile) -> Unit
) : ListAdapter<MasterProfile, MasterAdapter.Holder>(Diff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
        Holder(ItemMasterBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(getItem(position))

    inner class Holder(private val binding: ItemMasterBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(master: MasterProfile) {
            val context = binding.root.context
            binding.tvAvatar.setAvatar(master.name)
            binding.tvName.text = master.name
            binding.tvCategory.text = master.category.title
            binding.tvAddress.text = master.address
            binding.tvRating.text = if (master.ratingCount == 0L) {
                context.getString(R.string.rating_new)
            } else {
                context.getString(
                    R.string.rating_format,
                    Formatters.rating(master.rating),
                    master.ratingCount.toInt()
                )
            }
            binding.root.setOnClickListener { onClick(master) }
        }
    }

    private object Diff : DiffUtil.ItemCallback<MasterProfile>() {
        override fun areItemsTheSame(oldItem: MasterProfile, newItem: MasterProfile) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: MasterProfile, newItem: MasterProfile) = oldItem == newItem
    }
}
