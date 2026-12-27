package com.balencio.app.ui.orders

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import com.balencio.app.R
import com.balencio.app.databinding.SheetOrderFilterBinding
import com.balencio.app.ui.common.ChooseSheet
import com.balencio.app.ui.home.PayeeKind
import com.balencio.app.ui.kit.DateRange
import com.balencio.app.ui.kit.DateRangeChip
import com.balencio.app.ui.kit.Dates
import com.balencio.app.ui.kit.Sheet
import com.balencio.app.ui.kit.modelOf
import com.balencio.app.ui.kit.open
import java.util.Calendar

/** Which days and which reseller. Every tap changes the list behind it straight away. */
class OrderFilterSheet : Sheet<SheetOrderFilterBinding>(SheetOrderFilterBinding::inflate) {

    private val vm: OrdersViewModel by modelOf(R.id.ordersFragment)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        b.close.setOnClickListener { dismiss() }
        b.done.setOnClickListener { dismiss() }
        b.clear.setOnClickListener { vm.setRange(null); vm.setReseller(null) }

        val quick = mapOf(
            b.today to lastDays(1), b.week to lastDays(7), b.month to thisMonth()
        )
        quick.forEach { (chip, range) -> chip.setOnClickListener { vm.setRange(range) } }
        b.anyTime.setOnClickListener { vm.setRange(null) }
        val days = DateRangeChip(this, b.days, vm::setRange)

        b.reseller.onPick { open(R.id.chooseSheet, ChooseSheet.args(PayeeKind.RESELLER)) }
        b.everyone.setOnClickListener { vm.setReseller(null) }
        parentFragmentManager.setFragmentResultListener(
            ChooseSheet.resultKey(PayeeKind.RESELLER), viewLifecycleOwner
        ) { _, result -> vm.setReseller(result.getLong(ChooseSheet.ID)) }

        vm.filter.observe(viewLifecycleOwner) { filter ->
            val range = filter.range
            b.anyTime.isChecked = range == null
            quick.forEach { (chip, its) -> chip.isChecked = range == its }
            val picked = range.takeIf { it != null && it !in quick.values }
            days.show(picked)
            if (picked == null) b.days.setText(R.string.choose_days)
        }
        vm.resellerName.observe(viewLifecycleOwner) { name ->
            b.reseller.text = name ?: getString(R.string.everyone)
            b.everyone.isVisible = name != null
        }
    }

    private fun lastDays(count: Int): DateRange {
        val today = Calendar.getInstance()
        val to = Dates.endOfDay(today.timeInMillis)
        today.add(Calendar.DAY_OF_MONTH, 1 - count)
        return DateRange(Dates.startOfDay(today.timeInMillis), to)
    }

    private fun thisMonth(): DateRange {
        val first = Calendar.getInstance().apply { set(Calendar.DAY_OF_MONTH, 1) }
        val last = Calendar.getInstance().apply { set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH)) }
        return DateRange(Dates.startOfDay(first.timeInMillis), Dates.endOfDay(last.timeInMillis))
    }
}
