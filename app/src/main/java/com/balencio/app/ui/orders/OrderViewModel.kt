package com.balencio.app.ui.orders

import android.content.Context
import androidx.lifecycle.*
import com.balencio.app.data.db.BalencioDatabase
import com.balencio.app.data.model.*
import com.balencio.app.data.repository.OrderRepository
import com.balencio.app.data.repository.ResellerRepository
import kotlinx.coroutines.launch

class OrderViewModel(
    private val repo: OrderRepository,
    private val resellerRepo: ResellerRepository,
    private val userId: Long
) : ViewModel() {

    val orders: LiveData<List<Order>> = repo.getOrders(userId)
    val resellers: LiveData<List<Reseller>> = resellerRepo.getResellers(userId)

    // Filter state
    private val _statusFilter = MutableLiveData<String?>(null)
    private val _fromDate = MutableLiveData<Long?>(null)
    private val _toDate = MutableLiveData<Long?>(null)
    private val _resellerFilter = MutableLiveData<Long?>(null)

    val filteredOrders: LiveData<List<Order>> = MediatorLiveData<List<Order>>().apply {
        fun reload() {
            removeSource(orders)
            val filtered = repo.getFilteredOrders(
                userId, _statusFilter.value, _fromDate.value, _toDate.value, _resellerFilter.value
            )
            addSource(filtered) { value = it }
        }
        addSource(_statusFilter) { reload() }
        addSource(_fromDate) { reload() }
        addSource(_toDate) { reload() }
        addSource(_resellerFilter) { reload() }
        reload()
    }

    val subtotal: LiveData<Double> = filteredOrders.map { list ->
        list.sumOf { it.netAmount }
    }

    fun setStatusFilter(status: String?) { _statusFilter.value = status }
    fun setDateRange(from: Long?, to: Long?) { _fromDate.value = from; _toDate.value = to }
    fun setResellerFilter(id: Long?) { _resellerFilter.value = id }

    fun addOrder(
        trackingId: String, orderDate: Long, weightKg: Double,
        parcelAmount: Double, dispatchedBy: DispatchedByType,
        resellerId: Long?, realAmount: Double?
    ) = viewModelScope.launch {
        repo.addOrder(userId, trackingId, orderDate, weightKg, parcelAmount,
            dispatchedBy, resellerId, realAmount)
    }

    fun updateStatus(orderId: Long, status: OrderStatus) = viewModelScope.launch {
        repo.updateStatus(orderId, status)
    }

    fun deleteOrder(order: Order) = viewModelScope.launch { repo.deleteOrder(order) }

    class Factory(private val ctx: Context, private val userId: Long) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val db = BalencioDatabase.getDatabase(ctx)
            val orderRepo = OrderRepository(db.orderDao())
            val resellerRepo = ResellerRepository(db.resellerDao(), db.orderDao(), db.resellerPayoutDao())
            @Suppress("UNCHECKED_CAST") return OrderViewModel(orderRepo, resellerRepo, userId) as T
        }
    }
}
