package com.balencio.app.ui.orders

import android.content.Context
import android.graphics.Rect
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import androidx.core.view.isVisible
import com.balencio.app.data.model.Courier
import com.balencio.app.databinding.ViewCourierBinding

/** Which courier carries the parcel: one tap for the usual four, or Other with its name typed in. */
class CourierView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : LinearLayout(context, attrs) {

    private val b = ViewCourierBinding.inflate(LayoutInflater.from(context), this)
    private val chips = mapOf(
        Courier.LEOPARDS to b.leopards, Courier.TCS to b.tcs, Courier.MNP to b.mnp, Courier.POSTEX to b.postex
    )

    /** The name as it is saved, or null while nothing is chosen. Other with no name is saved as "Other". */
    var courier: String?
        get() = when (val id = b.couriers.checkedChipId) {
            View.NO_ID -> null
            b.otherCourier.id -> b.courierName.text.trim().let { Courier.named(it)?.label ?: it.ifEmpty { Courier.OTHER } }
            else -> chips.entries.first { it.value.id == id }.key.label
        }
        set(value) {
            if (value == null) return b.couriers.clearCheck()
            val chip = chips[Courier.named(value)]
            b.courierName.text = if (chip != null || value == Courier.OTHER) "" else value
            b.couriers.check((chip ?: b.otherCourier).id)
        }

    /** Called when another one is chosen. */
    fun onChange(action: () -> Unit) { changed = action }
    private var changed: () -> Unit = {}

    init {
        orientation = VERTICAL
        chips.forEach { (courier, chip) -> chip.text = courier.label }
        b.couriers.setOnCheckedStateChangeListener { _, checked ->
            b.courierName.isVisible = b.otherCourier.id in checked
            if (checked.isNotEmpty()) b.courierError.isVisible = false
            changed()
        }
    }

    /** Says that one has to be chosen, and moves here. */
    fun fail() {
        b.courierError.isVisible = true
        requestRectangleOnScreen(Rect(0, 0, width, height), false)
    }
}
