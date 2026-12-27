package com.balencio.app.ui.common

import android.app.Application
import android.os.Bundle
import android.view.View
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.asFlow
import androidx.lifecycle.asLiveData
import androidx.lifecycle.lifecycleScope
import com.balencio.app.R
import com.balencio.app.data.Repos
import com.balencio.app.data.engine.CalcEngine
import com.balencio.app.data.model.OrderStatus
import com.balencio.app.databinding.FragmentLedgerBinding
import com.balencio.app.databinding.ItemEntryBinding
import com.balencio.app.ui.home.PayeeKind
import com.balencio.app.ui.kit.DateRange
import com.balencio.app.ui.kit.DateRangeChip
import com.balencio.app.ui.kit.Dates
import com.balencio.app.ui.kit.Money
import com.balencio.app.ui.kit.Rows
import com.balencio.app.ui.kit.askToDelete
import com.balencio.app.ui.kit.isOwed
import com.balencio.app.ui.kit.label
import com.balencio.app.ui.kit.nav
import com.balencio.app.ui.kit.open
import com.balencio.app.ui.kit.showMenu
import com.balencio.app.ui.kit.snack
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlin.math.abs

enum class EntryKind { PURCHASE, PARCEL, PAYMENT }

/** One line of history. [status] is only on parcels. */
data class Entry(
    val kind: EntryKind, val id: Long, val title: String, val date: Long, val amount: Double, val status: OrderStatus? = null
)

data class Ledger(
    val name: String, val owed: Double, val first: Double, val second: Double, val onTheWay: Double, val entries: List<Entry>
) {
    val payments = entries.count { it.kind == EntryKind.PAYMENT }
    val others = entries.size - payments
}

class LedgerViewModel(app: Application, private val state: SavedStateHandle) : AndroidViewModel(app) {
    val repos = Repos(app)
    private val shopId: Long? = state["shopId"]
    val kind = if (shopId != null) PayeeKind.SHOP else PayeeKind.RESELLER
    val id: Long = shopId ?: state["resellerId"] ?: -1L

    /** Null once the shop or reseller is deleted. */
    val ledger: LiveData<Ledger?> = if (kind == PayeeKind.SHOP) shop() else reseller()

    var range: DateRange?
        get() {
            return DateRange(state.get<Long>("from") ?: return null, state.get<Long>("to") ?: return null)
        }
        set(value) { state["from"] = value?.from; state["to"] = value?.to }

    private fun shop() = combine(
        repos.shops.observeBalance(id).asFlow(), repos.shops.getPurchases(id).asFlow(), repos.shops.getPayments(id).asFlow()
    ) { shop, purchases, payments ->
        shop ?: return@combine null
        val entries = purchases.map { Entry(EntryKind.PURCHASE, it.id, title(it.productName, it.quantity), it.dateCreated, it.totalAmount) } +
            payments.map { Entry(EntryKind.PAYMENT, it.id, "", it.datePaid, -it.amountPaid) }
        Ledger(shop.shop.shopName, shop.owed, shop.bought, shop.paid, 0.0, entries.sortedByDescending { it.date })
    }.asLiveData()

    private fun reseller() = combine(
        repos.resellers.observeBalance(repos.userId, id).asFlow(),
        repos.resellers.getOrdersForReseller(id).asFlow(), repos.resellers.getPayouts(id).asFlow()
    ) { reseller, orders, payouts ->
        reseller ?: return@combine null
        val entries = orders.map {
            Entry(EntryKind.PARCEL, it.id, it.trackingId, it.orderDate, CalcEngine.resellerNetProfitOnOrder(it), it.status)
        } + payouts.map { Entry(EntryKind.PAYMENT, it.id, "", it.datePaid, -it.amountPaid) }
        Ledger(
            reseller.reseller.name, reseller.owed, reseller.earned, reseller.paidOut, reseller.onTheWay,
            entries.sortedByDescending { it.date }
        )
    }.asLiveData()

    private fun title(product: String, quantity: Int) =
        if (quantity > 1) getApplication<Application>().getString(R.string.product_count, product, quantity) else product

    suspend fun delete() = when (kind) {
        PayeeKind.SHOP -> repos.shops.find(id)?.let { repos.shops.deleteShop(it) }
        PayeeKind.RESELLER -> repos.resellers.find(id)?.let { repos.resellers.deleteReseller(it) }
    }
}

/** One shop or one reseller: what is owed, and everything that made it so. */
abstract class LedgerFragment : Fragment(R.layout.fragment_ledger) {

    private val vm: LedgerViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentLedgerBinding.bind(view)
        val shop = vm.kind == PayeeKind.SHOP

