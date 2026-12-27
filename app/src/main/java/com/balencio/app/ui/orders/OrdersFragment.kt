package com.balencio.app.ui.orders

import com.balencio.app.ui.kit.Money
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AnimationUtils
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.balencio.app.R
import com.balencio.app.data.model.Order
import com.balencio.app.data.model.OrderStatus
import com.balencio.app.data.repository.SessionManager
import com.balencio.app.databinding.FragmentOrdersBinding
import com.balencio.app.databinding.ItemOrderBinding
import java.text.SimpleDateFormat
import java.util.*

class OrdersFragment : Fragment() {

    private var _b: FragmentOrdersBinding? = null
    private val b get() = _b!!
    private val fmt = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())

    private val vm: OrderViewModel by viewModels {
        OrderViewModel.Factory(requireContext(), SessionManager(requireContext()).getUserId())
    }

    override fun onCreateView(inf: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentOrdersBinding.inflate(inf, c, false); return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val adapter = object : ListAdapter<Order, RecyclerView.ViewHolder>(DIFF) {
            override fun onCreateViewHolder(p: ViewGroup, t: Int) =
                object : RecyclerView.ViewHolder(
                    ItemOrderBinding.inflate(LayoutInflater.from(p.context), p, false).root) {}

            override fun onBindViewHolder(h: RecyclerView.ViewHolder, pos: Int) {
                val bd = ItemOrderBinding.bind(h.itemView)
                val order = getItem(pos)
                bd.tvTrackingId.text = order.trackingId
                bd.tvDate.text = fmt.format(Date(order.orderDate))
                bd.tvNetAmount.text = Money.rs(order.netAmount)
                applyStatus(bd, order.status)
                h.itemView.setOnClickListener {
                    val action = OrdersFragmentDirections.actionOrdersToOrderDetail(order.id)
                    findNavController().navigate(action)
                }
            }
        }

        b.rvOrders.layoutManager = LinearLayoutManager(requireContext())
        b.rvOrders.adapter = adapter

        vm.rows.observe(viewLifecycleOwner) { rows ->
            val orders = rows.map { it.order }
            adapter.submitList(orders)
            b.tvEmpty.visibility = if (orders.isEmpty()) View.VISIBLE else View.GONE
        }

        vm.total.observe(viewLifecycleOwner) { total ->
            b.tvSubtotal.text = Money.rs(total)
        }

        // Status chip filters
        b.chipAll.setOnClickListener { vm.changeFilter { it.copy(status = null) } }
        b.chipDispatched.setOnClickListener { vm.changeFilter { it.copy(status = OrderStatus.DISPATCHED) } }
        b.chipReceived.setOnClickListener { vm.changeFilter { it.copy(status = OrderStatus.RECEIVED) } }
        b.chipReturn.setOnClickListener { vm.changeFilter { it.copy(status = OrderStatus.RETURN) } }
        b.chipPaid.setOnClickListener { vm.changeFilter { it.copy(status = OrderStatus.PAID) } }

        b.fab.setOnClickListener {
            findNavController().navigate(R.id.addOrderFragment)
        }
    }

    private fun applyStatus(bd: ItemOrderBinding, status: OrderStatus) {
        val (dotRes, chipBg, chipColor, label) = when (status) {
            OrderStatus.DISPATCHED -> listOf(R.drawable.dot_dispatched, R.drawable.bg_chip_dispatched, R.color.status_dispatched, "Dispatched")
            OrderStatus.RECEIVED   -> listOf(R.drawable.dot_received,   R.drawable.bg_chip_received,   R.color.status_received,   "Received")
            OrderStatus.RETURN     -> listOf(R.drawable.dot_return,     R.drawable.bg_chip_return,     R.color.status_return,     "Return")
            OrderStatus.PAID       -> listOf(R.drawable.dot_paid,       R.drawable.bg_chip_paid,       R.color.status_paid,       "Paid")
        }
        bd.statusDot.setBackgroundResource(dotRes as Int)
        bd.tvStatus.setBackgroundResource(chipBg as Int)
        bd.tvStatus.setTextColor(ContextCompat.getColor(requireContext(), chipColor as Int))
        bd.tvStatus.text = label as String
        // Color the amount by status
        val amountColor = when (status) {
            OrderStatus.PAID       -> R.color.success_500
            OrderStatus.RETURN     -> R.color.coral_400
            OrderStatus.RECEIVED   -> R.color.status_received
            OrderStatus.DISPATCHED -> R.color.ink_900
        }
        bd.tvNetAmount.setTextColor(ContextCompat.getColor(requireContext(), amountColor))
    }

    companion object {
        val DIFF = object : DiffUtil.ItemCallback<Order>() {
            override fun areItemsTheSame(a: Order, b: Order) = a.id == b.id
            override fun areContentsTheSame(a: Order, b: Order) = a == b
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}
