package com.balencio.app.data.model

import androidx.room.Embedded

/** What screens read. Nothing here is stored; it is worked out from the saved records. */

data class ShopBalance(@Embedded val shop: Shop, val bought: Double, val paid: Double) {
    /** Below zero means the shop owes you. */
    val owed: Double get() = bought - paid
}

data class ResellerBalance(
    val reseller: Reseller,
    val earned: Double,
    val paidOut: Double,
    val onTheWay: Double,
    val parcels: Int
) {
    /** Below zero means the reseller owes you. */
    val owed: Double get() = earned - paidOut
}

data class OrderRow(@Embedded val order: Order, val resellerName: String?)

data class OrderTotals(
    val collected: Double,
    val toCome: Double,
    val returns: Double,
    val dispatched: Int,
    val received: Int,
    val returned: Int,
    val paid: Int
) {
    val kept: Double get() = collected + toCome + returns
    val parcels: Int get() = dispatched + received + returned + paid
}

data class OrderFilter(
    val status: OrderStatus? = null,
    val from: Long? = null,
    val to: Long? = null,
    val resellerId: Long? = null,
    val search: String = ""
)

/** One month. [byReseller] is each reseller's profit, highest first; the name is null when they were deleted. */
data class MonthReport(
    val parcels: Int,
    val returned: Int,
    val kept: Double,
    val tax: Double,
    val delivery: Double,
    val lostOnReturns: Double,
    val bought: Double,
    val byReseller: List<Pair<String?, Double>>
)
