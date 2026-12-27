package com.balencio.app.ui.common

import android.app.Application
import android.os.Bundle
import android.view.View
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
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
import com.balencio.app.data.model.ResellerPayout
import com.balencio.app.data.model.ShopPayment
import com.balencio.app.data.repository.SaveResult
import com.balencio.app.databinding.SheetPayBinding
import com.balencio.app.ui.home.Payee
import com.balencio.app.ui.home.PayeeKind
import com.balencio.app.ui.kit.FormViewModel
import com.balencio.app.ui.kit.Money
import com.balencio.app.ui.kit.Sheet
import com.balencio.app.ui.kit.ask
import com.balencio.app.ui.kit.bindForm
import com.balencio.app.ui.kit.isOwed
import com.balencio.app.ui.kit.open
import com.balencio.app.ui.kit.snack
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

/** A payment to a shop or a reseller, whichever table it lives in. */
data class Payment(val id: Long, val payeeId: Long, val amount: Double, val date: Long)

class PayViewModel(app: Application, private val state: SavedStateHandle) : FormViewModel(app) {
    val kind = PayeeKind.valueOf(state.get<String>("kind")!!)
    private val payeeId = state.getLiveData("payeeId", NOBODY)
    private val paymentId: Long = state["paymentId"] ?: NOBODY
    val isEdit = paymentId != NOBODY

    /** Opened from the + button, so it has to ask who is being paid. */
    val asksWho: Boolean = state["asksWho"] ?: (!isEdit && payeeId.value == NOBODY).also { state["asksWho"] = it }

    /** The payment being changed. Null until it is read, and always null for a new one. */
    private val _payment = MutableLiveData<Payment>()
    val payment: LiveData<Payment> = _payment

    val payee: LiveData<Payee?> = payeeId.switchMap { id ->
        when (kind) {
            PayeeKind.SHOP -> repos.shops.observeBalance(id).map { it?.run { Payee(kind, id, shop.shopName, owed) } }
            PayeeKind.RESELLER -> repos.resellers.observeBalance(repos.userId, id).map { it?.run { Payee(kind, id, reseller.name, owed) } }
        }
    }

    init {
        if (isEdit) viewModelScope.launch {
            val found = when (kind) {
                PayeeKind.SHOP -> repos.shops.findPayment(paymentId)?.run { Payment(id, shopId, amountPaid, datePaid) }
                PayeeKind.RESELLER -> repos.resellers.findPayout(paymentId)?.run { Payment(id, resellerId, amountPaid, datePaid) }
            } ?: return@launch
            payeeId.value = found.payeeId
            _payment.value = found
        }
    }

    fun choose(id: Long) { payeeId.value = id }

    /** What is owed before this payment. When changing one, its old amount is added back. */
    fun owedBefore(): Double = (payee.value?.owed ?: 0.0) + (_payment.value?.amount ?: 0.0)

    fun save(amount: Double, date: Long) {
        val to = payee.value?.id ?: return
        saveOnce {
            val old = _payment.value
            SaveResult.Saved(
                when {
                    kind == PayeeKind.SHOP && old == null -> repos.shops.recordPayment(to, amount, date)
                    kind == PayeeKind.RESELLER && old == null -> repos.resellers.recordPayout(to, amount, date)
                    kind == PayeeKind.SHOP -> old!!.id.also { repos.shops.updatePayment(ShopPayment(it, to, amount, date)) }
                    else -> old!!.id.also { repos.resellers.updatePayout(ResellerPayout(it, to, amount, date)) }
                }
            )
        }
    }

    companion object { const val NOBODY = -1L }
}

/** Deletes a payment, or puts it back. Works after the sheet is gone, for Undo. */
class PaymentUndo(private val repos: Repos, private val kind: PayeeKind) {
    suspend fun delete(p: Payment) = when (kind) {
        PayeeKind.SHOP -> repos.shops.deletePayment(ShopPayment(p.id, p.payeeId, p.amount, p.date))
        PayeeKind.RESELLER -> repos.resellers.deletePayout(ResellerPayout(p.id, p.payeeId, p.amount, p.date))
    }
    suspend fun restore(p: Payment) = when (kind) {
        PayeeKind.SHOP -> repos.shops.restorePayment(ShopPayment(p.id, p.payeeId, p.amount, p.date))
        PayeeKind.RESELLER -> repos.resellers.restorePayout(ResellerPayout(p.id, p.payeeId, p.amount, p.date))
    }
}

