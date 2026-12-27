package com.balencio.app.ui.kit

import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.balencio.app.R
import com.balencio.app.data.model.OrderStatus

/** How each status looks and reads, in one place. */

@get:StringRes
val OrderStatus.label: Int
    get() = when (this) {
        OrderStatus.DISPATCHED -> R.string.status_dispatched
        OrderStatus.RECEIVED -> R.string.status_received
        OrderStatus.RETURN -> R.string.status_return
        OrderStatus.PAID -> R.string.status_paid
    }

@get:DrawableRes
val OrderStatus.parcel: Int
    get() = when (this) {
        OrderStatus.DISPATCHED -> R.drawable.parcel_dispatched
        OrderStatus.RECEIVED -> R.drawable.parcel_received
        OrderStatus.RETURN -> R.drawable.parcel_return
        OrderStatus.PAID -> R.drawable.parcel_paid
    }

@get:ColorRes
val OrderStatus.tint: Int
    get() = when (this) {
        OrderStatus.DISPATCHED -> R.color.purchase_border
        OrderStatus.RECEIVED -> R.color.peach_400
        OrderStatus.RETURN -> R.color.coral_400
        OrderStatus.PAID -> R.color.payment_surface_icon
    }
