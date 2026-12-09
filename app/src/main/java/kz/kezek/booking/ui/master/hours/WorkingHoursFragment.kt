package kz.kezek.booking.ui.master.hours

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.google.android.material.chip.Chip
import com.google.android.material.datepicker.CalendarConstraints
import com.google.android.material.datepicker.DateValidatorPointForward
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import kz.kezek.booking.R
import kz.kezek.booking.data.model.WorkingDay
import kz.kezek.booking.databinding.FragmentWorkingHoursBinding
import kz.kezek.booking.databinding.ItemWorkingDayBinding
import kz.kezek.booking.ui.common.collectWhenStarted
import kz.kezek.booking.ui.common.hide
import kz.kezek.booking.ui.common.showError
import kz.kezek.booking.ui.common.showLoading
import kz.kezek.booking.ui.common.showMessage
import kz.kezek.booking.ui.master.services.EditEvent
import kz.kezek.booking.util.DateTimeUtils
import kz.kezek.booking.util.UiState
import java.time.Instant
import java.time.ZoneOffset

class WorkingHoursFragment : Fragment(R.layout.fragment_working_hours) {

    private var _binding: FragmentWorkingHoursBinding? = null
    private val binding get() = _binding!!

    private val viewModel: WorkingHoursViewModel by viewModels { WorkingHoursViewModel.Factory }

    /** Строки дней недели создаются один раз, затем только обновляются. */
    private val rows = mutableMapOf<Int, ItemWorkingDayBinding>()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentWorkingHoursBinding.bind(view)

        rows.clear()
        binding.daysContainer.removeAllViews()
        for (day in 1..7) {
            val row = ItemWorkingDayBinding.inflate(layoutInflater, binding.daysContainer, true)
            row.tvDayName.text = DateTimeUtils.weekdayFull(day)
            row.btnStart.setOnClickListener { pickTime(day, isStart = true) }
            row.btnEnd.setOnClickListener { pickTime(day, isStart = false) }
            rows[day] = row
        }

        binding.btnAddDayOff.setOnClickListener { pickDayOff() }
        binding.btnSave.setOnClickListener { viewModel.save() }

        collectWhenStarted(viewModel.loadState) { state ->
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
                }
            }
        }
        collectWhenStarted(viewModel.week) { week -> renderWeek(week) }
        collectWhenStarted(viewModel.daysOff) { renderDaysOff(it) }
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

    private fun renderWeek(week: Map<Int, WorkingDay>) {
        rows.forEach { (day, row) ->
            val wd = week[day] ?: return@forEach
            // Снимаем слушатель перед изменением, чтобы не вызвать его программно.
            row.switchEnabled.setOnCheckedChangeListener(null)
            row.switchEnabled.isChecked = wd.enabled
            row.switchEnabled.setOnCheckedChangeListener { _, checked -> viewModel.setEnabled(day, checked) }
            row.btnStart.text = DateTimeUtils.formatMinutes(wd.startMin)
            row.btnEnd.text = DateTimeUtils.formatMinutes(wd.endMin)
            row.btnStart.isEnabled = wd.enabled
            row.btnEnd.isEnabled = wd.enabled
            row.tvDash.alpha = if (wd.enabled) 1f else 0.4f
            row.tvDayName.alpha = if (wd.enabled) 1f else 0.5f
        }
    }

    private fun renderDaysOff(keys: List<String>) {
        binding.chipDaysOff.removeAllViews()
        binding.tvNoDaysOff.isVisible = keys.isEmpty()
        keys.forEach { key ->
            val chip = Chip(requireContext()).apply {
                text = DateTimeUtils.pretty(key)
                isCloseIconVisible = true
                setOnCloseIconClickListener { viewModel.removeDayOff(key) }
            }
            binding.chipDaysOff.addView(chip)
        }
    }

    private fun pickTime(day: Int, isStart: Boolean) {
        val wd = viewModel.week.value[day] ?: return
        val minutes = if (isStart) wd.startMin else wd.endMin
        val picker = MaterialTimePicker.Builder()
            .setTimeFormat(TimeFormat.CLOCK_24H)
            .setHour(minutes / 60)
            .setMinute(minutes % 60)
            .setTitleText(if (isStart) R.string.pick_start_time else R.string.pick_end_time)
            .build()
        picker.addOnPositiveButtonClickListener {
            val value = picker.hour * 60 + picker.minute
            if (isStart) viewModel.setStart(day, value) else viewModel.setEnd(day, value)
        }
        picker.show(childFragmentManager, "time_picker")
    }

    private fun pickDayOff() {
        val constraints = CalendarConstraints.Builder()
            .setValidator(DateValidatorPointForward.now())
            .build()
        val picker = MaterialDatePicker.Builder.datePicker()
            .setTitleText(R.string.pick_day_off)
            .setCalendarConstraints(constraints)
            .build()
        picker.addOnPositiveButtonClickListener { selection ->
            // MaterialDatePicker возвращает полночь выбранного дня в UTC.
            val date = Instant.ofEpochMilli(selection).atZone(ZoneOffset.UTC).toLocalDate()
            viewModel.addDayOff(date)
        }
        picker.show(childFragmentManager, "date_picker")
    }

    override fun onDestroyView() {
        super.onDestroyView()
        rows.clear()
        _binding = null
    }
}
