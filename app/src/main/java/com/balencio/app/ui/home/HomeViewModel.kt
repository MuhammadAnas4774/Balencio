package com.balencio.app.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.asFlow
import androidx.lifecycle.asLiveData
import com.balencio.app.data.Repos
import com.balencio.app.data.engine.CalcEngine
import com.balencio.app.data.model.OrderTotals
import com.balencio.app.data.model.ResellerBalance
import com.balencio.app.data.model.ShopBalance
import com.balencio.app.ui.kit.isOwed
import kotlinx.coroutines.flow.combine

enum class PayeeKind { SHOP, RESELLER }

data class Payee(val kind: PayeeKind, val id: Long, val name: String, val owed: Double)

data class HomeState(
    val name: String,
    val totals: OrderTotals,
    val bought: Double,
    val shops: List<ShopBalance>,
    val resellers: List<ResellerBalance>
) {
    val ahead: Double get() = CalcEngine.aheadBy(totals.kept, bought)
    val isNew: Boolean get() = totals.parcels == 0 && shops.isEmpty() && resellers.isEmpty()

    /** Everyone with a balance, most owed first. Below zero means they owe you. */
    val payees: List<Payee> = (
        shops.map { Payee(PayeeKind.SHOP, it.shop.id, it.shop.shopName, it.owed) } +
            resellers.map { Payee(PayeeKind.RESELLER, it.reseller.id, it.reseller.name, it.owed) }
        ).sortedByDescending { it.owed }
    val toPay: List<Payee> = payees.filter { it.owed.isOwed }
    val oweYou: List<Payee> = payees.filter { (-it.owed).isOwed }.reversed()

    fun toPay(kind: PayeeKind) = toPay.filter { it.kind == kind }
}

/** Shared by Home, To pay and the breakdown, so they can never disagree. */
class HomeViewModel(app: Application) : AndroidViewModel(app) {
    private val repos = Repos(app)

    val state: LiveData<HomeState> = combine(
        repos.users.observe(repos.userId).asFlow(),
        repos.orders.observeTotals(repos.userId).asFlow(),
        repos.shops.observeTotalBought(repos.userId).asFlow(),
        repos.shops.observeBalances(repos.userId).asFlow(),
        repos.resellers.observeBalances(repos.userId).asFlow()
    ) { user, totals, bought, shops, resellers ->
        HomeState(user?.fullName.orEmpty(), totals, bought, shops, resellers)
    }.asLiveData()
}
