package kz.kezek.booking.ui.master.schedule

import android.os.Bundle
import android.view.View
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import kz.kezek.booking.R
import kz.kezek.booking.databinding.FragmentMasterScheduleBinding
import kz.kezek.booking.ui.common.BookingAdapter
import kz.kezek.booking.ui.common.DateAdapter
import kz.kezek.booking.ui.common.collectWhenStarted
import kz.kezek.booking.ui.common.hide
import kz.kezek.booking.ui.common.showEmpty
import kz.kezek.booking.ui.common.showError
import kz.kezek.booking.ui.common.showLoading
import kz.kezek.booking.util.DateTimeUtils
import kz.kezek.booking.util.UiState

class MasterScheduleFragment : Fragment(R.layout.fragment_master_schedule) {

    private var _binding: FragmentMasterScheduleBinding? = null
    private val binding get() = _binding!!

    private val viewModel: MasterScheduleViewModel by viewModels { MasterScheduleViewModel.Factory }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentMasterScheduleBinding.bind(view)

        val dateAdapter = DateAdapter { viewModel.selectDate(it) }
        binding.rvDates.adapter = dateAdapter
        val bookingAdapter = BookingAdapter(forMaster = true) { booking ->
            findNavController().navigate(R.id.bookingDetailsFragment, bundleOf("bookingId" to booking.id))
        }
        binding.recycler.adapter = bookingAdapter

        if (savedInstanceState == null) {
            // Прокручиваем ленту так, чтобы «сегодня» было видно сразу.
            (binding.rvDates.layoutManager as? LinearLayoutManager)
                ?.scrollToPositionWithOffset((viewModel.todayIndex - 1).coerceAtLeast(0), 0)
        }

        collectWhenStarted(viewModel.dates) { dateAdapter.submitList(it) }
        collectWhenStarted(viewModel.selectedDate) { date ->
            binding.tvSelectedDate.text = DateTimeUtils.pretty(date)
        }
        collectWhenStarted(viewModel.bookings) { state ->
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
                    bookingAdapter.submitList(state.data)
                    binding.recycler.isVisible = state.data.isNotEmpty()
                    if (state.data.isEmpty()) {
                        binding.state.showEmpty(getString(R.string.schedule_empty), null, R.drawable.ic_event)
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
