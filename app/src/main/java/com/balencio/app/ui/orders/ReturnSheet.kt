package com.balencio.app.ui.orders

import android.app.Application
import android.os.Bundle
import android.text.SpannableStringBuilder
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.view.View
import androidx.core.content.ContextCompat
import androidx.core.text.inSpans
import androidx.core.view.isVisible
import androidx.fragment.app.viewModels
import androidx.lifecycle.LiveData
import androidx.lifecycle.SavedStateHandle
import com.balencio.app.R
import com.balencio.app.data.engine.CalcEngine
import com.balencio.app.data.model.DispatchedByType
import com.balencio.app.data.model.OrderRow
import com.balencio.app.data.model.OrderStatus
import com.balencio.app.data.model.ReturnPayer
import com.balencio.app.data.repository.SaveResult
import com.balencio.app.databinding.SheetReturnBinding
import com.balencio.app.ui.kit.FormViewModel
import com.balencio.app.ui.kit.Money
import com.balencio.app.ui.kit.Sheet
import com.balencio.app.ui.kit.bindForm

class ReturnViewModel(app: Application, private val state: SavedStateHandle) : FormViewModel(app) {
    private val orderId: Long = state["orderId"] ?: -1L
    val row: LiveData<OrderRow?> = repos.orders.observeRow(orderId)

    /** Set once the sheet has shown the usual rule, so turning the phone does not undo a choice. */
    var filled: Boolean
        get() = state["filled"] ?: false
        set(value) { state["filled"] = value }

    fun save(payer: ReturnPayer, amount: Double) = saveOnce {
        repos.orders.markReturned(orderId, payer, amount)
        SaveResult.Saved(orderId)
    }
}

/** A parcel came back: who pays for the delivery, and how much. */
class ReturnSheet : Sheet<SheetReturnBinding>(SheetReturnBinding::inflate) {

    private val vm: ReturnViewModel by viewModels()

    private val payer get() = if (b.theyPay.isChecked) ReturnPayer.RESELLER else ReturnPayer.SELF

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        b.close.setOnClickListener { dismiss() }
        b.amount.onChange { explain() }
        b.who.setOnCheckedChangeListener { _, _ -> explain() }
        b.save.setOnClickListener {
            val amount = b.amount.amount
            if (amount == null) b.amount.fail(getString(R.string.type_amount_or_zero)) else vm.save(payer, amount)
        }
        vm.row.observe(viewLifecycleOwner) { row -> if (row != null) show(row) }
        bindForm(vm, b.save) { dismiss() }
    }

    private fun show(row: OrderRow) {
        val order = row.order
        val byReseller = order.dispatchedByType == DispatchedByType.RESELLER
        b.title.text = getString(R.string.name_came_back, order.trackingId)
        b.whoLabel.isVisible = byReseller
        b.who.isVisible = byReseller
        b.theyPay.text = choice(getString(R.string.name_pays, resources.sender(row)), getString(R.string.usual_rule))
        b.iPay.text = choice(getString(R.string.i_pay), getString(R.string.my_mistake))
        if (!vm.filled) {
            vm.filled = true
            val usual = if (order.status == OrderStatus.RETURN) order.returnPaidBy else null
            val now = usual ?: CalcEngine.defaultReturnPayer(order.dispatchedByType)
            b.who.check(if (now == ReturnPayer.RESELLER) R.id.theyPay else R.id.iPay)
            b.amount.text = Money.forTyping(order.returnCharge ?: CalcEngine.deliveryCharge(order.weightKg))
        }
        explain()
    }

    /** Says what saving will do, before it is saved. */
    private fun explain() {
        val row = vm.row.value ?: return
        val amount = b.amount.amount
        b.result.text = when {
            amount == null -> getString(R.string.type_amount_or_zero)
            payer == ReturnPayer.RESELLER ->
                getString(R.string.return_result_them, Money.rs(amount), resources.sender(row))
            row.order.dispatchedByType == DispatchedByType.RESELLER ->
                getString(R.string.return_result_you, Money.rs(amount), resources.sender(row))
            else -> getString(R.string.return_result_own, Money.rs(amount))
        }
    }

    private fun choice(title: String, under: String) = SpannableStringBuilder(title).append("\n").inSpans(
        RelativeSizeSpan(0.8f), ForegroundColorSpan(ContextCompat.getColor(requireContext(), R.color.purple_900))
    ) { append(under) }
}
