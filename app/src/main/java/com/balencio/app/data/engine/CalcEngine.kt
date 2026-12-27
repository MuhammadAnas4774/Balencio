package com.balencio.app.data.engine

import com.balencio.app.data.model.DispatchedByType
import com.balencio.app.data.model.MonthReport
import com.balencio.app.data.model.Order
import com.balencio.app.data.model.OrderRow
import com.balencio.app.data.model.OrderStatus
import com.balencio.app.data.model.Purchase
import com.balencio.app.data.model.ReturnPayer

/**
 * Every money rule in the app, with no Android code, so each one can be tested alone.
 * The rules are written out in docs/superpowers/specs/2026-12-27-balencio-redesign-design.md.
 */
object CalcEngine {

    private const val TAX_RATE = 0.04

    fun deliveryCharge(weightKg: Double): Double = when {
        weightKg <= 1.0 -> 280.0
        weightKg <= 3.0 -> 380.0
        else -> 480.0
    }

    /** A returned parcel was never sold, so it has no tax. */
    fun taxAmount(baseAmount: Double, status: OrderStatus): Double =
        if (status == OrderStatus.RETURN) 0.0 else baseAmount * TAX_RATE

    /** Whoever sent the parcel pays when it comes back, unless you choose otherwise. */
    fun defaultReturnPayer(type: DispatchedByType): ReturnPayer =
        if (type == DispatchedByType.RESELLER) ReturnPayer.RESELLER else ReturnPayer.SELF

    /** What this parcel puts in your pocket. A return you pay for is a minus. */
    fun yourNetAmount(order: Order): Double = when {
        order.status == OrderStatus.RETURN ->
            if (returnPayer(order) == ReturnPayer.SELF) minus(returnCharge(order)) else 0.0
        order.dispatchedByType == DispatchedByType.RESELLER ->
            order.realAmount ?: 0.0
        else ->
            order.parcelAmount - taxAmount(order.parcelAmount, order.status) - deliveryCharge(order.weightKg)
    }

    /** What this parcel gives its reseller: the markup, less tax and delivery. */
    fun resellerNetProfitOnOrder(order: Order): Double = when {
        order.dispatchedByType != DispatchedByType.RESELLER -> 0.0
        order.status == OrderStatus.RETURN ->
            if (returnPayer(order) == ReturnPayer.RESELLER) minus(returnCharge(order)) else 0.0
        else ->
            order.parcelAmount - (order.realAmount ?: order.parcelAmount) -
                taxAmount(order.parcelAmount, order.status) - deliveryCharge(order.weightKg)
    }

    /** What a reseller has earned so far: delivered parcels, less returns charged to them. */
    fun resellerEarned(orders: List<Order>): Double =
        orders.filter { it.status != OrderStatus.DISPATCHED }.sumOf { resellerNetProfitOnOrder(it) }

    /** What a reseller will earn once the parcels still on the way are delivered. */
    fun resellerOnTheWay(orders: List<Order>): Double =
        orders.filter { it.status == OrderStatus.DISPATCHED }.sumOf { resellerNetProfitOnOrder(it) }

    /**
     * How far ahead you are. Stock counts when you buy it, not when you pay for it,
     * so paying a shop does not move this number.
     */
    fun aheadBy(keptFromParcels: Double, boughtFromShops: Double): Double =
        keptFromParcels - boughtFromShops

    /** Everything dated from [from] up to and including [to]. */
    fun monthReport(orders: List<OrderRow>, purchases: List<Purchase>, from: Long, to: Long): MonthReport {
        val rows = orders.filter { it.order.orderDate in from..to }
        val sold = rows.map { it.order }.filter { it.status != OrderStatus.RETURN }
        val returned = rows.map { it.order }.filter { it.status == OrderStatus.RETURN }
        return MonthReport(
            parcels = rows.size,
            returned = returned.size,
            kept = rows.sumOf { yourNetAmount(it.order) },
            tax = sold.sumOf { taxAmount(it.parcelAmount, it.status) },
            delivery = sold.sumOf { deliveryCharge(it.weightKg) },
            lostOnReturns = returned.sumOf { -yourNetAmount(it) },
            bought = purchases.filter { it.dateCreated in from..to }.sumOf { it.totalAmount },
            byReseller = rows.filter { it.order.dispatchedByType == DispatchedByType.RESELLER }
                .groupBy { it.order.resellerId }.values
                .map { theirs -> theirs.first().resellerName to theirs.sumOf { resellerNetProfitOnOrder(it.order) } }
                .sortedByDescending { it.second }
        )
    }

    private fun returnPayer(order: Order) = order.returnPaidBy ?: defaultReturnPayer(order.dispatchedByType)

    private fun returnCharge(order: Order) = order.returnCharge ?: deliveryCharge(order.weightKg)

    /** Avoids -0.0, which prints as a minus. */
    private fun minus(amount: Double) = if (amount == 0.0) 0.0 else -amount
}
