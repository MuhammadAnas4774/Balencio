package com.balencio.app.ui.home

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.balencio.app.R
import com.balencio.app.databinding.FragmentToPayBinding
import com.balencio.app.databinding.ItemPayeeBinding
import com.balencio.app.ui.common.PaySheet
import com.balencio.app.ui.common.openPayee
import com.balencio.app.ui.kit.Money
import com.balencio.app.ui.kit.Rows
import com.balencio.app.ui.kit.open
import kotlin.math.abs

/** Everyone you owe, biggest first, then anyone who owes you. */
class ToPayFragment : Fragment(R.layout.fragment_to_pay) {

    private data class Row(val payee: Payee, val heading: Int?)

    private val vm: HomeViewModel by activityViewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentToPayBinding.bind(view)
        val rows = Rows(ItemPayeeBinding::inflate, { row: Row -> row.payee.kind to row.payee.id }) { row -> show(row) }
        b.list.adapter = rows

        vm.state.observe(viewLifecycleOwner) { home ->
            b.total.text = Money.rs(home.toPay.sumOf { it.owed })
            b.empty.isVisible = home.toPay.isEmpty() && home.oweYou.isEmpty()
            rows.submitList(
                home.toPay.map { Row(it, null) } +
                    home.oweYou.mapIndexed { i, payee -> Row(payee, if (i == 0) R.string.they_owe_you else null) }
            )
        }
    }

    private fun ItemPayeeBinding.show(row: Row) {
        val payee = row.payee
        val youOwe = payee.owed > 0
        heading.isVisible = row.heading != null
        row.heading?.let { heading.setText(it) }
        name.text = payee.name
        kind.setText(if (payee.kind == PayeeKind.SHOP) R.string.shop else R.string.reseller)
        amount.text = Money.plain(abs(payee.owed))
        pay.isVisible = youOwe
        pay.contentDescription = getString(R.string.pay_name, payee.name)
        pay.setOnClickListener { open(R.id.paySheet, PaySheet.args(payee.kind, payee.id)) }
        slip.setOnClickListener { openPayee(payee.kind, payee.id) }
    }
}
