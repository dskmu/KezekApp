package kz.kezek.booking.ui.common

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import kz.kezek.booking.data.model.Review
import kz.kezek.booking.databinding.ItemReviewBinding
import kz.kezek.booking.util.DateTimeUtils
import kz.kezek.booking.util.Formatters
import java.time.Instant
import java.time.ZoneId

class ReviewAdapter : ListAdapter<Review, ReviewAdapter.Holder>(Diff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
        Holder(ItemReviewBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(getItem(position))

    class Holder(private val binding: ItemReviewBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(review: Review) {
            binding.tvAuthor.text = review.clientName
            binding.tvStars.text = Formatters.stars(review.rating)
            binding.tvText.text = review.text
            binding.tvText.isVisible = review.text.isNotBlank()
            val date = Instant.ofEpochMilli(review.createdAt).atZone(ZoneId.systemDefault()).toLocalDate()
            binding.tvDate.text = DateTimeUtils.dayMonth(date)
        }
    }

    private object Diff : DiffUtil.ItemCallback<Review>() {
        override fun areItemsTheSame(oldItem: Review, newItem: Review) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Review, newItem: Review) = oldItem == newItem
    }
}
