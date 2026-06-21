package com.balencio.app.ui.shops

import android.content.Context
import androidx.lifecycle.*
import com.balencio.app.data.db.BalencioDatabase
import com.balencio.app.data.model.*
import com.balencio.app.data.repository.ShopRepository
import kotlinx.coroutines.launch

class ShopDetailViewModel(private val repo: ShopRepository, private val shopId: Long) : ViewModel() {

    val shop: LiveData<Shop> = repo.getShop(shopId)
    val purchases: LiveData<List<Purchase>> = repo.getPurchases(shopId)
    val payments: LiveData<List<ShopPayment>> = repo.getPayments(shopId)
    val totalPurchases: LiveData<Double> = repo.getTotalPurchases(shopId)
    val totalPayments: LiveData<Double> = repo.getTotalPayments(shopId)

    val balance: LiveData<Double> = MediatorLiveData<Double>().apply {
        fun recalc() {
            val p = totalPurchases.value ?: 0.0
            val pay = totalPayments.value ?: 0.0
            value = p - pay
        }
        addSource(totalPurchases) { recalc() }
        addSource(totalPayments) { recalc() }
    }

    fun addPurchase(name: String, qty: Int, amount: Double) = viewModelScope.launch {
        repo.addPurchase(Purchase(shopId = shopId, productName = name, quantity = qty, totalAmount = amount))
    }

    fun recordPayment(amount: Double, datePaid: Long = System.currentTimeMillis()) = viewModelScope.launch {
        repo.recordPayment(shopId, amount, datePaid)
    }

    fun deleteShop(onDeleted: () -> Unit) = viewModelScope.launch {
        shop.value?.let { repo.deleteShop(it) }
        onDeleted()
    }

    class Factory(private val ctx: Context, private val shopId: Long) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val db = BalencioDatabase.getDatabase(ctx)
            val repo = ShopRepository(db.shopDao(), db.purchaseDao(), db.shopPaymentDao())
            @Suppress("UNCHECKED_CAST") return ShopDetailViewModel(repo, shopId) as T
        }
    }
}
