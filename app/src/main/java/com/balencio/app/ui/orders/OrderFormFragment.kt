package com.balencio.app.ui.orders

import android.app.Application
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.map
import androidx.lifecycle.switchMap
import androidx.lifecycle.viewModelScope
import com.balencio.app.R
import com.balencio.app.data.engine.CalcEngine
import com.balencio.app.data.model.DispatchedByType
import com.balencio.app.data.model.Order
import com.balencio.app.data.model.OrderStatus
import com.balencio.app.databinding.FragmentOrderFormBinding
import com.balencio.app.ui.common.ChooseSheet
import com.balencio.app.ui.home.PayeeKind
import com.balencio.app.ui.kit.FormViewModel
import com.balencio.app.ui.kit.Money
import com.balencio.app.ui.kit.askBeforeLeaving
import com.balencio.app.ui.kit.bindForm
import com.balencio.app.ui.kit.isOwed
import com.balencio.app.ui.kit.nav
import com.balencio.app.ui.kit.open
import com.balencio.app.ui.kit.snack
import kotlinx.coroutines.launch

class OrderFormViewModel(app: Application, private val state: SavedStateHandle) : FormViewModel(app) {
    private val orderId: Long = state["orderId"] ?: NEW
    val isEdit = orderId != NEW

    private val _original = MutableLiveData<Order>()
    /** The parcel being changed. */
    val original: LiveData<Order> = _original

    private val _resellerId = state.getLiveData("resellerId", NEW)
    val resellerId: Long? get() = _resellerId.value?.takeIf { it != NEW }
    val resellerName: LiveData<String?> = _resellerId.switchMap { id ->
        repos.resellers.getResellers(repos.userId).map { list -> list.find { it.id == id }?.name }
    }

    /** What the form held when it opened, to tell whether anything was typed. */
    var before: String?
        get() = state["before"]
        set(value) { state["before"] = value }

    init { if (isEdit) viewModelScope.launch { _original.value = repos.orders.find(orderId) } }

    fun chooseReseller(id: Long) { _resellerId.value = id }

    fun build(tracking: String, byReseller: Boolean, price: Double, kg: Double, yours: Double?, date: Long): Order {
        val base = _original.value ?: Order(userId = repos.userId, trackingId = tracking, weightKg = kg, parcelAmount = price)
        return base.copy(
            trackingId = tracking, weightKg = kg, parcelAmount = price, orderDate = date,
            dispatchedByType = if (byReseller) DispatchedByType.RESELLER else DispatchedByType.SELF,
            resellerId = if (byReseller) resellerId else null, realAmount = if (byReseller) yours else null
        )
    }

    fun save(order: Order) = saveOnce { repos.orders.save(order) }

    companion object { const val NEW = -1L }
}

/** A new parcel, or changes to one. */
class OrderFormFragment : Fragment(R.layout.fragment_order_form) {

    private val vm: OrderFormViewModel by viewModels()
    private var binding: FragmentOrderFormBinding? = null
    private val b get() = binding!!

