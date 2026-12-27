package com.balencio.app.data.repository

import androidx.lifecycle.LiveData
import androidx.lifecycle.MediatorLiveData
import androidx.lifecycle.map
import com.balencio.app.data.db.*
import com.balencio.app.data.engine.CalcEngine
import com.balencio.app.data.model.*

class ResellerRepository(
    private val resellerDao: ResellerDao,
    private val orderDao: OrderDao,
    private val payoutDao: ResellerPayoutDao
) {
    fun getResellers(userId: Long): LiveData<List<Reseller>> = resellerDao.getResellersForUser(userId)
    fun getOrdersForReseller(resellerId: Long): LiveData<List<Order>> = orderDao.getOrdersForReseller(resellerId)
    fun getPayouts(resellerId: Long): LiveData<List<ResellerPayout>> = payoutDao.getPayoutsForReseller(resellerId)

    suspend fun find(id: Long): Reseller? = resellerDao.getResellerByIdSync(id)

    /** Most owed first. Changes by itself when a reseller, parcel or payment changes. */
    fun observeBalances(userId: Long): LiveData<List<ResellerBalance>> {
        val resellers = resellerDao.getResellersForUser(userId)
        val orders = orderDao.observeResellerOrders(userId)
        val payouts = payoutDao.observeForUser(userId)
        return MediatorLiveData<List<ResellerBalance>>().apply {
            fun update() {
                val ordersBy = (orders.value ?: return).groupBy { it.resellerId }
                val payoutsBy = (payouts.value ?: return).groupBy { it.resellerId }
                value = (resellers.value ?: return).map { reseller ->
                    val theirs = ordersBy[reseller.id].orEmpty()
                    ResellerBalance(
                        reseller = reseller,
                        earned = CalcEngine.resellerEarned(theirs),
                        paidOut = payoutsBy[reseller.id].orEmpty().sumOf { it.amountPaid },
                        onTheWay = CalcEngine.resellerOnTheWay(theirs),
                        parcels = theirs.size
                    )
                }.sortedWith(compareByDescending<ResellerBalance> { it.owed }.thenBy { it.reseller.name.lowercase() })
            }
            addSource(resellers) { update() }
            addSource(orders) { update() }
            addSource(payouts) { update() }
        }
    }

    fun observeBalance(userId: Long, resellerId: Long): LiveData<ResellerBalance?> =
        observeBalances(userId).map { list -> list.find { it.reseller.id == resellerId } }

    suspend fun save(reseller: Reseller): SaveResult {
        val clean = reseller.copy(
            name = reseller.name.trim(),
            phoneNumber = reseller.phoneNumber.trim(),
            accountNumber = reseller.accountNumber.trim(),
            address = reseller.address.trim()
        )
        if (reseller.id == 0L) return SaveResult.Saved(resellerDao.insert(clean))
        resellerDao.update(clean)
        return SaveResult.Saved(reseller.id)
    }

    /** Their payments go too. Their parcels stay, with no reseller named. */
    suspend fun deleteReseller(reseller: Reseller) = resellerDao.delete(reseller)

    suspend fun recordPayout(resellerId: Long, amount: Double, datePaid: Long = System.currentTimeMillis()): Long =
        payoutDao.insert(ResellerPayout(resellerId = resellerId, amountPaid = amount, datePaid = datePaid))

    suspend fun findPayout(id: Long): ResellerPayout? = payoutDao.findById(id)
    suspend fun updatePayout(payout: ResellerPayout) = payoutDao.update(payout)
    suspend fun deletePayout(payout: ResellerPayout) = payoutDao.delete(payout)
    suspend fun restorePayout(payout: ResellerPayout) { payoutDao.insert(payout) }
}
