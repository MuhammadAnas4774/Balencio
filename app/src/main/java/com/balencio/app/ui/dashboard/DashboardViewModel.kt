package com.balencio.app.ui.dashboard

import android.content.Context
import androidx.lifecycle.*
import com.balencio.app.data.db.BalencioDatabase
import com.balencio.app.data.engine.CalcEngine
import com.balencio.app.data.repository.OrderRepository
import com.balencio.app.data.repository.ResellerRepository
import com.balencio.app.data.repository.ShopRepository

class DashboardViewModel(
    private val shopRepo: ShopRepository,
    private val orderRepo: OrderRepository,
    private val resellerRepo: ResellerRepository,
    private val userId: Long
) : ViewModel() {

    val totalParcels: LiveData<Int> = orderRepo.getTotalParcels(userId)
    val dispatched: LiveData<Int> = orderRepo.getParcelsByStatus(userId, "DISPATCHED")
    val received: LiveData<Int> = orderRepo.getParcelsByStatus(userId, "RECEIVED")
    val returned: LiveData<Int> = orderRepo.getParcelsByStatus(userId, "RETURN")
    val paid: LiveData<Int> = orderRepo.getParcelsByStatus(userId, "PAID")

    val totalPayableToShops: LiveData<Double> = shopRepo.getTotalPayableToShops(userId)
    val expectedReceivable: LiveData<Double> = orderRepo.getExpectedReceivable(userId)
    val alreadyCollected: LiveData<Double> = orderRepo.getAlreadyCollected(userId)

    // Total reseller profit owed — aggregated across all resellers
    val totalResellerProfitOwed: LiveData<Double> = resellerRepo.getResellers(userId).switchMap { resellers ->
        MutableLiveData<Double>().also { liveData ->
            val profits = mutableListOf<Double>()
            if (resellers.isEmpty()) { liveData.value = 0.0; return@also }
            // Sum payable profit across all resellers via suspend
            androidx.lifecycle.liveData {
                var total = 0.0
                resellers.forEach { total += resellerRepo.getResellerPayableProfit(it.id) }
                emit(total)
            }.observeForever { liveData.value = it }
        }
    }

    val netBusinessPosition: LiveData<Double> = MediatorLiveData<Double>().apply {
        fun recalc() {
            val collected = alreadyCollected.value ?: 0.0
            val expected = expectedReceivable.value ?: 0.0
            val shops = totalPayableToShops.value ?: 0.0
            val resellers = totalResellerProfitOwed.value ?: 0.0
            value = CalcEngine.netBusinessPosition(collected, expected, shops, resellers)
        }
        addSource(alreadyCollected) { recalc() }
        addSource(expectedReceivable) { recalc() }
        addSource(totalPayableToShops) { recalc() }
        addSource(totalResellerProfitOwed) { recalc() }
    }

    class Factory(private val ctx: Context, private val userId: Long) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val db = BalencioDatabase.getDatabase(ctx)
            val shopRepo = ShopRepository(db.shopDao(), db.purchaseDao(), db.shopPaymentDao())
            val orderRepo = OrderRepository(db.orderDao())
            val resellerRepo = ResellerRepository(db.resellerDao(), db.orderDao(), db.resellerPayoutDao())
            @Suppress("UNCHECKED_CAST") return DashboardViewModel(shopRepo, orderRepo, resellerRepo, userId) as T
        }
    }
}
