package kz.kezek.booking.ui.common.profile

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import kz.kezek.booking.R
import kz.kezek.booking.databinding.FragmentEditProfileBinding
import kz.kezek.booking.ui.common.collectWhenStarted
import kz.kezek.booking.ui.common.hide
import kz.kezek.booking.ui.common.hideKeyboard
import kz.kezek.booking.ui.common.showError
import kz.kezek.booking.ui.common.showLoading
import kz.kezek.booking.ui.common.showMessage
import kz.kezek.booking.ui.common.value
import kz.kezek.booking.ui.master.services.EditEvent
import kz.kezek.booking.util.Formatters
import kz.kezek.booking.util.UiState
import kz.kezek.booking.util.Validators

class EditProfileFragment : Fragment(R.layout.fragment_edit_profile) {

    private var _binding: FragmentEditProfileBinding? = null
    private val binding get() = _binding!!

    private val viewModel: EditProfileViewModel by viewModels { EditProfileViewModel.Factory }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentEditProfileBinding.bind(view)

        binding.btnSave.setOnClickListener { submit() }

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
                    binding.tvEmail.text = getString(R.string.email_readonly_format, state.data.email)
                    if (!viewModel.formFilled) {
                        binding.etName.setText(state.data.name)
                        binding.etPhone.setText(state.data.phone)
                        viewModel.formFilled = true
                    }
                }
            }
        }
        collectWhenStarted(viewModel.saving) { saving ->
            binding.saveProgress.isVisible = saving
            binding.btnSave.isEnabled = !saving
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

    private fun submit() {
        val name = binding.tilName.value
        val phone = binding.tilPhone.value
        binding.tilName.error = Validators.name(name)
        binding.tilPhone.error = Validators.phone(phone)
        if (binding.tilName.error != null || binding.tilPhone.error != null) return
        binding.root.hideKeyboard()
        viewModel.save(name, Formatters.phone(phone))
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
