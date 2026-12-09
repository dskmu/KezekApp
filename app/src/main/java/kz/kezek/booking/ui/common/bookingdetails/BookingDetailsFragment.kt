package kz.kezek.booking.ui.common.bookingdetails

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kz.kezek.booking.R
import kz.kezek.booking.data.model.Booking
import kz.kezek.booking.data.model.BookingStatus
import kz.kezek.booking.data.model.Role
import kz.kezek.booking.databinding.DialogInputBinding
import kz.kezek.booking.databinding.DialogReviewBinding
import kz.kezek.booking.databinding.FragmentBookingDetailsBinding
import kz.kezek.booking.domain.BookingRules
import kz.kezek.booking.ui.common.applyStatus
import kz.kezek.booking.ui.common.collectWhenStarted
import kz.kezek.booking.ui.common.dial
import kz.kezek.booking.ui.common.hide
import kz.kezek.booking.ui.common.showError
import kz.kezek.booking.ui.common.showLoading
import kz.kezek.booking.ui.common.showMessage
import kz.kezek.booking.util.DateTimeUtils
import kz.kezek.booking.util.Formatters
import kz.kezek.booking.util.UiState

class BookingDetailsFragment : Fragment(R.layout.fragment_booking_details) {

    private var _binding: FragmentBookingDetailsBinding? = null
    private val binding get() = _binding!!

    private val viewModel: BookingDetailsViewModel by viewModels { BookingDetailsViewModel.Factory }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentBookingDetailsBinding.bind(view)

        binding.btnConfirm.setOnClickListener { viewModel.confirm() }
        binding.btnComplete.setOnClickListener { viewModel.complete() }
        binding.btnNoShow.setOnClickListener { viewModel.markNoShow() }
        binding.btnCancel.setOnClickListener { askCancel() }
        binding.btnReview.setOnClickListener { askReview() }

        collectWhenStarted(viewModel.state) { state ->
            when (state) {
                is UiState.Loading -> {
                    binding.content.isVisible = false
                    binding.state.showLoading()
                }
                is UiState.Error -> {
                    binding.content.isVisible = false
                    binding.state.showError(state.message) { viewModel.retry() }
                }
                is UiState.Success -> {
                    binding.state.hide()
                    binding.content.isVisible = true
                    render(state.data)
                }
            }
        }
        collectWhenStarted(viewModel.busy) { busy ->
            binding.actionProgress.isVisible = busy
            listOf(binding.btnConfirm, binding.btnComplete, binding.btnNoShow, binding.btnCancel, binding.btnReview)
                .forEach { it.isEnabled = !busy }
        }
        collectWhenStarted(viewModel.messages) { showMessage(it) }
    }

    private fun render(booking: Booking) {
        val now = System.currentTimeMillis()
        val isMaster = viewModel.role == Role.MASTER

        binding.tvStatus.applyStatus(booking.status)
        binding.tvService.text = booking.serviceTitle
        binding.tvDate.text = DateTimeUtils.pretty(booking.date)
        binding.tvTime.text = DateTimeUtils.formatRange(booking.startMin, booking.endMin)
        binding.tvDuration.text = DateTimeUtils.formatDuration(booking.durationMin)
        binding.tvPrice.text = Formatters.price(booking.price)

        if (isMaster) {
            binding.tvPersonLabel.setText(R.string.label_client)
            binding.tvPersonName.text = booking.clientName
            binding.tvPersonExtra.text = booking.clientPhone
            binding.btnCall.setOnClickListener { dial(booking.clientPhone) }
        } else {
            binding.tvPersonLabel.setText(R.string.label_master)
            binding.tvPersonName.text = booking.masterName
            binding.tvPersonExtra.text = getString(R.string.address_phone_format, booking.masterAddress, booking.masterPhone)
            binding.btnCall.setOnClickListener { dial(booking.masterPhone) }
        }

        val cancelled = booking.status == BookingStatus.CANCELLED
        binding.tvCancelInfo.isVisible = cancelled
        if (cancelled) {
            val who = if (booking.cancelledBy == Role.MASTER.name) getString(R.string.cancelled_by_master)
            else getString(R.string.cancelled_by_client)
            binding.tvCancelInfo.text = if (booking.cancelReason.isBlank()) who
            else getString(R.string.cancel_reason_format, who, booking.cancelReason)
        }

        binding.btnConfirm.isVisible = isMaster && BookingRules.canConfirm(booking)
        binding.btnComplete.isVisible = isMaster && BookingRules.canFinish(booking, now)
        binding.btnNoShow.isVisible = isMaster && BookingRules.canFinish(booking, now)
        binding.btnCancel.isVisible = if (isMaster) BookingRules.canMasterCancel(booking)
        else BookingRules.canClientCancel(booking, now)
        binding.btnReview.isVisible = !isMaster && BookingRules.canReview(booking)

        val hint = when {
            !isMaster && booking.status.isActive && !BookingRules.canClientCancel(booking, now) ->
                getString(R.string.hint_cancel_too_late, BookingRules.CANCEL_LIMIT_HOURS)
            !isMaster && booking.status == BookingStatus.PENDING ->
                getString(R.string.hint_wait_confirmation)
            isMaster && booking.status == BookingStatus.CONFIRMED && now < booking.startAtMillis ->
                getString(R.string.hint_finish_after_start)
            !isMaster && booking.status == BookingStatus.COMPLETED && booking.reviewed ->
                getString(R.string.hint_already_reviewed)
            else -> null
        }
        binding.tvHint.isVisible = hint != null
        binding.tvHint.text = hint.orEmpty()
    }

    private fun askCancel() {
        val dialogBinding = DialogInputBinding.inflate(layoutInflater)
        dialogBinding.tilInput.hint = getString(R.string.hint_cancel_reason)
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.cancel_booking_title)
            .setMessage(R.string.cancel_booking_message)
            .setView(dialogBinding.root)
            .setNegativeButton(R.string.action_back, null)
            .setPositiveButton(R.string.action_cancel_booking) { _, _ ->
                viewModel.cancel(dialogBinding.etInput.text?.toString().orEmpty())
            }
            .show()
    }

    private fun askReview() {
        val dialogBinding = DialogReviewBinding.inflate(layoutInflater)
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.review_title)
            .setView(dialogBinding.root)
            .setNegativeButton(R.string.action_cancel, null)
            .setPositiveButton(R.string.action_send) { _, _ ->
                viewModel.submitReview(
                    dialogBinding.ratingBar.rating.toInt(),
                    dialogBinding.etReview.text?.toString().orEmpty()
                )
            }
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
