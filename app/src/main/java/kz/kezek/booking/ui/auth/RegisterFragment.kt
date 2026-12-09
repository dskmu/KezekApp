package kz.kezek.booking.ui.auth

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import kz.kezek.booking.R
import kz.kezek.booking.data.model.Role
import kz.kezek.booking.databinding.FragmentRegisterBinding
import kz.kezek.booking.ui.common.collectWhenStarted
import kz.kezek.booking.ui.common.hideKeyboard
import kz.kezek.booking.ui.common.showMessage
import kz.kezek.booking.ui.common.value
import kz.kezek.booking.util.Formatters
import kz.kezek.booking.util.Validators

class RegisterFragment : Fragment(R.layout.fragment_register) {

    private var _binding: FragmentRegisterBinding? = null
    private val binding get() = _binding!!

    private val viewModel: AuthViewModel by activityViewModels { AuthViewModel.Factory }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentRegisterBinding.bind(view)

        binding.toggleRole.addOnButtonCheckedListener { _, _, _ -> updateRoleHint() }
        updateRoleHint()

        binding.btnRegister.setOnClickListener { submit() }
        binding.btnToLogin.setOnClickListener { findNavController().popBackStack() }

        collectWhenStarted(viewModel.loading) { loading ->
            binding.progress.isVisible = loading
            binding.btnRegister.isEnabled = !loading
        }
        collectWhenStarted(viewModel.messages) { showMessage(it) }
    }

    private fun selectedRole(): Role =
        if (binding.toggleRole.checkedButtonId == R.id.btnRoleMaster) Role.MASTER else Role.CLIENT

    private fun updateRoleHint() {
        binding.tvRoleHint.setText(
            if (selectedRole() == Role.MASTER) R.string.role_master_hint else R.string.role_client_hint
        )
    }

    private fun submit() {
        val name = binding.tilName.value
        val phone = binding.tilPhone.value
        val email = binding.tilEmail.value
        val password = binding.tilPassword.value

        binding.tilName.error = Validators.name(name)
        binding.tilPhone.error = Validators.phone(phone)
        binding.tilEmail.error = Validators.email(email)
        binding.tilPassword.error = Validators.password(password)
        val hasErrors = listOf(binding.tilName, binding.tilPhone, binding.tilEmail, binding.tilPassword)
            .any { it.error != null }
        if (hasErrors) return

        binding.root.hideKeyboard()
        viewModel.register(name, Formatters.phone(phone), email, password, selectedRole())
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
