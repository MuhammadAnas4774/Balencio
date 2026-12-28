package com.balencio.app.data.repository

import androidx.lifecycle.LiveData
import com.balencio.app.data.db.OrderDao
import com.balencio.app.data.engine.CalcEngine
import com.balencio.app.data.model.*

class OrderRepository(private val orderDao: OrderDao) {

    fun observeRows(userId: Long, filter: OrderFilter): LiveData<List<OrderRow>> = orderDao.observeRows(
        userId, filter.status?.name, filter.from, filter.to, filter.resellerId, filter.search.trim()
    )

    fun observeRow(orderId: Long): LiveData<OrderRow?> = orderDao.observeRow(orderId)

    fun observeTotals(userId: Long): LiveData<OrderTotals> = orderDao.observeTotals(userId)

    suspend fun find(orderId: Long): Order? = orderDao.getOrderByIdSync(orderId)

    /** The parcel that already has this tracking number, if there is one. */
    suspend fun findSame(userId: Long, tracking: String): Long? = orderDao.findSameTracking(userId, tracking, 0)

    /** Adds the parcel when its id is 0, otherwise changes it. The stored amounts are worked out here. */
    suspend fun save(order: Order): SaveResult {
        orderDao.findSameTracking(order.userId, order.trackingId, order.id)?.let { return SaveResult.Duplicate(it) }
        val priced = priced(order)
        if (order.id == 0L) return SaveResult.Saved(orderDao.insert(priced))
        orderDao.update(priced)
        return SaveResult.Saved(order.id)
    }

    /** For returns use [markReturned], which also needs to know who pays. */
    suspend fun setStatus(orderId: Long, status: OrderStatus) {
        require(status != OrderStatus.RETURN) { "Use markReturned" }
        val order = find(orderId) ?: return
        orderDao.update(priced(order.copy(status = status)))
    }

    suspend fun markReturned(orderId: Long, payer: ReturnPayer, amount: Double) {
        require(amount >= 0) { "A return cannot cost less than nothing" }
        val order = find(orderId) ?: return
        orderDao.update(priced(order.copy(status = OrderStatus.RETURN, returnPaidBy = payer, returnCharge = amount)))
    }

    /** Undoes a change of status, back to exactly what was saved before. */
    suspend fun putBack(before: Order) = orderDao.update(before)

    suspend fun delete(order: Order) = orderDao.delete(order)

    /** Puts back a deleted parcel exactly as it was. */
    suspend fun restore(order: Order) { orderDao.insert(order) }

    private fun priced(order: Order): Order {
        val own = order.dispatchedByType == DispatchedByType.SELF
        val returned = order.status == OrderStatus.RETURN
        val delivery = CalcEngine.deliveryCharge(order.weightKg)
        val clean = order.copy(
            trackingId = order.trackingId.trim(),
            courier = order.courier?.trim()?.ifEmpty { null },
            resellerId = if (own) null else order.resellerId,
            realAmount = if (own) null else order.realAmount,
            deliveryCharge = delivery,
            taxAmount = CalcEngine.taxAmount(order.parcelAmount, order.status),
            isSettled = order.status == OrderStatus.PAID,
            returnPaidBy = when {
                !returned -> null
                own -> ReturnPayer.SELF
                else -> order.returnPaidBy ?: ReturnPayer.RESELLER
            },
            returnCharge = if (returned) order.returnCharge ?: delivery else null
        )
        return clean.copy(netAmount = CalcEngine.yourNetAmount(clean))
    }
}
