package com.balencio.app.ui.dashboard

import android.content.Context
import androidx.lifecycle.*
import com.balencio.app.data.db.BalencioDatabase
import com.balencio.app.data.db.UserDao
import com.balencio.app.data.engine.CalcEngine
import com.balencio.app.data.model.User
import com.balencio.app.data.repository.OrderRepository
import com.balencio.app.data.repository.ResellerRepository
import com.balencio.app.data.repository.ShopRepository
import kotlinx.coroutines.launch

class DashboardViewModel(
    private val shopRepo: ShopRepository,
    private val orderRepo: OrderRepository,
    private val resellerRepo: ResellerRepository,
    private val userDao: UserDao,
    private val userId: Long
) : ViewModel() {

    // ── User Profile ─────────────────────────────────────────────────────────
    private val _user = MutableLiveData<User?>()
    val user: LiveData<User?> = _user

    init {
        viewModelScope.launch {
            _user.value = userDao.findById(userId)
        }
    }

    // ── Financial Metrics ─────────────────────────────────────────────────────
    val totalPayableToShops: LiveData<Double> = shopRepo.getTotalPayableToShops(userId)

    val totalResellerProfitOwed: LiveData<Double> = resellerRepo.getResellers(userId).switchMap { resellers ->
        MutableLiveData<Double>().also { liveData ->
            if (resellers.isEmpty()) { liveData.value = 0.0; return@also }
            viewModelScope.launch {
                var total = 0.0
                resellers.forEach { total += resellerRepo.getResellerPayableProfit(it.id) }
                liveData.postValue(total)
            }
        }
    }

    val totalDebt: LiveData<Double> = MediatorLiveData<Double>().apply {
        fun recalc() {
            val shops = totalPayableToShops.value ?: 0.0
            val resellers = totalResellerProfitOwed.value ?: 0.0
            value = shops + resellers
        }
        addSource(totalPayableToShops) { recalc() }
        addSource(totalResellerProfitOwed) { recalc() }
    }

    class Factory(private val ctx: Context, private val userId: Long) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val db = BalencioDatabase.getDatabase(ctx)
            val shopRepo = ShopRepository(db.shopDao(), db.purchaseDao(), db.shopPaymentDao())
            val orderRepo = OrderRepository(db.orderDao())
            val resellerRepo = ResellerRepository(db.resellerDao(), db.orderDao(), db.resellerPayoutDao())
            @Suppress("UNCHECKED_CAST")
            return DashboardViewModel(shopRepo, orderRepo, resellerRepo, db.userDao(), userId) as T
        }
    }
}
