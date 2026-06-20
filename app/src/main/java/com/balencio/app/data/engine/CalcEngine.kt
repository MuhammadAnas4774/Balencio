package com.balencio.app.data.engine

import com.balencio.app.data.model.Order
import com.balencio.app.data.model.OrderStatus
import com.balencio.app.data.model.DispatchedByType

/**
 * Pure calculation engine — no Android dependencies, fully unit-testable.
 * Implements all 15 formulas from the Balencio Calculation Reference Sheet.
 */
object CalcEngine {

    // ── Formula 4: Delivery charge tiers ──────────────────────────────────
    fun deliveryCharge(weightKg: Double): Double = when {
        weightKg <= 1.0 -> 280.0
        weightKg <= 3.0 -> 380.0
        else            -> 480.0
    }

    // ── Formula 3: Tax — skipped if Return ────────────────────────────────
    fun taxAmount(baseAmount: Double, status: OrderStatus): Double =
        if (status == OrderStatus.RETURN) 0.0 else baseAmount * 0.04

    // ── Formulas 5–7: Your net amount from an order ───────────────────────
    /**
     * For SELF-dispatched orders:
     *   Normal: parcelAmount − tax − delivery  (Formula 5)
     *   Return: parcelAmount − delivery        (Formula 6)
     *
     * For RESELLER-dispatched orders:
     *   Your income = realAmount ONLY (Formula 7) — nothing deducted from your side.
     */
    fun yourNetAmount(order: Order): Double {
        return if (order.dispatchedByType == DispatchedByType.RESELLER) {
            order.realAmount ?: 0.0
        } else {
            val tax = taxAmount(order.parcelAmount, order.status)
            val delivery = deliveryCharge(order.weightKg)
            order.parcelAmount - tax - delivery
        }
    }

    // ── Formula 8: Reseller gross profit per order ────────────────────────
    fun resellerGrossProfit(order: Order): Double {
        if (order.dispatchedByType != DispatchedByType.RESELLER) return 0.0
        return order.parcelAmount - (order.realAmount ?: order.parcelAmount)
    }

    // ── Formula 9/10: Reseller net profit per order ───────────────────────
    /**
     * Non-Return: gross − (parcelAmount × 4%) − delivery  (Formula 9)
     * Return:     gross − delivery only                    (Formula 10)
     * Both deductions come OUT of reseller profit, NOT your real amount.
     */
    fun resellerNetProfitOnOrder(order: Order): Double {
        if (order.dispatchedByType != DispatchedByType.RESELLER) return 0.0
        val gross = resellerGrossProfit(order)
        val tax = taxAmount(order.parcelAmount, order.status)
        val delivery = deliveryCharge(order.weightKg)
        return gross - tax - delivery
    }

    // ── Formula 1: Shop balance ───────────────────────────────────────────
    fun shopBalance(totalPurchases: Double, totalPayments: Double): Double =
        totalPurchases - totalPayments

    // ── Formula 11: Reseller total payable ───────────────────────────────
    /**
     * Only Received/Paid orders count (money actually collected).
     * resellerPayableProfit = SUM(netProfitOnOrder for Received/Paid) − SUM(payouts)
     */
    fun resellerPayableProfit(
        netProfitsOnCollectedOrders: List<Double>,
        totalPayoutsGiven: Double
    ): Double = netProfitsOnCollectedOrders.sum() - totalPayoutsGiven

    // ── Dashboard aggregations ────────────────────────────────────────────
    // Formula 13
    fun expectedReceivable(orderNetAmounts: List<Pair<OrderStatus, Double>>): Double =
        orderNetAmounts
            .filter { it.first == OrderStatus.DISPATCHED || it.first == OrderStatus.RECEIVED }
            .sumOf { it.second }

    // Formula 14
    fun alreadyCollected(orderNetAmounts: List<Pair<OrderStatus, Double>>): Double =
        orderNetAmounts
            .filter { it.first == OrderStatus.PAID }
            .sumOf { it.second }

    // Formula 15
    fun netBusinessPosition(
        alreadyCollected: Double,
        expectedReceivable: Double,
        totalPayableToShops: Double,
        totalResellerProfitOwed: Double
    ): Double = (alreadyCollected + expectedReceivable) - totalPayableToShops - totalResellerProfitOwed

    // ── Helper: format rupee amounts ──────────────────────────────────────
    fun formatRs(amount: Double): String = "Rs. %,.0f".format(amount)
}