    private val byReseller get() = b.sender.checkedButtonId == R.id.reseller

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding = FragmentOrderFormBinding.bind(view)
        b.header.title = getString(if (vm.isEdit) R.string.edit_parcel else R.string.new_parcel)
        b.save.setText(if (vm.isEdit) R.string.save_changes else R.string.save_parcel)
        askBeforeLeaving { vm.before != null && vm.before != typed() }
        if (resources.configuration.screenHeightDp < 480) {
            // On its side the phone is too short for a fixed panel, so it goes to the end of the form.
            (b.panel.parent as ViewGroup).removeView(b.panel)
            b.panel.setBackgroundResource(R.drawable.slip_peach)
            b.fields.addView(b.panel, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                topMargin = resources.getDimensionPixelSize(R.dimen.between_sections)
            })
        }

        listOf(b.price, b.weight, b.yours).forEach { it.onChange { update() } }
        b.tracking.onChange { b.openDuplicate.isVisible = false }
        b.sender.addOnButtonCheckedListener { _, _, _ -> update() }
        b.who.onPick { open(R.id.chooseSheet, ChooseSheet.args(PayeeKind.RESELLER)) }
        parentFragmentManager.setFragmentResultListener(
            ChooseSheet.resultKey(PayeeKind.RESELLER), viewLifecycleOwner
        ) { _, result -> vm.chooseReseller(result.getLong(ChooseSheet.ID)) }
        vm.resellerName.observe(viewLifecycleOwner) { b.who.text = it.orEmpty(); update() }

        if (savedInstanceState == null && vm.before == null) {
            if (!vm.isEdit) {
                b.sender.check(if (vm.resellerId != null) R.id.reseller else R.id.me)
                vm.before = typed()
            } else vm.original.observe(viewLifecycleOwner) { if (vm.before == null) fill(it) }
        }

        // One last quick tap can still arrive while the saved form is closing.
        b.save.setOnClickListener { if (binding != null) save() }
        bindForm(vm, b.save, onDuplicate = { id ->
            b.tracking.fail(getString(R.string.tracking_used))
            b.openDuplicate.isVisible = true
            b.openDuplicate.setOnClickListener { open(R.id.orderFragment, bundleOf("orderId" to id)) }
        }) {
            snack(if (vm.isEdit) R.string.changes_saved else R.string.parcel_saved)
            nav.popBackStack(R.id.orderFormFragment, true)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding = null
    }

    // The text comes back after the page does, so the sums have to be done again then.
    override fun onViewStateRestored(savedInstanceState: Bundle?) {
        super.onViewStateRestored(savedInstanceState)
        update()
    }

    private fun fill(order: Order) {
        b.tracking.text = order.trackingId
        b.price.text = Money.forTyping(order.parcelAmount)
        b.weight.text = Money.forTyping(order.weightKg)
        b.date.date = order.orderDate
        if (order.dispatchedByType == DispatchedByType.RESELLER) {
            b.sender.check(R.id.reseller)
            b.yours.text = order.realAmount?.let(Money::forTyping).orEmpty()
            order.resellerId?.let(vm::chooseReseller)
        } else b.sender.check(R.id.me)
        vm.before = typed()
    }

    /** The reseller's name is left out: it arrives a moment later and is not typed. */
    private fun typed() = listOf(b.tracking.text, byReseller, vm.resellerId, b.price.text, b.weight.text, b.yours.text, b.date.text).toString()

    private fun draft(): Order? {
        val price = b.price.amount ?: return null
        val kg = b.weight.amount?.takeIf { it > 0 } ?: return null
        val yours = if (byReseller) b.yours.amount ?: return null else null
        return vm.build(b.tracking.text, byReseller, price, kg, yours, b.date.date)
    }

    /** "You keep", worked out while typing. */
    private fun update() {
        b.resellerPart.isVisible = byReseller
        val order = draft()
        val name = vm.resellerName.value ?: getString(R.string.the_reseller)
        if (order == null) {
            b.totalLabel.setText(R.string.you_keep)
            b.total.text = Money.plain(0.0)
            b.note.setText(if (byReseller) R.string.fill_price_weight_yours else R.string.fill_price_weight)
            return
        }
        // A returned parcel keeps its return; here the question is what the sale itself gives.
        val sale = order.copy(status = OrderStatus.DISPATCHED)
        val net = CalcEngine.yourNetAmount(sale)
        b.totalLabel.setText(if (net < 0) R.string.you_lose else R.string.you_keep)
        b.total.text = Money.plain(kotlin.math.abs(net))
        val profit = CalcEngine.resellerNetProfitOnOrder(sale)
        b.note.text = when {
            byReseller && profit < 0 -> getString(R.string.note_name_loses, name, Money.rs(-profit))
            byReseller -> getString(R.string.note_name_gets, name, Money.rs(profit))
            else -> getString(
                R.string.note_after, Money.rs(CalcEngine.taxAmount(order.parcelAmount, sale.status)),
                Money.rs(CalcEngine.deliveryCharge(order.weightKg))
            )
        }
    }

    private fun save() {
        // From the bottom up, so the first mistake on the page is the one in focus.
        if (byReseller) {
            if (b.yours.amount?.isOwed != true) b.yours.fail(getString(R.string.type_your_price))
            if (vm.resellerId == null) b.who.fail(getString(R.string.choose_reseller))
        }
        if ((b.weight.amount ?: 0.0) <= 0) b.weight.fail(getString(R.string.type_weight))
        if (b.price.amount?.isOwed != true) b.price.fail(getString(R.string.type_price))
        if (b.tracking.text.isBlank()) b.tracking.fail(getString(R.string.type_tracking))
        val fields = listOf(b.tracking, b.price, b.weight) + if (byReseller) listOf(b.who, b.yours) else emptyList()
        if (fields.all { it.error == null }) draft()?.let(vm::save)
    }
}
