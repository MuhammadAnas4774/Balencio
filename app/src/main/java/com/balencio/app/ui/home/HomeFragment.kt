package com.balencio.app.ui.home

import android.os.Bundle
import android.view.View
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.balencio.app.R
import com.balencio.app.data.model.OrderStatus
import com.balencio.app.databinding.FragmentHomeBinding
import com.balencio.app.ui.MainActivity
import com.balencio.app.ui.kit.Money
import com.balencio.app.ui.kit.belowCamera
import com.balencio.app.ui.kit.open
import com.balencio.app.ui.kit.tallerByCamera
import kotlin.math.abs

class HomeFragment : Fragment(R.layout.fragment_home) {

    private val vm: HomeViewModel by activityViewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentHomeBinding.bind(view)

        b.content.belowCamera()
        b.band.tallerByCamera()
        b.account.setOnClickListener { open(R.id.accountFragment) }
        b.position.setOnClickListener { open(R.id.breakdownSheet) }
        b.shops.setOnClickListener { open(R.id.toPayFragment) }
        b.resellers.setOnClickListener { open(R.id.toPayFragment) }
        b.reports.setOnClickListener { open(R.id.reportsFragment) }
        b.empty.onButton { open(R.id.addSheet) }

        val counts = mapOf(
            OrderStatus.DISPATCHED to b.dispatched, OrderStatus.RECEIVED to b.received,
            OrderStatus.RETURN to b.returned, OrderStatus.PAID to b.paid
        )
        counts.forEach { (status, cell) ->
            cell.root.setOnClickListener { (activity as? MainActivity)?.showOrders(status) }
        }

        vm.state.observe(viewLifecycleOwner) { home ->
            b.root.isVisible = true
            b.account.text = home.name.trim().firstOrNull()?.uppercase() ?: "?"
            b.positionLabel.setText(if (home.ahead < 0) R.string.behind_by else R.string.ahead_by)
            b.positionAmount.text = Money.plain(abs(home.ahead))
            b.fromParcels.text = Money.plain(home.totals.kept)
            b.bought.text = Money.plain(home.bought)

            b.empty.isVisible = home.isNew
            b.rest.isVisible = !home.isNew

            val totals = home.totals
            mapOf(
                OrderStatus.DISPATCHED to totals.dispatched, OrderStatus.RECEIVED to totals.received,
                OrderStatus.RETURN to totals.returned, OrderStatus.PAID to totals.paid
            ).forEach { (status, count) -> counts.getValue(status).show(status, count) }

            val shops = home.toPay(PayeeKind.SHOP)
            val resellers = home.toPay(PayeeKind.RESELLER)
            b.shopsAmount.text = Money.plain(shops.sumOf { it.owed })
            b.shopsCount.text = toPay(shops.size)
            b.resellersAmount.text = Money.plain(resellers.sumOf { it.owed })
            b.resellersCount.text = toPay(resellers.size)
        }
    }

    private fun toPay(count: Int) =
        if (count == 0) getString(R.string.nothing_to_pay) else getString(R.string.count_to_pay, count)
}
