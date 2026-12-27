package com.balencio.app.ui.resellers

import android.content.Context
import androidx.lifecycle.*
import com.balencio.app.data.db.BalencioDatabase
import com.balencio.app.data.model.*
import com.balencio.app.data.repository.ResellerRepository
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch

class ResellerDetailViewModel(
    private val repo: ResellerRepository,
    private val userId: Long,
    private val resellerId: Long
) : ViewModel() {

    val balance: LiveData<ResellerBalance?> = repo.observeBalance(userId, resellerId)
    val allOrders: LiveData<List<Order>> = repo.getOrdersForReseller(resellerId)

    /** Delivered or returned: these already count. */
    val collectedOrders: LiveData<List<Order>> = allOrders.map { list -> list.filter { it.status != OrderStatus.DISPATCHED } }
    val pendingOrders: LiveData<List<Order>> = allOrders.map { list -> list.filter { it.status == OrderStatus.DISPATCHED } }

    fun settlePayout(amount: Double) = viewModelScope.launch(NonCancellable) { repo.recordPayout(resellerId, amount) }

    class Factory(private val ctx: Context, private val userId: Long, private val resellerId: Long) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val db = BalencioDatabase.getDatabase(ctx)
            val repo = ResellerRepository(db.resellerDao(), db.orderDao(), db.resellerPayoutDao())
            @Suppress("UNCHECKED_CAST") return ResellerDetailViewModel(repo, userId, resellerId) as T
        }
    }
}