/** Pays a shop or a reseller, or changes a payment already made. */
class PaySheet : Sheet<SheetPayBinding>(SheetPayBinding::inflate) {

    private val vm: PayViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val shop = vm.kind == PayeeKind.SHOP
        b.close.setOnClickListener { dismiss() }
        b.who.label = getString(if (shop) R.string.shop else R.string.reseller)
        b.who.onPick { open(R.id.chooseSheet, ChooseSheet.args(vm.kind)) }
        b.who.isVisible = vm.asksWho
        b.delete.isVisible = vm.isEdit
        parentFragmentManager.setFragmentResultListener(ChooseSheet.resultKey(vm.kind), viewLifecycleOwner) { _, result ->
            vm.choose(result.getLong(ChooseSheet.ID))
        }

        vm.payee.observe(viewLifecycleOwner) { payee ->
            b.title.text = when {
                vm.isEdit -> getString(R.string.change_payment)
                payee == null -> getString(if (shop) R.string.pay_a_shop else R.string.pay_a_reseller)
                else -> getString(R.string.pay_name, payee.name)
            }
            b.who.text = payee?.name.orEmpty()
            b.owed.isVisible = payee != null
            b.all.isVisible = payee != null && !vm.isEdit && payee.owed.isOwed
            if (payee != null) {
                b.owed.text = resources.oweSentence(payee.name, payee.owed)
                b.all.text = getString(R.string.pay_all, Money.rs(payee.owed))
                b.all.setOnClickListener { b.amount.text = Math.round(payee.owed).toString() }
            }
        }
        vm.payment.observe(viewLifecycleOwner) { payment ->
            if (savedInstanceState == null && b.amount.text.isEmpty()) {
                b.amount.text = Money.forTyping(payment.amount)
                b.date.date = payment.date
            }
            b.delete.setOnClickListener { delete(payment) }
        }

        b.save.setOnClickListener { check() }
        val host = requireActivity()
        val undo = PaymentUndo(Repos(host), vm.kind)
        bindForm(vm, b.save) { id ->
            val saved = Payment(id, vm.payee.value?.id ?: 0, b.amount.amount ?: 0.0, b.date.date)
            if (vm.isEdit) snack(R.string.payment_changed)
            else snack(getString(R.string.paid_name, Money.rs(saved.amount), vm.payee.value?.name)) {
                host.lifecycleScope.launch { undo.delete(saved) }
            }
            dismiss()
        }
    }

    private fun check() {
        val payee = vm.payee.value ?: return b.who.fail(getString(R.string.choose_first))
        val amount = b.amount.amount?.takeIf { it.isOwed } ?: return b.amount.fail(getString(R.string.type_paid))
        val extra = amount - vm.owedBefore().coerceAtLeast(0.0)
        if (!extra.isOwed) return vm.save(amount, b.date.date)
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.more_than_owed)
            .setMessage(getString(R.string.advance_question, Money.rs(extra), payee.name))
            .setNegativeButton(R.string.go_back, null)
            .setPositiveButton(R.string.save_advance) { _, _ -> vm.save(amount, b.date.date) }
            .ask()
    }

    private fun delete(payment: Payment) {
        val host = requireActivity()
        val undo = PaymentUndo(Repos(host), vm.kind)
        host.lifecycleScope.launch { undo.delete(payment) }
        snack(R.string.payment_deleted) { host.lifecycleScope.launch { undo.restore(payment) } }
        dismiss()
    }

    companion object {
        fun args(kind: PayeeKind, payeeId: Long = PayViewModel.NOBODY, paymentId: Long = PayViewModel.NOBODY) =
            bundleOf("kind" to kind.name, "payeeId" to payeeId, "paymentId" to paymentId)
    }
}
