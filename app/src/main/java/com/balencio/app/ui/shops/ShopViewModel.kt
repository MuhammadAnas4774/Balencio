package com.balencio.app.ui.shops

import android.content.Context
import androidx.lifecycle.*
import com.balencio.app.data.db.BalencioDatabase
import com.balencio.app.data.model.*
import com.balencio.app.data.repository.ShopRepository
import kotlinx.coroutines.launch

class ShopViewModel(private val repo: ShopRepository, private val userId: Long) : ViewModel() {

    val shops: LiveData<List<Shop>> = repo.getShops(userId)
    val totalPayableToShops: LiveData<Double> = repo.getTotalPayableToShops(userId)

    fun addShop(name: String, phone: String, account: String, initialBalance: Double = 0.0) = viewModelScope.launch {
        val shopId = repo.addShop(Shop(userId = userId, shopName = name, phoneNumber = phone, accountNumber = account))
        if (initialBalance > 0.0) {
            repo.addPurchase(Purchase(shopId = shopId, productName = "Opening Balance", quantity = 1, totalAmount = initialBalance))
        }
    }

    fun deleteShop(shop: Shop) = viewModelScope.launch { repo.deleteShop(shop) }

    suspend fun getShopBalance(shopId: Long): Double = repo.getShopBalance(shopId)

    class Factory(private val ctx: Context, private val userId: Long) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val db = BalencioDatabase.getDatabase(ctx)
            val repo = ShopRepository(db.shopDao(), db.purchaseDao(), db.shopPaymentDao())
            @Suppress("UNCHECKED_CAST") return ShopViewModel(repo, userId) as T
        }
    }
}
