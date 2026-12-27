package com.balencio.app.ui.orders

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.map
import androidx.lifecycle.switchMap
import com.balencio.app.data.Repos
import com.balencio.app.data.model.OrderFilter
import com.balencio.app.data.model.OrderRow
import com.balencio.app.data.model.OrderStatus
import com.balencio.app.ui.kit.DateRange

class OrdersViewModel(app: Application, private val state: SavedStateHandle) : AndroidViewModel(app) {
    private val repos = Repos(app)

    private val _filter = MutableLiveData(
        OrderFilter(
            status = state.get<String>("status")?.let(OrderStatus::valueOf),
            from = state["from"], to = state["to"], resellerId = state["resellerId"], search = state["search"] ?: ""
        )
    )
    val filter: LiveData<OrderFilter> = _filter

    /** switchMap drops the old list as soon as the filter changes, so a late answer cannot replace a newer one. */
    val rows: LiveData<List<OrderRow>> = _filter.switchMap { repos.orders.observeRows(repos.userId, it) }

    /** Added up from the very rows on screen, so the two always agree. */
    val total: LiveData<Double> = rows.map { list -> list.sumOf { it.order.netAmount } }

    val resellerName: LiveData<String?> = _filter.map { it.resellerId }.switchMap { id ->
        repos.resellers.getResellers(repos.userId).map { list -> list.find { it.id == id }?.name }
    }

    fun setStatus(status: OrderStatus?) = change { it.copy(status = status) }
    fun setRange(range: DateRange?) = change { it.copy(from = range?.from, to = range?.to) }
    fun setReseller(id: Long?) = change { it.copy(resellerId = id) }
    fun setSearch(text: String) = change { it.copy(search = text) }
    fun clear() = change { OrderFilter() }

    private fun change(edit: (OrderFilter) -> OrderFilter) {
        val now = _filter.value!!
        val next = edit(now)
        if (next == now) return
        state["status"] = next.status?.name
        state["from"] = next.from
        state["to"] = next.to
        state["resellerId"] = next.resellerId
        state["search"] = next.search
        _filter.value = next
    }
}

val OrderFilter.range: DateRange? get() = if (from != null && to != null) DateRange(from, to) else null
