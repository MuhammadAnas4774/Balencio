package com.balencio.app.ui.orders

import android.os.Bundle
import android.view.View
import android.view.inputmethod.InputMethodManager
import androidx.core.content.getSystemService
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import com.balencio.app.R
import com.balencio.app.data.model.OrderFilter
import com.balencio.app.data.model.OrderRow
import com.balencio.app.data.model.OrderStatus
import com.balencio.app.databinding.FragmentOrdersBinding
import com.balencio.app.databinding.ItemSlipBinding
import com.balencio.app.ui.kit.DateRangeChip
import com.balencio.app.ui.kit.Dates
import com.balencio.app.ui.kit.Money
import com.balencio.app.ui.kit.Rows
import com.balencio.app.ui.kit.belowCamera
import com.balencio.app.ui.kit.modelOf
import com.balencio.app.ui.kit.open

class OrdersFragment : Fragment(R.layout.fragment_orders) {

    /** [day] is set on the first parcel of each day, and drawn above it. */
    private data class Slip(val row: OrderRow, val day: String?)

    private val vm: OrdersViewModel by modelOf(R.id.ordersFragment)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentOrdersBinding.bind(view)
        b.top.belowCamera()
        val rows = Rows(ItemSlipBinding::inflate, { slip: Slip -> slip.row.order.id }) { show(it) }
        b.list.adapter = rows

        val chips = mapOf(
            null to b.all, OrderStatus.DISPATCHED to b.dispatched, OrderStatus.RECEIVED to b.received,
            OrderStatus.RETURN to b.returned, OrderStatus.PAID to b.paid
        )
        chips.forEach { (status, chip) -> chip.setOnClickListener { vm.setStatus(status) } }

        b.filter.setOnClickListener { open(R.id.orderFilterSheet) }
        val days = DateRangeChip(this, b.days, vm::setRange)
        b.reseller.setOnClickListener { open(R.id.orderFilterSheet) }
        b.reseller.setOnCloseIconClickListener { vm.setReseller(null) }
        b.reseller.closeIconContentDescription = getString(R.string.show_everyone)

        fun showSearch(on: Boolean) {
            b.searchBar.isVisible = on
            val keyboard = requireContext().getSystemService<InputMethodManager>()
            if (on) {
                b.searchText.requestFocus()
                keyboard?.showSoftInput(b.searchText, 0)
            } else {
                keyboard?.hideSoftInputFromWindow(b.searchText.windowToken, 0)
                b.searchText.text = null
            }
        }
        b.search.setOnClickListener { showSearch(!b.searchBar.isVisible) }
        b.searchClose.setOnClickListener { showSearch(false) }
        b.searchBar.isVisible = vm.filter.value!!.search.isNotEmpty()
        b.searchText.setText(vm.filter.value!!.search)
        b.searchText.doAfterTextChanged { vm.setSearch(it.toString()) }

        vm.filter.observe(viewLifecycleOwner) { filter ->
            chips.getValue(filter.status).isChecked = true
            chips.getValue(filter.status).let { chip -> b.statusScroll.post { b.statusScroll.smoothScrollTo(chip.left, 0) } }
            days.show(filter.range)
            b.days.isVisible = filter.range != null
            b.active.isVisible = filter.range != null || filter.resellerId != null
        }
        vm.resellerName.observe(viewLifecycleOwner) { name ->
            b.reseller.isVisible = name != null
            b.reseller.text = name
        }

        var shown = vm.filter.value
        vm.rows.observe(viewLifecycleOwner) { list ->
            // Another choice starts from its newest parcel. A changed parcel leaves the list where it was.
            val isNew = shown != vm.filter.value
            shown = vm.filter.value
            var last: String? = null
            rows.submitList(list.map { row ->
                val day = Dates.dayLabel(row.order.orderDate)
                Slip(row, day.takeIf { it != last }).also { last = day }
            }) { if (isNew) b.list.scrollToPosition(0) }
            showEmpty(b, list.isEmpty(), vm.filter.value!!)
            b.summary.text = resources.getQuantityString(
                R.plurals.parcels_total, list.size, list.size, Money.rs(list.sumOf { it.order.netAmount })
            )
        }
    }

    private fun showEmpty(b: FragmentOrdersBinding, empty: Boolean, filter: OrderFilter) {
        b.empty.isVisible = empty
        if (!empty) return
        if (filter == OrderFilter()) {
            b.empty.show(getString(R.string.no_parcels), getString(R.string.no_parcels_text), getString(R.string.new_parcel)) {
                open(R.id.orderFormFragment)
            }
        } else {
            b.empty.show(getString(R.string.no_match_title), getString(R.string.no_match_text), getString(R.string.show_all)) {
                b.searchText.text = null
                b.searchBar.isVisible = false
                vm.clear()
            }
        }
    }

    private fun ItemSlipBinding.show(slip: Slip) {
        val order = slip.row.order
        day.isVisible = slip.day != null
        day.text = slip.day
        bind(order, order.netAmount, resources.sentBy(slip.row))
        root.findViewById<View>(R.id.slip).setOnClickListener {
            open(R.id.orderFragment, bundleOf("orderId" to order.id))
        }
    }
}
