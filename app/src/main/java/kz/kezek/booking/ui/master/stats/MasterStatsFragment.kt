package kz.kezek.booking.ui.master.stats

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import kz.kezek.booking.R
import kz.kezek.booking.databinding.FragmentMasterStatsBinding
import kz.kezek.booking.domain.MasterStats
import kz.kezek.booking.domain.StatsPeriod
import kz.kezek.booking.ui.common.collectWhenStarted
import kz.kezek.booking.ui.common.hide
import kz.kezek.booking.ui.common.showError
import kz.kezek.booking.ui.common.showLoading
import kz.kezek.booking.util.DateTimeUtils
import kz.kezek.booking.util.Formatters
import kz.kezek.booking.util.UiState

class MasterStatsFragment : Fragment(R.layout.fragment_master_stats) {

    private var _binding: FragmentMasterStatsBinding? = null
    private val binding get() = _binding!!

    private val viewModel: MasterStatsViewModel by viewModels { MasterStatsViewModel.Factory }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentMasterStatsBinding.bind(view)

        binding.statRevenue.tvLabel.setText(R.string.stat_revenue)
        binding.statCompleted.tvLabel.setText(R.string.stat_completed)
        binding.statNoShow.tvLabel.setText(R.string.stat_no_show)
        binding.statAverage.tvLabel.setText(R.string.stat_average)
        binding.statUpcoming.tvLabel.setText(R.string.stat_upcoming)
        binding.statCancelled.tvLabel.setText(R.string.stat_cancelled)

        binding.togglePeriod.check(
            if (viewModel.period.value == StatsPeriod.WEEK) R.id.btnWeek else R.id.btnMonth
        )
        binding.togglePeriod.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (isChecked) {
                viewModel.setPeriod(if (checkedId == R.id.btnMonth) StatsPeriod.MONTH else StatsPeriod.WEEK)
            }
        }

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
                    render(state.data)
                }
            }
        }
    }

    private fun render(stats: MasterStats) {
        binding.statRevenue.tvValue.text = Formatters.price(stats.revenue)
        binding.statCompleted.tvValue.text = stats.completed.toString()
        binding.statNoShow.tvValue.text = getString(R.string.percent_format, stats.noShowRate, stats.noShows)
        binding.statAverage.tvValue.text = Formatters.price(stats.averageCheck)
        binding.statUpcoming.tvValue.text = Formatters.price(stats.upcomingRevenue)
        binding.statCancelled.tvValue.text = stats.cancelled.toString()

        binding.chart.setData(stats.revenueByWeekday, (1..7).map { DateTimeUtils.weekdayShort(it) })
        binding.tvChartEmpty.isVisible = stats.revenueByWeekday.all { it == 0L }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
