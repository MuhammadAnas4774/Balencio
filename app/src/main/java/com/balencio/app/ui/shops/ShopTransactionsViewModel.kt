package com.balencio.app.ui.shops

import android.content.Context
import androidx.lifecycle.*
import com.balencio.app.data.db.BalencioDatabase
import com.balencio.app.data.model.Purchase
import com.balencio.app.data.model.ShopPayment
import com.balencio.app.data.repository.ShopRepository
import java.util.Calendar

class ShopTransactionsViewModel(
    private val repo: ShopRepository,
    val shopId: Long,
    val transactionType: Int
) : ViewModel() {

    val purchases: LiveData<List<Purchase>> = repo.getPurchases(shopId)
    val payments: LiveData<List<ShopPayment>> = repo.getPayments(shopId)

    /** null = show all; non-null = show only items on that day (UTC midnight ms) */
    val selectedDate = MutableLiveData<Long?>(null)

    val filteredPurchases: LiveData<List<Purchase>> = MediatorLiveData<List<Purchase>>().apply {
        fun update() {
            val list = purchases.value ?: return
            val date = selectedDate.value
            value = if (date == null) list
            else {
                val cal = Calendar.getInstance().apply { timeInMillis = date }
                val yy = cal.get(Calendar.YEAR)
                val mm = cal.get(Calendar.MONTH)
                val dd = cal.get(Calendar.DAY_OF_MONTH)
                list.filter {
                    val c = Calendar.getInstance().apply { timeInMillis = it.dateCreated }
                    c.get(Calendar.YEAR) == yy && c.get(Calendar.MONTH) == mm && c.get(Calendar.DAY_OF_MONTH) == dd
                }
            }
        }
        addSource(purchases) { update() }
        addSource(selectedDate) { update() }
    }

    val filteredPayments: LiveData<List<ShopPayment>> = MediatorLiveData<List<ShopPayment>>().apply {
        fun update() {
            val list = payments.value ?: return
            val date = selectedDate.value
            value = if (date == null) list
            else {
                val cal = Calendar.getInstance().apply { timeInMillis = date }
                val yy = cal.get(Calendar.YEAR)
                val mm = cal.get(Calendar.MONTH)
                val dd = cal.get(Calendar.DAY_OF_MONTH)
                list.filter {
                    val c = Calendar.getInstance().apply { timeInMillis = it.datePaid }
                    c.get(Calendar.YEAR) == yy && c.get(Calendar.MONTH) == mm && c.get(Calendar.DAY_OF_MONTH) == dd
                }
            }
        }
        addSource(payments) { update() }
        addSource(selectedDate) { update() }
    }

    class Factory(private val ctx: Context, private val shopId: Long, private val transactionType: Int) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val db = BalencioDatabase.getDatabase(ctx)
            val repo = ShopRepository(db.shopDao(), db.purchaseDao(), db.shopPaymentDao())
            @Suppress("UNCHECKED_CAST") return ShopTransactionsViewModel(repo, shopId, transactionType) as T
        }
    }
}
