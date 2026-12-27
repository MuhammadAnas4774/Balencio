package com.balencio.app.ui.orders

import com.balencio.app.data.engine.CalcEngine
import android.content.Context
import androidx.lifecycle.*
import com.balencio.app.data.db.BalencioDatabase
import com.balencio.app.data.model.*
import com.balencio.app.data.repository.OrderRepository
import com.balencio.app.data.repository.ResellerRepository
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch

class OrderViewModel(
    private val repo: OrderRepository,
    private val resellerRepo: ResellerRepository,
    private val userId: Long
) : ViewModel() {

    private val _filter = MutableLiveData(OrderFilter())
    val filter: LiveData<OrderFilter> = _filter

    /** switchMap drops the old list as soon as the filter changes, so a late answer cannot replace a newer one. */
    val rows: LiveData<List<OrderRow>> = _filter.switchMap { repo.observeRows(userId, it) }
    val total: LiveData<Double> = rows.map { list -> list.sumOf { it.order.netAmount } }
    val resellers: LiveData<List<Reseller>> = resellerRepo.getResellers(userId)

    fun changeFilter(change: (OrderFilter) -> OrderFilter) {
        val now = _filter.value ?: OrderFilter()
        val next = change(now)
        if (next != now) _filter.value = next
    }

    fun observeOrder(id: Long): LiveData<OrderRow?> = repo.observeRow(id)

    // Saving finishes even when the screen closes straight away.
    fun addOrder(
        trackingId: String, orderDate: Long, weightKg: Double,
        parcelAmount: Double, dispatchedBy: DispatchedByType,
        resellerId: Long?, realAmount: Double?
    ) = viewModelScope.launch(NonCancellable) {
        repo.save(Order(userId = userId, trackingId = trackingId, orderDate = orderDate, weightKg = weightKg,
            parcelAmount = parcelAmount, dispatchedByType = dispatchedBy, resellerId = resellerId, realAmount = realAmount))
    }

    fun updateStatus(order: Order, status: OrderStatus) = viewModelScope.launch(NonCancellable) {
        if (status == OrderStatus.RETURN) {
            repo.markReturned(order.id, CalcEngine.defaultReturnPayer(order.dispatchedByType), order.deliveryCharge)
        } else {
            repo.setStatus(order.id, status)
        }
    }

    class Factory(private val ctx: Context, private val userId: Long) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val db = BalencioDatabase.getDatabase(ctx)
            val orderRepo = OrderRepository(db.orderDao())
            val resellerRepo = ResellerRepository(db.resellerDao(), db.orderDao(), db.resellerPayoutDao())
            @Suppress("UNCHECKED_CAST") return OrderViewModel(orderRepo, resellerRepo, userId) as T
        }
    }
}
