package com.balencio.app.data.repository

import androidx.lifecycle.LiveData
import com.balencio.app.data.db.OrderDao
import com.balencio.app.data.engine.CalcEngine
import com.balencio.app.data.model.*

class OrderRepository(private val orderDao: OrderDao) {

    fun getOrders(userId: Long): LiveData<List<Order>> = orderDao.getOrdersForUser(userId)

    fun getFilteredOrders(
        userId: Long, status: String? = null,
        fromDate: Long? = null, toDate: Long? = null,
        resellerId: Long? = null
    ): LiveData<List<Order>> =
        orderDao.getFilteredOrders(userId, status, fromDate, toDate, resellerId)

    fun getOrder(orderId: Long): LiveData<Order> = orderDao.getOrderById(orderId)
    fun getExpectedReceivable(userId: Long): LiveData<Double> = orderDao.getExpectedReceivable(userId)
    fun getAlreadyCollected(userId: Long): LiveData<Double> = orderDao.getAlreadyCollected(userId)
    fun getTotalParcels(userId: Long): LiveData<Int> = orderDao.getTotalParcels(userId)
    fun getParcelsByStatus(userId: Long, status: String): LiveData<Int> = orderDao.getParcelsByStatus(userId, status)
    fun getOrdersForReseller(resellerId: Long): LiveData<List<Order>> = orderDao.getOrdersForReseller(resellerId)

    suspend fun addOrder(
        userId: Long, trackingId: String, orderDate: Long,
        weightKg: Double, parcelAmount: Double,
        dispatchedByType: DispatchedByType, resellerId: Long?,
        realAmount: Double?, status: OrderStatus = OrderStatus.DISPATCHED
    ): Long {
        val delivery = CalcEngine.deliveryCharge(weightKg)
        val tax = CalcEngine.taxAmount(parcelAmount, status)
        val net = CalcEngine.yourNetAmount(
            Order(
                userId = userId, trackingId = trackingId, orderDate = orderDate,
                weightKg = weightKg, parcelAmount = parcelAmount,
                dispatchedByType = dispatchedByType, resellerId = resellerId,
                realAmount = realAmount, deliveryCharge = delivery,
                taxAmount = tax, status = status
            )
        )
        val order = Order(
            userId = userId, trackingId = trackingId, orderDate = orderDate,
            weightKg = weightKg, parcelAmount = parcelAmount,
            dispatchedByType = dispatchedByType, resellerId = resellerId,
            realAmount = realAmount, deliveryCharge = delivery,
            taxAmount = tax, netAmount = net, status = status
        )
        return orderDao.insert(order)
    }

    suspend fun updateStatus(orderId: Long, newStatus: OrderStatus) {
        val order = orderDao.getOrderByIdSync(orderId) ?: return
        val delivery = CalcEngine.deliveryCharge(order.weightKg)
        val tax = CalcEngine.taxAmount(order.parcelAmount, newStatus)
        val net = CalcEngine.yourNetAmount(order.copy(status = newStatus, taxAmount = tax, deliveryCharge = delivery))
        orderDao.update(
            order.copy(
                status = newStatus,
                taxAmount = tax,
                deliveryCharge = delivery,
                netAmount = net,
                isSettled = newStatus == OrderStatus.PAID
            )
        )
    }

    suspend fun deleteOrder(order: Order) = orderDao.delete(order)
}
