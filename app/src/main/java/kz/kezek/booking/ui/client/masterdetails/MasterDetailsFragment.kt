package kz.kezek.booking.ui.client.masterdetails

import android.os.Bundle
import android.view.View
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import kz.kezek.booking.R
import kz.kezek.booking.data.model.MasterProfile
import kz.kezek.booking.databinding.FragmentMasterDetailsBinding
import kz.kezek.booking.ui.common.ReviewAdapter
import kz.kezek.booking.ui.common.ServiceAdapter
import kz.kezek.booking.ui.common.collectWhenStarted
import kz.kezek.booking.ui.common.dial
import kz.kezek.booking.ui.common.hide
import kz.kezek.booking.ui.common.setAvatar
import kz.kezek.booking.ui.common.setToolbarTitle
import kz.kezek.booking.ui.common.showError
import kz.kezek.booking.ui.common.showLoading
import kz.kezek.booking.util.DateTimeUtils
import kz.kezek.booking.util.Formatters
import kz.kezek.booking.util.UiState

class MasterDetailsFragment : Fragment(R.layout.fragment_master_details) {

    private var _binding: FragmentMasterDetailsBinding? = null
    private val binding get() = _binding!!

    private val viewModel: MasterDetailsViewModel by viewModels { MasterDetailsViewModel.Factory }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentMasterDetailsBinding.bind(view)

        val serviceAdapter = ServiceAdapter(forMaster = false) { service ->
            findNavController().navigate(
                R.id.bookingFragment,
                bundleOf("masterId" to service.masterId, "serviceId" to service.id)
            )
        }
        val reviewAdapter = ReviewAdapter()
        binding.rvServices.adapter = serviceAdapter
        binding.rvReviews.adapter = reviewAdapter

        collectWhenStarted(viewModel.state) { state ->
            when (state) {
                is UiState.Loading -> {
                    binding.content.isVisible = false
                    binding.state.showLoading()
                }
                is UiState.Error -> {
                    binding.content.isVisible = false
                    binding.state.showError(state.message) { viewModel.load() }
                }
                is UiState.Success -> {
                    binding.state.hide()
                    binding.content.isVisible = true
                    val details = state.data
                    renderMaster(details.master)
                    serviceAdapter.submitList(details.services)
                    binding.tvNoServices.isVisible = details.services.isEmpty()
                    reviewAdapter.submitList(details.reviews)
                    binding.tvNoReviews.isVisible = details.reviews.isEmpty()
                }
            }
        }
    }

    private fun renderMaster(master: MasterProfile) {
        setToolbarTitle(master.name)
        binding.tvAvatar.setAvatar(master.name)
        binding.tvName.text = master.name
        binding.tvCategory.text = master.category.title
        binding.tvRating.text = if (master.ratingCount == 0L) {
            getString(R.string.rating_new)
        } else {
            getString(R.string.rating_format, Formatters.rating(master.rating), master.ratingCount.toInt())
        }
        binding.tvAddress.text = master.address
        binding.tvPhone.text = master.phone
        binding.btnCall.setOnClickListener { dial(master.phone) }
        binding.tvDescription.text = master.description
        binding.tvDescription.isVisible = master.description.isNotBlank()
        binding.tvHours.text = (1..7).joinToString("\n") { day ->
            val wd = master.workingHours[day]
            val time = if (wd != null && wd.enabled) DateTimeUtils.formatRange(wd.startMin, wd.endMin)
            else getString(R.string.day_off)
            "${DateTimeUtils.weekdayShort(day)}   $time"
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
