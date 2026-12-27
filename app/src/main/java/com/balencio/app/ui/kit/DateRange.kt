package com.balencio.app.ui.kit

import androidx.fragment.app.Fragment
import com.balencio.app.R
import com.google.android.material.chip.Chip
import com.google.android.material.datepicker.MaterialDatePicker

/** Whole days, both ends included. */
data class DateRange(val from: Long, val to: Long) {
    operator fun contains(ms: Long) = ms in from..to
}

private typealias RangePicker = MaterialDatePicker<androidx.core.util.Pair<Long, Long>>

/**
 * A chip that picks days. When some are picked it shows them, with a cross that clears them.
 * Call [show] with whatever is chosen now.
 */
class DateRangeChip(private val fragment: Fragment, private val chip: Chip, private val onChange: (DateRange?) -> Unit) {

    private val tag = "range_${chip.id}"
    private var range: DateRange? = null

    init {
        chip.isCheckable = false
        chip.setOnClickListener { pick() }
        chip.setOnCloseIconClickListener { onChange(null) }
        @Suppress("UNCHECKED_CAST") // Still open after the phone turned.
        (fragment.childFragmentManager.findFragmentByTag(tag) as? RangePicker)?.let(::listen)
    }

    fun show(range: DateRange?) {
        this.range = range
        chip.text = range?.let { label(it) } ?: fragment.getString(R.string.any_day)
        chip.isCloseIconVisible = range != null
        chip.closeIconContentDescription = fragment.getString(R.string.show_every_day)
        chip.isSelected = range != null
    }

    private fun label(range: DateRange): String {
        val from = Dates.dayLabel(range.from)
        val to = Dates.dayLabel(range.to)
        return if (from == to) from else fragment.getString(R.string.from_to, Dates.short(range.from), Dates.short(range.to))
    }

    private fun pick() {
        val fragments = fragment.childFragmentManager
        if (fragments.findFragmentByTag(tag) != null) return
        val builder = MaterialDatePicker.Builder.dateRangePicker().setTitleText(R.string.pick_days)
        range?.let {
            builder.setSelection(androidx.core.util.Pair(Dates.toPicker(it.from), Dates.toPicker(it.to)))
        }
        builder.build().also(::listen).show(fragments, tag)
    }

    private fun listen(picker: RangePicker) {
        picker.clearOnPositiveButtonClickListeners()
        picker.addOnPositiveButtonClickListener {
            onChange(DateRange(Dates.startOfDay(Dates.fromPicker(it.first)), Dates.endOfDay(Dates.fromPicker(it.second))))
        }
    }
}
