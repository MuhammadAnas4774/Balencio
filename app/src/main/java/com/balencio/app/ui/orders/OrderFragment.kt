package com.balencio.app.ui.orders

import android.app.Application
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.lifecycleScope
import com.balencio.app.R
import com.balencio.app.data.Repos
import com.balencio.app.data.model.Order
import com.balencio.app.data.model.OrderRow
import com.balencio.app.data.model.OrderStatus
import com.balencio.app.databinding.FragmentOrderBinding
import com.balencio.app.databinding.ItemMoneyLineBinding
import com.balencio.app.ui.kit.Dates
import com.balencio.app.ui.kit.Money
import com.balencio.app.ui.kit.ask
import com.balencio.app.ui.kit.askToDelete
import com.balencio.app.ui.kit.label
import com.balencio.app.ui.kit.nav
import com.balencio.app.ui.kit.open
import com.balencio.app.ui.kit.showMenu
import com.balencio.app.ui.kit.snack
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

class OrderViewModel(app: Application, state: SavedStateHandle) : AndroidViewModel(app) {
    val orders = Repos(app).orders
    val row: LiveData<OrderRow?> = orders.observeRow(state["orderId"] ?: -1L)
}

/** One parcel, as its shipping label and receipt. */
class OrderFragment : Fragment(R.layout.fragment_order) {

    private val vm: OrderViewModel by viewModels()
    private var shownStatus: OrderStatus? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentOrderBinding.bind(view)
        shownStatus = null
        vm.row.observe(viewLifecycleOwner) { row ->
            b.page.isVisible = row != null
            if (row != null) show(b, row)
        }
    }

    private fun show(b: FragmentOrderBinding, row: OrderRow) {
        val order = row.order
        b.tracking.text = order.trackingId
        b.barcode.code = order.trackingId
        b.sender.text = resources.sender(row).replaceFirstChar { it.uppercase() }
        b.courierPart.isVisible = order.courier != null
        b.courier.text = order.courier
        b.date.text = Dates.short(order.orderDate)
        b.weight.text = getString(R.string.kilos, Money.weight(order.weightKg))

        // Only a change made while looking at it is stamped down.
        b.stamp.show(order.status, press = shownStatus != null && shownStatus != order.status)
        shownStatus = order.status

        val receipt = resources.receipt(row)
        b.lines.removeAllViews()
        receipt.lines.forEach { line ->
            ItemMoneyLineBinding.inflate(LayoutInflater.from(context), b.lines, true).apply {
                label.text = line.label
                value.text = line.value
            }
        }
        b.totalLabel.text = receipt.totalLabel
        b.total.text = receipt.total

        val next = when (order.status) {
            OrderStatus.DISPATCHED -> OrderStatus.RECEIVED to R.string.mark_received
            OrderStatus.RECEIVED -> OrderStatus.PAID to R.string.mark_paid
            else -> null
        }
        val returned = order.status == OrderStatus.RETURN
        b.main.isVisible = next != null || returned
        b.other.isVisible = next != null || returned
        b.actions.isVisible = b.main.isVisible
        if (next != null) {
            b.main.setText(next.second)
            b.main.setOnClickListener { setStatus(order, next.first) }
            b.other.setText(R.string.it_came_back)
            b.other.setOnClickListener { open(R.id.returnSheet, bundleOf("orderId" to order.id)) }
        } else if (returned) {
            b.main.setText(R.string.change_return)
            b.main.setOnClickListener { open(R.id.returnSheet, bundleOf("orderId" to order.id)) }
            b.other.setText(R.string.undo_return)
            b.other.setOnClickListener { setStatus(order, OrderStatus.DISPATCHED) }
        }

        b.header.action.setOnClickListener {
            showMenu(
                order.trackingId,
                R.string.edit to { open(R.id.orderFormFragment, bundleOf("orderId" to order.id)) },
                R.string.change_status to { chooseStatus(order) },
                R.string.delete to { delete(order) }
            )
        }
    }

    private fun setStatus(before: Order, status: OrderStatus) {
        val scope = requireActivity().lifecycleScope
        val orders = vm.orders
        scope.launch { orders.setStatus(before.id, status) }
        snack(getString(R.string.now_status, before.trackingId, getString(status.label))) {
            scope.launch { orders.putBack(before) }
        }
    }

    private fun chooseStatus(order: Order) {
        val all = OrderStatus.values()
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.change_status)
            .setSingleChoiceItems(all.map { getString(it.label) }.toTypedArray(), all.indexOf(order.status)) { dialog, i ->
                dialog.dismiss()
                when (all[i]) {
                    order.status -> Unit
                    OrderStatus.RETURN -> open(R.id.returnSheet, bundleOf("orderId" to order.id))
                    else -> setStatus(order, all[i])
                }
            }
            .setNegativeButton(R.string.go_back, null)
            .ask()
    }

    private fun delete(order: Order) = askToDelete(
        getString(R.string.delete_name, order.trackingId), getString(R.string.delete_parcel_text)
    ) {
        val scope = requireActivity().lifecycleScope
        val orders = vm.orders
        scope.launch { orders.delete(order) }
        snack(getString(R.string.name_deleted, order.trackingId)) { scope.launch { orders.restore(order) } }
        nav.popBackStack(R.id.orderFragment, true)
    }
}
