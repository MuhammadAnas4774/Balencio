package com.balencio.app.ui.home

import com.balencio.app.R
import com.balencio.app.data.model.OrderStatus
import com.balencio.app.databinding.CellStatusBinding
import com.balencio.app.ui.kit.Motion
import com.balencio.app.ui.kit.label
import com.balencio.app.ui.kit.parcel

/** One of the four parcel counts on Home. */
fun CellStatusBinding.show(status: OrderStatus, count: Int) {
    icon.setImageResource(status.parcel)
    val before = number.text.toString().toIntOrNull()
    number.text = count.toString()
    if (before != null && count > before) Motion.hop(icon)
    name.setText(status.label)
    root.contentDescription = root.resources.getQuantityString(R.plurals.status_count, count, root.context.getString(status.label), count)
}
