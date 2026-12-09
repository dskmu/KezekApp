package kz.kezek.booking.ui.master.today

import android.os.Bundle
import android.view.View
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import kz.kezek.booking.R
import kz.kezek.booking.data.model.BookingStatus
import kz.kezek.booking.databinding.FragmentMasterTodayBinding
import kz.kezek.booking.ui.common.BookingAdapter
import kz.kezek.booking.ui.common.collectWhenStarted
import kz.kezek.booking.ui.common.hide
import kz.kezek.booking.ui.common.showEmpty
import kz.kezek.booking.ui.common.showError
import kz.kezek.booking.ui.common.showLoading
import kz.kezek.booking.util.DateTimeUtils
import kz.kezek.booking.util.Formatters
import kz.kezek.booking.util.UiState

class MasterTodayFragment : Fragment(R.layout.fragment_master_today) {

    private var _binding: FragmentMasterTodayBinding? = null
    private val binding get() = _binding!!

    private val viewModel: MasterTodayViewModel by viewModels { MasterTodayViewModel.Factory }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentMasterTodayBinding.bind(view)

        val adapter = BookingAdapter(forMaster = true) { booking ->
            findNavController().navigate(R.id.bookingDetailsFragment, bundleOf("bookingId" to booking.id))
        }
        binding.recycler.adapter = adapter
        binding.tvDate.text = DateTimeUtils.pretty(viewModel.today)
        binding.btnAddServices.setOnClickListener {
            findNavController().navigate(R.id.servicesFragment)
        }

        viewModel.checkServices()
        collectWhenStarted(viewModel.hasServices) { has ->
            binding.cardNoServices.isVisible = has == false
        }

        collectWhenStarted(viewModel.state) { state ->
            when (state) {
                is UiState.Loading -> {
                    binding.recycler.isVisible = false
                    binding.state.showLoading()
                }
                is UiState.Error -> {
                    binding.recycler.isVisible = false
                    binding.state.showError(state.message) { viewModel.retry() }
                }
                is UiState.Success -> {
                    val list = state.data
                    adapter.submitList(list)
                    binding.recycler.isVisible = list.isNotEmpty()
                    val expected = list.filter { it.status != BookingStatus.NO_SHOW }.sumOf { it.price }
                    binding.tvCount.text = list.size.toString()
                    binding.tvRevenue.text = Formatters.price(expected)
                    if (list.isEmpty()) {
                        binding.state.showEmpty(
                            getString(R.string.today_empty),
                            getString(R.string.today_empty_hint),
                            R.drawable.ic_today
                        )
                    } else {
                        binding.state.hide()
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
