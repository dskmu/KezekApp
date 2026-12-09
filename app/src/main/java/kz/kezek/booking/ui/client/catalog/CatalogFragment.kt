package kz.kezek.booking.ui.client.catalog

import android.os.Bundle
import android.view.View
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.google.android.material.chip.Chip
import kz.kezek.booking.R
import kz.kezek.booking.data.model.Category
import kz.kezek.booking.databinding.FragmentCatalogBinding
import kz.kezek.booking.ui.common.collectWhenStarted
import kz.kezek.booking.ui.common.hide
import kz.kezek.booking.ui.common.showEmpty
import kz.kezek.booking.ui.common.showError
import kz.kezek.booking.ui.common.showLoading
import kz.kezek.booking.util.UiState

class CatalogFragment : Fragment(R.layout.fragment_catalog) {

    private var _binding: FragmentCatalogBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CatalogViewModel by viewModels { CatalogViewModel.Factory }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentCatalogBinding.bind(view)

        val adapter = MasterAdapter { master ->
            findNavController().navigate(R.id.masterDetailsFragment, bundleOf("masterId" to master.id))
        }
        binding.recycler.adapter = adapter

        setupChips()
        binding.etSearch.doAfterTextChanged { viewModel.setQuery(it?.toString().orEmpty()) }
        binding.swipeRefresh.setOnRefreshListener { viewModel.load() }

        collectWhenStarted(viewModel.state) { state ->
            when (state) {
                is UiState.Loading -> {
                    if (!binding.swipeRefresh.isRefreshing) binding.state.showLoading()
                    binding.recycler.isVisible = false
                }
                is UiState.Error -> {
                    binding.swipeRefresh.isRefreshing = false
                    binding.recycler.isVisible = false
                    binding.state.showError(state.message) { viewModel.load() }
                }
                is UiState.Success -> {
                    binding.swipeRefresh.isRefreshing = false
                    adapter.submitList(state.data)
                    binding.recycler.isVisible = state.data.isNotEmpty()
                    if (state.data.isEmpty()) {
                        if (viewModel.hasFilters) {
                            binding.state.showEmpty(
                                getString(R.string.catalog_not_found),
                                getString(R.string.catalog_not_found_hint),
                                R.drawable.ic_search
                            )
                        } else {
                            binding.state.showEmpty(
                                getString(R.string.catalog_empty),
                                getString(R.string.catalog_empty_hint)
                            )
                        }
                    } else {
                        binding.state.hide()
                    }
                }
            }
        }
    }

    /** Чипы категорий создаются из enum Category: добавить категорию можно в одном месте. */
    private fun setupChips() {
        val group = binding.chipGroup
        group.removeAllViews()
        val options: List<Pair<String, Category?>> =
            listOf(getString(R.string.category_all) to null) + Category.entries.map { it.title to it }

        options.forEach { (title, category) ->
            val chip = layoutInflater.inflate(R.layout.item_chip_filter, group, false) as Chip
            chip.id = View.generateViewId()
            chip.text = title
            chip.tag = category
            chip.isChecked = category == viewModel.category.value
            group.addView(chip)
        }
        group.setOnCheckedStateChangeListener { chipGroup, checkedIds ->
            val chip = checkedIds.firstOrNull()?.let { chipGroup.findViewById<Chip>(it) }
            viewModel.setCategory(chip?.tag as? Category)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
