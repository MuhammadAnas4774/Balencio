package com.balencio.app.ui.shops

import android.content.Context
import androidx.lifecycle.*
import com.balencio.app.data.db.BalencioDatabase
import com.balencio.app.data.model.*
import com.balencio.app.data.repository.ShopRepository
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch

class ShopDetailViewModel(private val repo: ShopRepository, private val shopId: Long) : ViewModel() {

    private val shopBalance: LiveData<ShopBalance?> = repo.observeBalance(shopId)
    val shop: LiveData<Shop?> = shopBalance.map { it?.shop }
    val purchases: LiveData<List<Purchase>> = repo.getPurchases(shopId)
    val payments: LiveData<List<ShopPayment>> = repo.getPayments(shopId)
    val totalPurchases: LiveData<Double> = shopBalance.map { it?.bought ?: 0.0 }
    val totalPayments: LiveData<Double> = shopBalance.map { it?.paid ?: 0.0 }
    val balance: LiveData<Double> = shopBalance.map { it?.owed ?: 0.0 }

    fun addPurchase(name: String, qty: Int, amount: Double) = viewModelScope.launch(NonCancellable) {
        repo.savePurchase(Purchase(shopId = shopId, productName = name, quantity = qty, totalAmount = amount))
    }

    fun recordPayment(amount: Double, datePaid: Long = System.currentTimeMillis()) = viewModelScope.launch(NonCancellable) {
        repo.recordPayment(shopId, amount, datePaid)
    }

    fun deleteShop(onDeleted: () -> Unit) = viewModelScope.launch {
        repo.find(shopId)?.let { repo.deleteShop(it) }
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