        b.firstLabel.setText(if (shop) R.string.bought else R.string.earned)
        b.secondLabel.setText(R.string.paid)
        b.other.setText(if (shop) R.string.add_purchase else R.string.new_parcel)
        b.pay.setText(if (shop) R.string.record_payment else R.string.pay)
        b.pay.setOnClickListener { open(R.id.paySheet, PaySheet.args(vm.kind, vm.id)) }
        b.other.setOnClickListener {
            if (shop) open(R.id.purchaseFormFragment, bundleOf("shopId" to vm.id))
            else open(R.id.orderFormFragment, bundleOf("resellerId" to vm.id))
        }

        val rows = Rows(ItemEntryBinding::inflate, { entry: Entry -> entry.kind to entry.id }) { show(it) }
        b.list.adapter = rows

        lateinit var days: DateRangeChip
        fun showHistory() {
            val ledger = vm.ledger.value ?: return
            val range = vm.range
            days.show(range)
            val entries = ledger.entries.filter { range == null || it.date in range }
            rows.submitList(entries)
            b.days.isVisible = ledger.entries.isNotEmpty()
            b.empty.isVisible = entries.isEmpty()
            b.empty.setText(
                when {
                    ledger.entries.isNotEmpty() -> R.string.nothing_these_days
                    shop -> R.string.no_history_shop
                    else -> R.string.no_history_reseller
                }
            )
        }
        days = DateRangeChip(this, b.days) { vm.range = it; showHistory() }

        vm.ledger.observe(viewLifecycleOwner) { ledger ->
            b.page.isVisible = ledger != null
            if (ledger == null) return@observe
            b.header.title = ledger.name
            b.owedLabel.text = if ((-ledger.owed).isOwed) getString(R.string.name_owes_you_label, ledger.name) else getString(R.string.you_owe_short)
            b.owed.text = Money.plain(abs(ledger.owed))
            b.first.text = Money.plain(ledger.first)
            b.second.text = Money.plain(ledger.second)
            b.onTheWay.isVisible = ledger.onTheWay.isOwed
            b.onTheWay.text = getString(R.string.on_the_way, Money.rs(ledger.onTheWay))
            b.header.action.setOnClickListener { anchor ->
                showMenu(anchor, R.string.edit to ::edit, R.string.delete to { delete(ledger) })
            }
            showHistory()
        }
    }

    private fun ItemEntryBinding.show(entry: Entry) {
        val payment = entry.kind == EntryKind.PAYMENT
        title.text = if (payment) getString(R.string.you_paid) else entry.title
        val day = Dates.dayLabel(entry.date)
        date.text = entry.status?.let { getString(R.string.status_and_day, getString(it.label), day) } ?: day
        amount.text = Money.plain(entry.amount)
        amount.setBackgroundResource(if (payment) R.drawable.entry_paid else R.drawable.entry_plain)
        root.setOnClickListener {
            when (entry.kind) {
                EntryKind.PAYMENT -> open(R.id.paySheet, PaySheet.args(vm.kind, vm.id, entry.id))
                EntryKind.PURCHASE -> open(R.id.purchaseFormFragment, bundleOf("shopId" to vm.id, "purchaseId" to entry.id))
                EntryKind.PARCEL -> open(R.id.orderFragment, bundleOf("orderId" to entry.id))
            }
        }
    }

    private fun count(words: Int, n: Int) = resources.getQuantityString(words, n, n)

    private fun edit() {
        if (vm.kind == PayeeKind.SHOP) open(R.id.shopFormFragment, bundleOf("shopId" to vm.id))
        else open(R.id.resellerFormFragment, bundleOf("resellerId" to vm.id))
    }

    /** Says what goes with it and how much is still owed, before deleting. */
    private fun delete(ledger: Ledger) {
        val shop = vm.kind == PayeeKind.SHOP
        val text = listOfNotNull(
            if (ledger.entries.isEmpty()) getString(R.string.delete_nothing_else)
            else if (shop) getString(
                R.string.delete_shop_text, count(R.plurals.purchases, ledger.others), count(R.plurals.payments, ledger.payments)
            )
            else getString(
                R.string.delete_reseller_text, count(R.plurals.parcels_stay, ledger.others), count(R.plurals.payments, ledger.payments)
            ),
            when {
                ledger.owed.isOwed -> getString(R.string.delete_still_owe, Money.rs(ledger.owed))
                (-ledger.owed).isOwed -> getString(R.string.delete_still_owed, Money.rs(-ledger.owed))
                else -> null
            }
        ).joinToString(" ")
        askToDelete(getString(R.string.delete_name, ledger.name), text) {
            val model = vm
            requireActivity().lifecycleScope.launch { model.delete() }
            snack(getString(R.string.name_deleted, ledger.name))
            nav.popBackStack()
        }
    }
}
