package kz.kezek.booking.ui.client.booking

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.NavOptions
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.GridLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kz.kezek.booking.R
import kz.kezek.booking.data.model.Booking
import kz.kezek.booking.databinding.FragmentBookingBinding
import kz.kezek.booking.ui.common.DateAdapter
import kz.kezek.booking.ui.common.collectWhenStarted
import kz.kezek.booking.ui.common.hide
import kz.kezek.booking.ui.common.showEmpty
import kz.kezek.booking.ui.common.showError
import kz.kezek.booking.ui.common.showLoading
import kz.kezek.booking.ui.common.showMessage
import kz.kezek.booking.util.DateTimeUtils
import kz.kezek.booking.util.Formatters
import kz.kezek.booking.util.UiState

class BookingFragment : Fragment(R.layout.fragment_booking) {

    private var _binding: FragmentBookingBinding? = null
    private val binding get() = _binding!!

    private val viewModel: BookingViewModel by viewModels { BookingViewModel.Factory }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentBookingBinding.bind(view)

        val dateAdapter = DateAdapter { viewModel.selectDate(it) }
        val slotAdapter = SlotAdapter { viewModel.selectSlot(it) }
        binding.rvDates.adapter = dateAdapter
        binding.rvSlots.layoutManager = GridLayoutManager(requireContext(), 4)
        binding.rvSlots.adapter = slotAdapter

        binding.btnBook.setOnClickListener { confirm() }

        collectWhenStarted(viewModel.header) { state ->
            when (state) {
                is UiState.Loading -> {
                    binding.content.isVisible = false
                    binding.stateScreen.showLoading()
                }
                is UiState.Error -> {
                    binding.content.isVisible = false
                    binding.stateScreen.showError(state.message) { viewModel.loadHeader() }
                }
                is UiState.Success -> {
                    binding.stateScreen.hide()
                    binding.content.isVisible = true
                    val (master, service) = state.data
                    binding.tvService.text = service.title
                    binding.tvMaster.text = getString(R.string.booking_master_format, master.name)
                    binding.tvMeta.text =
                        "${DateTimeUtils.formatDuration(service.durationMin)} · ${Formatters.price(service.price)}"
                }
            }
        }

        collectWhenStarted(viewModel.dates) { dates -> dateAdapter.submitList(dates) }

        collectWhenStarted(viewModel.slots) { state ->
            when (state) {
                is UiState.Loading -> {
                    binding.rvSlots.isVisible = false
                    binding.stateSlots.showLoading()
                }
                is UiState.Error -> {
                    binding.rvSlots.isVisible = false
                    binding.stateSlots.showError(state.message) { viewModel.loadSlots() }
                }
                is UiState.Success -> {
                    slotAdapter.submitList(state.data)
                    binding.rvSlots.isVisible = state.data.isNotEmpty()
                    if (state.data.isEmpty()) {
                        binding.stateSlots.showEmpty(
                            getString(R.string.booking_no_slots),
                            getString(R.string.booking_no_slots_hint),
                            R.drawable.ic_schedule
                        )
                    } else {
                        binding.stateSlots.hide()
                    }
                }
            }
        }

        collectWhenStarted(viewModel.selection) { selection ->
            binding.btnBook.isEnabled = selection != null && !viewModel.isBooking.value
            binding.tvSelection.text = if (selection == null) {
                getString(R.string.booking_choose_time)
            } else {
                "${DateTimeUtils.pretty(selection.first)}, ${DateTimeUtils.formatMinutes(selection.second)}"
            }
        }

        collectWhenStarted(viewModel.isBooking) { busy ->
            binding.bookingProgress.isVisible = busy
            binding.btnBook.isEnabled = !busy && viewModel.selection.value != null
        }

        collectWhenStarted(viewModel.events) { event ->
            when (event) {
                is BookingEvent.Message -> showMessage(event.text)
                is BookingEvent.Booked -> showSuccess(event.booking)
            }
        }
    }

    private fun confirm() {
        val header = (viewModel.header.value as? UiState.Success)?.data ?: return
        val (date, start) = viewModel.selection.value ?: return
        val end = start + header.service.durationMin
        val message = getString(
            R.string.booking_confirm_message,
            header.service.title,
            header.master.name,
            DateTimeUtils.pretty(date),
            DateTimeUtils.formatRange(start, end),
            Formatters.price(header.service.price),
            header.master.address
        )
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.booking_confirm_title)
            .setMessage(message)
            .setNegativeButton(R.string.action_cancel, null)
            .setPositiveButton(R.string.action_confirm) { _, _ -> viewModel.book() }
            .show()
    }

    private fun showSuccess(booking: Booking) {
        MaterialAlertDialogBuilder(requireContext())
            .setIcon(R.drawable.ic_check_circle)
            .setTitle(R.string.booking_success_title)
            .setMessage(
                getString(
                    R.string.booking_success_message,
                    DateTimeUtils.pretty(booking.date),
                    DateTimeUtils.formatMinutes(booking.startMin)
                )
            )
            .setCancelable(false)
            .setPositiveButton(R.string.action_to_my_bookings) { _, _ ->
                findNavController().navigate(
                    R.id.myBookingsFragment,
                    null,
                    NavOptions.Builder().setPopUpTo(R.id.catalogFragment, false).build()
                )
            }
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
