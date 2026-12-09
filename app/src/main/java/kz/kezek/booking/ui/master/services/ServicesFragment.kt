package kz.kezek.booking.ui.master.services

import android.os.Bundle
import android.view.View
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import kz.kezek.booking.R
import kz.kezek.booking.databinding.FragmentServicesBinding
import kz.kezek.booking.ui.common.ServiceAdapter
import kz.kezek.booking.ui.common.collectWhenStarted
import kz.kezek.booking.ui.common.hide
import kz.kezek.booking.ui.common.showEmpty
import kz.kezek.booking.ui.common.showError
import kz.kezek.booking.ui.common.showLoading
import kz.kezek.booking.util.UiState

class ServicesFragment : Fragment(R.layout.fragment_services) {

    private var _binding: FragmentServicesBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ServicesViewModel by viewModels { ServicesViewModel.Factory }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentServicesBinding.bind(view)

        val adapter = ServiceAdapter(forMaster = true) { service ->
            findNavController().navigate(R.id.serviceEditFragment, bundleOf("serviceId" to service.id))
        }
        binding.recycler.adapter = adapter
        binding.fabAdd.setOnClickListener {
            findNavController().navigate(R.id.serviceEditFragment)
        }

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
                    if (state.data.isEmpty()) {
                        binding.state.showEmpty(
                            getString(R.string.services_empty),
                            getString(R.string.services_empty_hint),
                            R.drawable.ic_list
                        )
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
