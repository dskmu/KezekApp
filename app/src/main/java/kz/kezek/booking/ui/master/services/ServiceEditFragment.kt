package kz.kezek.booking.ui.master.services

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kz.kezek.booking.R
import kz.kezek.booking.data.model.Service
import kz.kezek.booking.databinding.FragmentServiceEditBinding
import kz.kezek.booking.ui.common.collectWhenStarted
import kz.kezek.booking.ui.common.hide
import kz.kezek.booking.ui.common.hideKeyboard
import kz.kezek.booking.ui.common.setToolbarTitle
import kz.kezek.booking.ui.common.showError
import kz.kezek.booking.ui.common.showLoading
import kz.kezek.booking.ui.common.showMessage
import kz.kezek.booking.ui.common.value
import kz.kezek.booking.util.DateTimeUtils
import kz.kezek.booking.util.UiState
import kz.kezek.booking.util.Validators

class ServiceEditFragment : Fragment(R.layout.fragment_service_edit) {

    private var _binding: FragmentServiceEditBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ServiceEditViewModel by viewModels { ServiceEditViewModel.Factory }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentServiceEditBinding.bind(view)

        setToolbarTitle(getString(if (viewModel.isNew) R.string.title_new_service else R.string.title_edit_service))
        binding.btnDelete.isVisible = !viewModel.isNew

        val durations = ServiceEditViewModel.DURATIONS
        binding.actDuration.setAdapter(
            ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, durations.map { DateTimeUtils.formatDuration(it) })
        )
        binding.actDuration.setOnItemClickListener { _, _, position, _ -> viewModel.duration = durations[position] }

        binding.btnSave.setOnClickListener { submit() }
        binding.btnDelete.setOnClickListener { confirmDelete() }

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
                    fillForm(state.data)
                }
            }
        }
        collectWhenStarted(viewModel.saving) { saving ->
            binding.saveProgress.isVisible = saving
            binding.btnSave.isEnabled = !saving
            binding.btnDelete.isEnabled = !saving
        }
        collectWhenStarted(viewModel.events) { event ->
            when (event) {
                is EditEvent.Message -> showMessage(event.text)
                is EditEvent.Done -> {
                    showMessage(event.text)
                    findNavController().popBackStack()
                }
            }
        }
    }

    private fun fillForm(service: Service?) {
        if (!viewModel.formFilled) {
            if (service != null) {
                binding.etTitle.setText(service.title)
                binding.etPrice.setText(service.price.toString())
                binding.switchActive.isChecked = service.active
                viewModel.duration = service.durationMin
            } else {
                binding.switchActive.isChecked = true
            }
            viewModel.formFilled = true
        }
        binding.actDuration.setText(DateTimeUtils.formatDuration(viewModel.duration), false)
    }

    private fun submit() {
        val title = binding.tilTitle.value
        val price = binding.tilPrice.value
        binding.tilTitle.error = Validators.required(title, getString(R.string.hint_service_title))
        binding.tilPrice.error = Validators.price(price)
        if (binding.tilTitle.error != null || binding.tilPrice.error != null) return

        binding.root.hideKeyboard()
        viewModel.save(title, price.trim().toLong(), binding.switchActive.isChecked)
    }

    private fun confirmDelete() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.delete_service_title)
            .setMessage(R.string.delete_service_message)
            .setNegativeButton(R.string.action_cancel, null)
            .setPositiveButton(R.string.action_delete) { _, _ -> viewModel.delete() }
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
