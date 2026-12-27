package com.balencio.app.ui.resellers

import android.content.Context
import androidx.lifecycle.*
import com.balencio.app.data.db.BalencioDatabase
import com.balencio.app.data.model.*
import com.balencio.app.data.repository.ResellerRepository
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch

class ResellerViewModel(
    private val repo: ResellerRepository,
    private val userId: Long
) : ViewModel() {

    val balances: LiveData<List<ResellerBalance>> = repo.observeBalances(userId)

    fun addReseller(name: String, phone: String, account: String, address: String) = viewModelScope.launch(NonCancellable) {
        repo.save(Reseller(userId = userId, name = name, phoneNumber = phone,
            accountNumber = account, address = address))
    }

    fun deleteReseller(reseller: Reseller) = viewModelScope.launch { repo.deleteReseller(reseller) }

    class Factory(private val ctx: Context, private val userId: Long) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val db = BalencioDatabase.getDatabase(ctx)
            val repo = ResellerRepository(db.resellerDao(), db.orderDao(), db.resellerPayoutDao())
            @Suppress("UNCHECKED_CAST") return ResellerViewModel(repo, userId) as T
        }
    }
}
