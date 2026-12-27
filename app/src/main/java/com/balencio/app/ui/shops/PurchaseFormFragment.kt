package com.balencio.app.ui.shops

import android.app.Application
import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.map
import androidx.lifecycle.switchMap
import androidx.lifecycle.viewModelScope
import com.balencio.app.R
import com.balencio.app.data.Repos
import com.balencio.app.data.model.Purchase
import com.balencio.app.databinding.FragmentPurchaseFormBinding
import com.balencio.app.ui.common.ChooseSheet
import com.balencio.app.ui.home.PayeeKind
import com.balencio.app.ui.kit.FormViewModel
import com.balencio.app.ui.kit.Money
import com.balencio.app.ui.kit.askBeforeLeaving
import com.balencio.app.ui.kit.askToDelete
import com.balencio.app.ui.kit.bindForm
import com.balencio.app.ui.kit.isOwed
import com.balencio.app.ui.kit.nav
import com.balencio.app.ui.kit.open
import com.balencio.app.ui.kit.snack
import kotlinx.coroutines.launch

class PurchaseFormViewModel(app: Application, private val state: SavedStateHandle) : FormViewModel(app) {
    private val purchaseId: Long = state["purchaseId"] ?: -1L
    val isEdit = purchaseId != -1L
    private val shopId = state.getLiveData("shopId", -1L)
    val shopName: LiveData<String?> = shopId.switchMap { id -> repos.shops.observeBalance(id).map { it?.shop?.shopName } }
    val hasShop get() = shopId.value != -1L

    private val _original = MutableLiveData<Purchase>()
    val original: LiveData<Purchase> = _original
    var before: String?
        get() = state["before"]
        set(value) { state["before"] = value }

    init { if (isEdit) viewModelScope.launch { _original.value = repos.shops.findPurchase(purchaseId) } }

    fun chooseShop(id: Long) { shopId.value = id }

    fun save(product: String, quantity: Int, total: Double, date: Long) = saveOnce {
        val shop = shopId.value!!
        val base = _original.value ?: Purchase(shopId = shop, productName = "", quantity = 1, totalAmount = 0.0)
        repos.shops.savePurchase(
            base.copy(shopId = shop, productName = product.trim(), quantity = quantity, totalAmount = total, dateCreated = date)
        )
    }
}

/** Stock bought from a shop. */
class PurchaseFormFragment : Fragment(R.layout.fragment_purchase_form) {

    private val vm: PurchaseFormViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentPurchaseFormBinding.bind(view)
        fun typed() = listOf(b.product, b.quantity, b.total, b.date).map { it.text }.toString()

        b.header.title = getString(if (vm.isEdit) R.string.edit_purchase else R.string.stock_bought)
        b.save.setText(if (vm.isEdit) R.string.save_changes else R.string.save_purchase)
        b.delete.isVisible = vm.isEdit
        askBeforeLeaving { vm.before != null && vm.before != typed() }

        b.shop.onPick { open(R.id.chooseSheet, ChooseSheet.args(PayeeKind.SHOP)) }
        parentFragmentManager.setFragmentResultListener(
            ChooseSheet.resultKey(PayeeKind.SHOP), viewLifecycleOwner
        ) { _, result -> vm.chooseShop(result.getLong(ChooseSheet.ID)) }
        vm.shopName.observe(viewLifecycleOwner) { b.shop.text = it.orEmpty() }

        vm.original.observe(viewLifecycleOwner) { purchase ->
            b.delete.setOnClickListener { delete(purchase) }
            if (vm.before != null) return@observe
            b.product.text = purchase.productName
            b.quantity.text = purchase.quantity.toString()
            b.total.text = Money.forTyping(purchase.totalAmount)
            b.date.date = purchase.dateCreated
            vm.before = typed()
        }
        if (!vm.isEdit && vm.before == null) vm.before = typed()

        b.save.setOnClickListener {
            val quantity = b.quantity.amount?.takeIf { it >= 1 && it <= 1_000_000 && it == Math.rint(it) }
            if (b.total.amount?.isOwed != true) b.total.fail(getString(R.string.type_total))
            if (quantity == null) b.quantity.fail(getString(R.string.type_quantity))
            if (b.product.text.isBlank()) b.product.fail(getString(R.string.type_product))
            if (!vm.hasShop) b.shop.fail(getString(R.string.choose_shop))
            if (listOf(b.shop, b.product, b.quantity, b.total).all { it.error == null }) {
                vm.save(b.product.text, quantity!!.toInt(), b.total.amount!!, b.date.date)
            }
        }
        bindForm(vm, b.save) {
            snack(if (vm.isEdit) R.string.changes_saved else R.string.purchase_saved)
            nav.popBackStack(R.id.purchaseFormFragment, true)
        }
    }

    private fun delete(purchase: Purchase) =
        askToDelete(getString(R.string.delete_name, purchase.productName), getString(R.string.delete_purchase_text)) {
            val shops = Repos(requireContext()).shops
            val scope = requireActivity().lifecycleScope
            scope.launch { shops.deletePurchase(purchase) }
            snack(getString(R.string.name_deleted, purchase.productName)) { scope.launch { shops.restorePurchase(purchase) } }
            nav.popBackStack(R.id.purchaseFormFragment, true)
        }
}
