package kz.kezek.booking.ui.master.setup

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.NavOptions
import androidx.navigation.fragment.findNavController
import kz.kezek.booking.R
import kz.kezek.booking.data.model.Category
import kz.kezek.booking.databinding.FragmentMasterSetupBinding
import kz.kezek.booking.ui.common.collectWhenStarted
import kz.kezek.booking.ui.common.hide
import kz.kezek.booking.ui.common.hideKeyboard
import kz.kezek.booking.ui.common.showError
import kz.kezek.booking.ui.common.showLoading
import kz.kezek.booking.ui.common.showMessage
import kz.kezek.booking.ui.common.value
import kz.kezek.booking.util.UiState
import kz.kezek.booking.util.Validators

class MasterSetupFragment : Fragment(R.layout.fragment_master_setup) {

    private var _binding: FragmentMasterSetupBinding? = null
    private val binding get() = _binding!!

    private val viewModel: MasterSetupViewModel by viewModels { MasterSetupViewModel.Factory }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentMasterSetupBinding.bind(view)

        if (viewModel.isInitial) {
            // Без профиля мастер не появится в каталоге: назад с этого экрана — выход из приложения.
            (activity as? AppCompatActivity)?.supportActionBar?.setDisplayHomeAsUpEnabled(false)
            requireActivity().onBackPressedDispatcher.addCallback(
                viewLifecycleOwner,
                object : OnBackPressedCallback(true) {
                    override fun handleOnBackPressed() {
                        requireActivity().finish()
                    }
                }
            )
            binding.tvIntro.isVisible = true
        } else {
            binding.tvIntro.isVisible = false
        }

        val titles = Category.entries.map { it.title }
        binding.actCategory.setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, titles))
        binding.actCategory.setOnItemClickListener { _, _, position, _ ->
            viewModel.selectedCategory = Category.entries[position]
            binding.tilCategory.error = null
        }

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
                    fillForm(state.data)
                }
            }
        }
        collectWhenStarted(viewModel.saving) { saving ->
            binding.saveProgress.isVisible = saving
            binding.btnSave.isEnabled = !saving
        }
        collectWhenStarted(viewModel.events) { event ->
            when (event) {
                is SetupEvent.Message -> showMessage(event.text)
                SetupEvent.Saved -> onSaved()
            }
        }
    }

    private fun fillForm(data: SetupData) {
        binding.tvName.text = getString(R.string.setup_name_format, data.user.name, data.user.phone)
        // Категорию восстанавливаем из ViewModel всегда (текст выпадающего списка не сохраняется).
        if (!viewModel.formFilled) {
            val master = data.master
            if (master != null) {
                viewModel.selectedCategory = master.category
                binding.etAddress.setText(master.address)
                binding.etDescription.setText(master.description)
                binding.toggleStep.check(if (master.slotStep == 15) R.id.btnStep15 else R.id.btnStep30)
            } else {
                binding.toggleStep.check(R.id.btnStep30)
            }
            viewModel.formFilled = true
        }
        viewModel.selectedCategory?.let { binding.actCategory.setText(it.title, false) }
    }

    private fun submit() {
        val address = binding.tilAddress.value
        binding.tilAddress.error = Validators.required(address, getString(R.string.hint_address))
        binding.tilCategory.error = if (viewModel.selectedCategory == null) getString(R.string.error_choose_category) else null
        if (binding.tilAddress.error != null || binding.tilCategory.error != null) return

        binding.root.hideKeyboard()
        val step = if (binding.toggleStep.checkedButtonId == R.id.btnStep15) 15 else 30
        viewModel.save(address, binding.tilDescription.value, step)
    }

    private fun onSaved() {
        if (viewModel.isInitial) {
            showMessage(getString(R.string.setup_saved_initial))
            findNavController().navigate(
                R.id.servicesFragment,
                null,
                NavOptions.Builder().setPopUpTo(R.id.masterTodayFragment, false).build()
            )
        } else {
            showMessage(getString(R.string.saved))
            findNavController().popBackStack()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
