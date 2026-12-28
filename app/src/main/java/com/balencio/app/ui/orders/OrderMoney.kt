package com.balencio.app.ui.orders

import android.content.res.Resources
import com.balencio.app.R
import com.balencio.app.data.engine.CalcEngine
import com.balencio.app.data.model.DispatchedByType
import com.balencio.app.data.model.Order
import com.balencio.app.data.model.OrderRow
import com.balencio.app.data.model.OrderStatus
import com.balencio.app.data.model.ReturnPayer
import com.balencio.app.databinding.ItemSlipBinding
import com.balencio.app.ui.kit.Money
import com.balencio.app.ui.kit.parcel

/** One line on a parcel's receipt. */
data class MoneyLine(val label: String, val value: String)

data class Receipt(val lines: List<MoneyLine>, val totalLabel: String, val total: String)

/** The reseller's name, "you", or that they were deleted. */
fun Resources.sender(row: OrderRow): String = when {
    row.order.dispatchedByType == DispatchedByType.SELF -> getString(R.string.you)
    else -> row.resellerName ?: getString(R.string.deleted_reseller)
}

/** "Leopards, sent by Hina", or only who sent it on parcels saved without a courier. */
fun Resources.sentBy(row: OrderRow): String = row.order.courier?.let { getString(R.string.courier_sent_by, it, sender(row)) }
    ?: getString(R.string.sent_by_name, sender(row))

/** How a parcel's money splits, in words. The lines always add up to the total. */
fun Resources.receipt(row: OrderRow): Receipt {
    val order = row.order
    val name = sender(row)
    if (order.status == OrderStatus.RETURN) {
        val youPay = order.returnPaidBy != ReturnPayer.RESELLER
        val lines = listOf(
            MoneyLine(getString(R.string.return_cost), Money.plain(order.returnCharge ?: 0.0)),
            MoneyLine(getString(R.string.paid_by), if (youPay) getString(R.string.you_capital) else name)
        )
        return Receipt(lines, getString(R.string.you_lose), Money.rs(-order.netAmount))
    }
    val lines = mutableListOf(
        MoneyLine(getString(R.string.customer_pays), Money.plain(order.parcelAmount)),
        MoneyLine(getString(R.string.tax_line), Money.plain(-order.taxAmount)),
        MoneyLine(getString(R.string.delivery), Money.plain(-order.deliveryCharge))
    )
    if (order.dispatchedByType == DispatchedByType.RESELLER) {
        val profit = CalcEngine.resellerNetProfitOnOrder(order)
        lines += if (profit >= 0) MoneyLine(getString(R.string.name_profit, name), Money.plain(-profit))
        else MoneyLine(getString(R.string.name_covers, name), Money.plain(-profit))
    }
    val lost = order.netAmount < 0
    return Receipt(
        lines, getString(if (lost) R.string.you_lose else R.string.you_keep),
        Money.rs(if (lost) -order.netAmount else order.netAmount)
    )
}

/** Fills a parcel's slip in a list. [amount] is yours in Orders, and the reseller's on their own page. */
fun ItemSlipBinding.bind(order: Order, amount: Double, under: String) {
    icon.setImageResource(order.status.parcel)
    tracking.text = order.trackingId
    by.text = under
    value.text = Money.plain(amount)
    stamp.show(order.status)
}
