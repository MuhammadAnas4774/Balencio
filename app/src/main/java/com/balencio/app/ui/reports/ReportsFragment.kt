package com.balencio.app.ui.reports

import android.app.Application
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.asFlow
import androidx.lifecycle.asLiveData
import com.balencio.app.R
import com.balencio.app.data.Repos
import com.balencio.app.data.engine.CalcEngine
import com.balencio.app.data.model.MonthReport
import com.balencio.app.data.model.OrderFilter
import com.balencio.app.databinding.FragmentReportsBinding
import com.balencio.app.databinding.ItemMoneyLineBinding
import com.balencio.app.ui.kit.Dates
import com.balencio.app.ui.kit.Money
import kotlinx.coroutines.flow.combine

class ReportsViewModel(app: Application, private val state: SavedStateHandle) : AndroidViewModel(app) {
    private val repos = Repos(app)

    /** 0 is this month, 1 the one before. */
    val monthsAgo: LiveData<Int> = state.getLiveData("monthsAgo", 0)

    val report: LiveData<MonthReport> = combine(
        repos.orders.observeRows(repos.userId, OrderFilter()).asFlow(),
        repos.shops.observePurchases(repos.userId).asFlow(),
        monthsAgo.asFlow()
    ) { orders, purchases, ago ->
        val month = Dates.month(ago)
        CalcEngine.monthReport(orders, purchases, month.from, month.to)
    }.asLiveData()

    fun move(by: Int) { state["monthsAgo"] = ((monthsAgo.value ?: 0) + by).coerceAtLeast(0) }
}

/** One month at a time. */
class ReportsFragment : Fragment(R.layout.fragment_reports) {

    private val vm: ReportsViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentReportsBinding.bind(view)
        b.earlier.setOnClickListener { vm.move(1) }
        b.later.setOnClickListener { vm.move(-1) }
        vm.monthsAgo.observe(viewLifecycleOwner) { ago ->
            b.month.text = Dates.monthLabel(ago)
            b.later.isEnabled = ago > 0
            b.later.alpha = if (ago > 0) 1f else 0.35f
        }
        vm.report.observe(viewLifecycleOwner) { r ->
            val nothing = r.parcels == 0 && r.bought == 0.0
            b.empty.isVisible = nothing
            b.page.isVisible = !nothing
            b.keptLabel.setText(if (r.kept < 0) R.string.you_lost else R.string.you_kept)
            b.kept.text = Money.plain(kotlin.math.abs(r.kept))
            b.sent.text = r.parcels.toString()
            b.cameBack.text = r.returned.toString()

            b.lines.removeAllViews()
            fun line(label: String, value: String) =
                ItemMoneyLineBinding.inflate(LayoutInflater.from(context), b.lines, true).also {
                    it.label.text = label
                    it.value.text = value
                }
            line(getString(R.string.tax_line), Money.plain(r.tax))
            line(getString(R.string.delivery), Money.plain(r.delivery))
            line(getString(R.string.lost_on_returns), Money.plain(r.lostOnReturns))
            line(getString(R.string.bought_from_shops), Money.plain(r.bought))

            b.resellersTitle.isVisible = r.byReseller.isNotEmpty()
            b.resellers.isVisible = r.byReseller.isNotEmpty()
            b.resellers.removeAllViews()
            r.byReseller.forEach { (name, profit) ->
                ItemMoneyLineBinding.inflate(LayoutInflater.from(context), b.resellers, true).apply {
                    label.text = name ?: getString(R.string.deleted_reseller)
                    value.text = Money.plain(profit)
                }
            }
        }
    }
}
