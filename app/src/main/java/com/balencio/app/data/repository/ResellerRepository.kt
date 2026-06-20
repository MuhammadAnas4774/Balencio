package com.balencio.app.data.repository

import androidx.lifecycle.LiveData
import com.balencio.app.data.db.*
import com.balencio.app.data.engine.CalcEngine
import com.balencio.app.data.model.*

class ResellerRepository(
    private val resellerDao: ResellerDao,
    private val orderDao: OrderDao,
    private val payoutDao: ResellerPayoutDao
) {
    fun getResellers(userId: Long): LiveData<List<Reseller>> = resellerDao.getResellersForUser(userId)
    fun getReseller(id: Long): LiveData<Reseller> = resellerDao.getResellerById(id)
    fun getOrdersForReseller(resellerId: Long): LiveData<List<Order>> = orderDao.getOrdersForReseller(resellerId)
    fun getPayouts(resellerId: Long): LiveData<List<ResellerPayout>> = payoutDao.getPayoutsForReseller(resellerId)
    fun getTotalPayouts(resellerId: Long): LiveData<Double> = payoutDao.getTotalPayouts(resellerId)

    suspend fun addReseller(reseller: Reseller): Long = resellerDao.insert(reseller)
    suspend fun deleteReseller(reseller: Reseller) = resellerDao.delete(reseller)

    suspend fun recordPayout(resellerId: Long, amount: Double) {
        payoutDao.insert(ResellerPayout(resellerId = resellerId, amountPaid = amount))
    }

    /**
     * Calculates payable profit for a reseller:
     * Only Received/Paid orders count. Tax + delivery come from reseller profit, not real amount.
     */
    suspend fun getResellerPayableProfit(resellerId: Long): Double {
        val orders = orderDao.getOrdersForResellerSync(resellerId)
        val collectedStatuses = setOf(OrderStatus.RECEIVED, OrderStatus.PAID)

        val netProfitsOnCollected = orders
            .filter { it.status in collectedStatuses }
            .map { CalcEngine.resellerNetProfitOnOrder(it) }

        val totalPayouts = payoutDao.getTotalPayoutsSync(resellerId)
        return CalcEngine.resellerPayableProfit(netProfitsOnCollected, totalPayouts)
    }

    /** Pending profit (Dispatched orders only — not yet payable) */
    suspend fun getResellerPendingProfit(resellerId: Long): Double {
        val orders = orderDao.getOrdersForResellerSync(resellerId)
        return orders
            .filter { it.status == OrderStatus.DISPATCHED }
            .sumOf { CalcEngine.resellerNetProfitOnOrder(it) }
    }

    suspend fun getResellersSync(userId: Long): List<Reseller> =
        resellerDao.getResellersForUserSync(userId)
}
