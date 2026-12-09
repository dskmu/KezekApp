package kz.kezek.booking.ui.common.profile

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kz.kezek.booking.R
import kz.kezek.booking.data.model.Role
import kz.kezek.booking.databinding.FragmentProfileBinding
import kz.kezek.booking.databinding.LayoutMenuRowBinding
import kz.kezek.booking.ui.auth.AuthActivity
import kz.kezek.booking.ui.common.collectWhenStarted
import kz.kezek.booking.ui.common.hide
import kz.kezek.booking.ui.common.setAvatar
import kz.kezek.booking.ui.common.showError
import kz.kezek.booking.ui.common.showLoading
import kz.kezek.booking.util.UiState

class ProfileFragment : Fragment(R.layout.fragment_profile) {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ProfileViewModel by viewModels { ProfileViewModel.Factory }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentProfileBinding.bind(view)

        val isMaster = viewModel.role == Role.MASTER

        setupRow(binding.rowEditProfile, R.drawable.ic_edit, R.string.menu_edit_profile) {
            findNavController().navigate(R.id.editProfileFragment)
        }
        setupRow(binding.rowMasterProfile, R.drawable.ic_storefront, R.string.menu_master_profile) {
            findNavController().navigate(R.id.masterSetupFragment, bundleOf("initial" to false))
        }
        setupRow(binding.rowWorkingHours, R.drawable.ic_schedule, R.string.menu_working_hours) {
            findNavController().navigate(R.id.workingHoursFragment)
        }
        setupRow(binding.rowStats, R.drawable.ic_bar_chart, R.string.menu_stats) {
            findNavController().navigate(R.id.masterStatsFragment)
        }
        setupRow(binding.rowAbout, R.drawable.ic_info, R.string.menu_about) {
            findNavController().navigate(R.id.aboutFragment)
        }
        binding.rowMasterProfile.root.isVisible = isMaster
        binding.rowWorkingHours.root.isVisible = isMaster
        binding.rowStats.root.isVisible = isMaster

        binding.rowReminders.isVisible = !isMaster
        binding.switchReminders.isChecked = viewModel.remindersEnabled
        binding.switchReminders.setOnCheckedChangeListener { _, checked -> viewModel.remindersEnabled = checked }

        binding.btnLogout.setOnClickListener { confirmLogout() }

        viewModel.load()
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
                    val user = state.data
                    binding.tvAvatar.setAvatar(user.name)
                    binding.tvName.text = user.name
                    binding.tvEmail.text = user.email
                    binding.tvPhone.text = user.phone
                    binding.tvRole.setText(if (user.role == Role.MASTER) R.string.role_master else R.string.role_client)
                }
            }
        }
    }

    private fun setupRow(row: LayoutMenuRowBinding, @DrawableRes icon: Int, @StringRes title: Int, onClick: () -> Unit) {
        row.ivIcon.setImageResource(icon)
        row.tvTitle.setText(title)
        row.root.setOnClickListener { onClick() }
    }

    private fun confirmLogout() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.logout_title)
            .setMessage(R.string.logout_message)
            .setNegativeButton(R.string.action_cancel, null)
            .setPositiveButton(R.string.action_logout) { _, _ ->
                viewModel.logout()
                val intent = Intent(requireContext(), AuthActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                }
                startActivity(intent)
            }
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
