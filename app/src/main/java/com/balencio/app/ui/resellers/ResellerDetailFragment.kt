package com.balencio.app.ui.resellers

import com.balencio.app.ui.kit.Money
import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.balencio.app.R
import com.balencio.app.data.engine.CalcEngine
import com.balencio.app.data.model.Order
import com.balencio.app.data.model.OrderStatus
import com.balencio.app.databinding.FragmentResellerDetailBinding
import com.balencio.app.databinding.ItemOrderBinding
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputEditText
import java.text.SimpleDateFormat
import java.util.*

class ResellerDetailFragment : Fragment() {

    private var _b: FragmentResellerDetailBinding? = null
    private val b get() = _b!!
    private val args: ResellerDetailFragmentArgs by navArgs()
    private val fmt = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())

    private val vm: ResellerDetailViewModel by viewModels {
        ResellerDetailViewModel.Factory(requireContext(),
            com.balencio.app.data.repository.SessionManager(requireContext()).getUserId(), args.resellerId)
    }

    override fun onCreateView(inf: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentResellerDetailBinding.inflate(inf, c, false); return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        b.ivBack.setOnClickListener { findNavController().popBackStack() }

        vm.balance.observe(viewLifecycleOwner) { balance ->
            if (balance == null) return@observe
            b.tvResellerName.text = balance.reseller.name
            b.tvPayableProfit.text = Money.rs(balance.owed)
            b.tvPayableProfit.setTextColor(ContextCompat.getColor(requireContext(),
                if (balance.owed >= 0) R.color.success_500 else R.color.error_500))
            b.tvPendingProfit.text = Money.rs(balance.onTheWay)
        }

        val collectedAdapter = orderAdapter()
        b.rvCollectedOrders.layoutManager = LinearLayoutManager(requireContext())
        b.rvCollectedOrders.adapter = collectedAdapter
        vm.collectedOrders.observe(viewLifecycleOwner) { collectedAdapter.submitList(it) }

        val pendingAdapter = orderAdapter()
        b.rvPendingOrders.layoutManager = LinearLayoutManager(requireContext())
        b.rvPendingOrders.adapter = pendingAdapter
        vm.pendingOrders.observe(viewLifecycleOwner) { pendingAdapter.submitList(it) }

        b.btnSettle.setOnClickListener { showSettleDialog() }
    }

    private fun orderAdapter() = object : ListAdapter<Order, RecyclerView.ViewHolder>(DIFF) {
        override fun onCreateViewHolder(p: ViewGroup, t: Int) =
            object : RecyclerView.ViewHolder(
                ItemOrderBinding.inflate(LayoutInflater.from(p.context), p, false).root) {}

        override fun onBindViewHolder(h: RecyclerView.ViewHolder, pos: Int) {
            val bd = ItemOrderBinding.bind(h.itemView)
            val order = getItem(pos)
            bd.tvTrackingId.text = order.trackingId
            bd.tvDate.text = fmt.format(Date(order.orderDate))
            val net = CalcEngine.resellerNetProfitOnOrder(order)
            bd.tvNetAmount.text = Money.rs(net)
            bd.tvNetAmount.setTextColor(ContextCompat.getColor(requireContext(),
                if (net >= 0) R.color.success_500 else R.color.error_500))
            val (chipBg, chipColor, label) = when (order.status) {
                OrderStatus.DISPATCHED -> Triple(R.drawable.bg_chip_dispatched, R.color.status_dispatched, "Dispatched")
                OrderStatus.RECEIVED   -> Triple(R.drawable.bg_chip_received,   R.color.status_received,   "Received")
                OrderStatus.RETURN     -> Triple(R.drawable.bg_chip_return,     R.color.status_return,     "Return")
                OrderStatus.PAID       -> Triple(R.drawable.bg_chip_paid,       R.color.status_paid,       "Paid")
            }
            bd.statusDot.setBackgroundResource(R.drawable.dot_dispatched)
            bd.tvStatus.setBackgroundResource(chipBg)
            bd.tvStatus.setTextColor(ContextCompat.getColor(requireContext(), chipColor))
            bd.tvStatus.text = label
        }
    }

    private fun showSettleDialog() {
        val input = TextInputEditText(requireContext()).apply {
            hint = "Payout Amount (Rs.)"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or
                    android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        }
        AlertDialog.Builder(requireContext())
            .setTitle("Settle Payout")
            .setView(input)
            .setPositiveButton("Settle") { _, _ ->
                val amt = input.text.toString().toDoubleOrNull() ?: return@setPositiveButton
                vm.settlePayout(amt)
                Snackbar.make(b.root, "Payout settled", Snackbar.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    companion object {
        val DIFF = object : DiffUtil.ItemCallback<Order>() {
            override fun areItemsTheSame(a: Order, b: Order) = a.id == b.id
            override fun areContentsTheSame(a: Order, b: Order) = a == b
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}
