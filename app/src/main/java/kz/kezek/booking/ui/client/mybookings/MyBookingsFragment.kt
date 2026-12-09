package kz.kezek.booking.ui.client.mybookings

import android.os.Bundle
import android.view.View
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.google.android.material.tabs.TabLayout
import kz.kezek.booking.R
import kz.kezek.booking.databinding.FragmentMyBookingsBinding
import kz.kezek.booking.ui.common.BookingAdapter
import kz.kezek.booking.ui.common.collectWhenStarted
import kz.kezek.booking.ui.common.hide
import kz.kezek.booking.ui.common.showEmpty
import kz.kezek.booking.ui.common.showError
import kz.kezek.booking.ui.common.showLoading
import kz.kezek.booking.util.UiState

class MyBookingsFragment : Fragment(R.layout.fragment_my_bookings) {

    private var _binding: FragmentMyBookingsBinding? = null
    private val binding get() = _binding!!

    private val viewModel: MyBookingsViewModel by viewModels { MyBookingsViewModel.Factory }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentMyBookingsBinding.bind(view)

        val adapter = BookingAdapter(forMaster = false) { booking ->
            findNavController().navigate(R.id.bookingDetailsFragment, bundleOf("bookingId" to booking.id))
        }
        binding.recycler.adapter = adapter

        binding.tabs.getTabAt(viewModel.tab.value)?.select()
        binding.tabs.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) = viewModel.selectTab(tab.position)
            override fun onTabUnselected(tab: TabLayout.Tab) = Unit
            override fun onTabReselected(tab: TabLayout.Tab) = Unit
        })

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
                    adapter.submitList(state.data)
                    binding.recycler.isVisible = state.data.isNotEmpty()
                    when {
                        state.data.isNotEmpty() -> binding.state.hide()
                        viewModel.tab.value == 0 -> binding.state.showEmpty(
                            getString(R.string.my_bookings_empty),
                            getString(R.string.my_bookings_empty_hint),
                            R.drawable.ic_event
                        )
                        else -> binding.state.showEmpty(getString(R.string.history_empty))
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
