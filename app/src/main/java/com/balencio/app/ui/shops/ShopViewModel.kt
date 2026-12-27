package com.balencio.app.ui.shops

import android.content.Context
import androidx.lifecycle.*
import com.balencio.app.data.db.BalencioDatabase
import com.balencio.app.data.model.*
import com.balencio.app.data.repository.ShopRepository
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch

class ShopViewModel(private val repo: ShopRepository, private val userId: Long) : ViewModel() {

    val balances: LiveData<List<ShopBalance>> = repo.observeBalances(userId)

    // Saving finishes even when the screen closes straight away.
    fun addShop(name: String, phone: String, account: String, initialBalance: Double = 0.0) = viewModelScope.launch(NonCancellable) {
        repo.save(Shop(userId = userId, shopName = name, phoneNumber = phone, accountNumber = account), initialBalance)
    }

    class Factory(private val ctx: Context, private val userId: Long) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val db = BalencioDatabase.getDatabase(ctx)
            val repo = ShopRepository(db.shopDao(), db.purchaseDao(), db.shopPaymentDao())
            @Suppress("UNCHECKED_CAST") return ShopViewModel(repo, userId) as T
        }
    }
}
