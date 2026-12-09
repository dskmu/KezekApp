package kz.kezek.booking.ui.auth

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kz.kezek.booking.R
import kz.kezek.booking.databinding.DialogInputBinding
import kz.kezek.booking.databinding.FragmentLoginBinding
import kz.kezek.booking.ui.common.collectWhenStarted
import kz.kezek.booking.ui.common.hideKeyboard
import kz.kezek.booking.ui.common.showMessage
import kz.kezek.booking.ui.common.value
import kz.kezek.booking.util.Validators

class LoginFragment : Fragment(R.layout.fragment_login) {

    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!

    private val viewModel: AuthViewModel by activityViewModels { AuthViewModel.Factory }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentLoginBinding.bind(view)

        binding.btnLogin.setOnClickListener { submit() }
        binding.btnToRegister.setOnClickListener {
            findNavController().navigate(R.id.action_login_to_register)
        }
        binding.btnForgot.setOnClickListener { showResetDialog() }

        collectWhenStarted(viewModel.loading) { loading ->
            binding.progress.isVisible = loading
            binding.btnLogin.isEnabled = !loading
            binding.btnToRegister.isEnabled = !loading
        }
        collectWhenStarted(viewModel.messages) { showMessage(it) }
    }

    private fun submit() {
        val email = binding.tilEmail.value
        val password = binding.tilPassword.value
        binding.tilEmail.error = Validators.email(email)
        binding.tilPassword.error = Validators.password(password)
        if (binding.tilEmail.error != null || binding.tilPassword.error != null) return

        binding.root.hideKeyboard()
        viewModel.login(email, password)
    }

    private fun showResetDialog() {
        val dialogBinding = DialogInputBinding.inflate(layoutInflater)
        dialogBinding.tilInput.hint = getString(R.string.hint_email)
        dialogBinding.etInput.inputType =
            android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
        dialogBinding.etInput.setText(binding.tilEmail.value)

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.reset_password_title)
            .setMessage(R.string.reset_password_message)
            .setView(dialogBinding.root)
            .setNegativeButton(R.string.action_cancel, null)
            .setPositiveButton(R.string.action_send) { _, _ ->
                val email = dialogBinding.etInput.text?.toString().orEmpty()
                val error = Validators.email(email)
                if (error != null) showMessage(error) else viewModel.resetPassword(email.trim())
            }
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
