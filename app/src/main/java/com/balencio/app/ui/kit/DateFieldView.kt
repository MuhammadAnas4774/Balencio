package com.balencio.app.ui.kit

import android.content.Context
import android.os.Parcelable
import android.util.AttributeSet
import androidx.core.os.bundleOf
import androidx.fragment.app.FragmentActivity
import com.google.android.material.datepicker.MaterialDatePicker

/** A field that holds a day. Tapping it opens a calendar on the day it already shows. */
class DateFieldView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) :
    FieldView(context, attrs) {

    private val pickerTag get() = "date_$id"
    private val fragments get() = (context.activity() as? FragmentActivity)?.supportFragmentManager
    private var chosen: (Long) -> Unit = {}

    var date: Long = System.currentTimeMillis()
        set(value) { field = value; text = Dates.dayLabel(value) }

    init {
        date = System.currentTimeMillis()
        onPick {
            if (fragments?.findFragmentByTag(pickerTag) != null) return@onPick
            val picker = MaterialDatePicker.Builder.datePicker()
                .setTitleText(label)
                .setSelection(Dates.toPicker(date))
                .build()
            listen(picker)
            fragments?.let { picker.show(it, pickerTag) }
        }
    }

    /** Called when a different day is picked. */
    fun onDate(action: (Long) -> Unit) { chosen = action }

    @Suppress("UNCHECKED_CAST")
    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        // The calendar may still be open after the phone turned.
        (fragments?.findFragmentByTag(pickerTag) as? MaterialDatePicker<Long>)?.let { listen(it) }
    }

    private fun listen(picker: MaterialDatePicker<Long>) {
        picker.clearOnPositiveButtonClickListeners()
        picker.addOnPositiveButtonClickListener {
            date = Dates.fromPicker(it)
            chosen(date)
        }
    }

    override fun onSaveInstanceState(): Parcelable =
        bundleOf("field" to super.onSaveInstanceState(), "date" to date)

    @Suppress("DEPRECATION")
    override fun onRestoreInstanceState(state: Parcelable?) {
        val saved = state as? android.os.Bundle ?: return super.onRestoreInstanceState(state)
        super.onRestoreInstanceState(saved.getParcelable("field"))
        date = saved.getLong("date")
    }
}
