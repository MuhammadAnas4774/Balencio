package com.balencio.app.ui.resellers

import android.content.Context
import androidx.lifecycle.*
import com.balencio.app.data.db.BalencioDatabase
import com.balencio.app.data.engine.CalcEngine
import com.balencio.app.data.model.*
import com.balencio.app.data.repository.ResellerRepository
import kotlinx.coroutines.launch

class ResellerDetailViewModel(
    private val repo: ResellerRepository,
    private val resellerId: Long
) : ViewModel() {

    val reseller: LiveData<Reseller> = repo.getReseller(resellerId)
    val allOrders: LiveData<List<Order>> = repo.getOrdersForReseller(resellerId)
    val payouts: LiveData<List<ResellerPayout>> = repo.getPayouts(resellerId)
    val totalPayouts: LiveData<Double> = repo.getTotalPayouts(resellerId)

    /** Received/Paid orders — counts toward payable profit */
    val collectedOrders: LiveData<List<Order>> = allOrders.map { list ->
        list.filter { it.status == OrderStatus.RECEIVED || it.status == OrderStatus.PAID }
    }

    /** Dispatched orders — pending, not yet payable */
    val pendingOrders: LiveData<List<Order>> = allOrders.map { list ->
        list.filter { it.status == OrderStatus.DISPATCHED }
    }

    /** Payable profit = net profit on collected orders − payouts already given */
    val payableProfit: LiveData<Double> = MediatorLiveData<Double>().apply {
        fun recalc() {
            val collected = collectedOrders.value ?: emptyList()
            val paid = totalPayouts.value ?: 0.0
            val profits = collected.map { CalcEngine.resellerNetProfitOnOrder(it) }
            value = CalcEngine.resellerPayableProfit(profits, paid)
        }
        addSource(collectedOrders) { recalc() }
        addSource(totalPayouts) { recalc() }
    }

    /** Expected pending profit (not yet payable) */
    val pendingProfit: LiveData<Double> = pendingOrders.map { list ->
        list.sumOf { CalcEngine.resellerNetProfitOnOrder(it) }
    }

    fun settlePayout(amount: Double) = viewModelScope.launch {
        repo.recordPayout(resellerId, amount)
    }

    class Factory(private val ctx: Context, private val resellerId: Long) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val db = BalencioDatabase.getDatabase(ctx)
            val repo = ResellerRepository(db.resellerDao(), db.orderDao(), db.resellerPayoutDao())
            @Suppress("UNCHECKED_CAST") return ResellerDetailViewModel(repo, resellerId) as T
        }
    }
}
