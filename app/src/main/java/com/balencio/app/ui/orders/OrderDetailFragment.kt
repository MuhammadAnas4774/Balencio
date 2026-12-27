package com.balencio.app.ui.orders

import com.balencio.app.ui.kit.Money
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.balencio.app.R
import com.balencio.app.data.engine.CalcEngine
import com.balencio.app.data.model.DispatchedByType
import com.balencio.app.data.model.Order
import com.balencio.app.data.model.OrderStatus
import com.balencio.app.data.repository.SessionManager
import com.balencio.app.databinding.FragmentOrderDetailBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import java.text.SimpleDateFormat
import java.util.*

class OrderDetailFragment : Fragment() {
    private var _b: FragmentOrderDetailBinding? = null
    private val b get() = _b!!
    private val args: OrderDetailFragmentArgs by navArgs()
    private val fmt = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    private var shown: Order? = null
    private val vm: OrderViewModel by viewModels {
        OrderViewModel.Factory(requireContext(), SessionManager(requireContext()).getUserId())
    }

    override fun onCreateView(inf: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentOrderDetailBinding.inflate(inf, c, false); return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        b.ivBack.setOnClickListener { findNavController().popBackStack() }
        vm.observeOrder(args.orderId).observe(viewLifecycleOwner) { row ->
            val order = row?.order ?: return@observe
            shown = order
            b.tvTrackingId.text = order.trackingId
            b.tvDate.text = fmt.format(Date(order.orderDate))
            b.tvParcelAmount.text = Money.rs(order.parcelAmount)
            b.tvTax.text = "− ${Money.rs(order.taxAmount)}"
            b.tvDelivery.text = "− ${Money.rs(order.deliveryCharge)}"
            b.tvNetAmount.text = Money.rs(order.netAmount)
            val (chipBg, chipColor, label) = when (order.status) {
                OrderStatus.DISPATCHED -> Triple(R.drawable.bg_chip_dispatched, R.color.status_dispatched, "Dispatched")
                OrderStatus.RECEIVED   -> Triple(R.drawable.bg_chip_received,   R.color.status_received,   "Received")
                OrderStatus.RETURN     -> Triple(R.drawable.bg_chip_return,     R.color.status_return,     "Return")
                OrderStatus.PAID       -> Triple(R.drawable.bg_chip_paid,       R.color.status_paid,       "Paid")
            }
            b.tvStatus.setBackgroundResource(chipBg)
            b.tvStatus.setTextColor(ContextCompat.getColor(requireContext(), chipColor))
            b.tvStatus.text = label
            if (order.dispatchedByType == DispatchedByType.RESELLER) {
                b.resellerSection.visibility = View.VISIBLE
                b.tvGrossProfit.text = Money.rs(order.parcelAmount - (order.realAmount ?: order.parcelAmount))
                val net = CalcEngine.resellerNetProfitOnOrder(order)
                b.tvResellerNetProfit.text = Money.rs(net)
                b.tvResellerNetProfit.setTextColor(ContextCompat.getColor(requireContext(),
                    if (net >= 0) R.color.purple_600 else R.color.error_500))
                b.tvNetAmount.text = Money.rs(order.netAmount)
                b.rowTax.visibility = View.GONE
            }
        }
        b.btnChangeStatus.setOnClickListener {
            val statuses = arrayOf("Dispatched", "Received", "Return", "Paid")
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Change Status")
                .setItems(statuses) { _, which ->
                    val s = when (which) {
                        0 -> OrderStatus.DISPATCHED; 1 -> OrderStatus.RECEIVED
                        2 -> OrderStatus.RETURN; else -> OrderStatus.PAID
                    }
                    shown?.let { vm.updateStatus(it, s) }
                    Snackbar.make(b.root, "Status updated", Snackbar.LENGTH_SHORT).show()
                }.show()
        }
    }
    override fun onDestroyView() { super.onDestroyView(); _b = null }
}
