package com.balencio.app.ui.shops

import android.app.DatePickerDialog
import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import androidx.appcompat.app.AlertDialog
import androidx.core.widget.doOnTextChanged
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
import com.balencio.app.data.model.Purchase
import com.balencio.app.data.model.ShopPayment
import com.balencio.app.databinding.DialogRecordPaymentBinding
import com.balencio.app.databinding.FragmentShopDetailBinding
import com.balencio.app.databinding.ItemPaymentBinding
import com.balencio.app.databinding.ItemPurchaseBinding
import com.google.android.material.snackbar.Snackbar
import java.text.SimpleDateFormat
import java.util.*

class ShopDetailFragment : Fragment() {

    private var _b: FragmentShopDetailBinding? = null
    private val b get() = _b!!
    private val args: ShopDetailFragmentArgs by navArgs()

    private val vm: ShopDetailViewModel by viewModels {
        ShopDetailViewModel.Factory(requireContext(), args.shopId)
    }

    override fun onCreateView(inf: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentShopDetailBinding.inflate(inf, c, false); return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        b.ivBack.setOnClickListener { findNavController().popBackStack() }

        b.btnDeleteShop.setOnClickListener { showDeleteConfirmation() }

        vm.shop.observe(viewLifecycleOwner) { shop ->
            b.tvShopName.text = shop.shopName
        }

        vm.balance.observe(viewLifecycleOwner) { bal ->
            b.tvBalance.text = CalcEngine.formatRs(bal)
            val col = if (bal > 0) R.color.error_500 else R.color.success_500
            b.tvBalance.setTextColor(ContextCompat.getColor(requireContext(), col))
            b.tvNetOutstanding.text = CalcEngine.formatRs(bal)
            b.tvNetOutstanding.setTextColor(ContextCompat.getColor(requireContext(), col))
        }

        vm.totalPurchases.observe(viewLifecycleOwner) { total ->
            b.tvTotalPurchases.text = CalcEngine.formatRs(total ?: 0.0)
        }

        vm.totalPayments.observe(viewLifecycleOwner) { total ->
            b.tvTotalPayments.text = CalcEngine.formatRs(total ?: 0.0)
        }

        val dateFmt = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        val timeFmt = SimpleDateFormat("hh:mm a", Locale.getDefault())

        // Purchases list
        val purAdapter = object : ListAdapter<Purchase, RecyclerView.ViewHolder>(object : DiffUtil.ItemCallback<Purchase>() {
            override fun areItemsTheSame(a: Purchase, b: Purchase) = a.id == b.id
            override fun areContentsTheSame(a: Purchase, b: Purchase) = a == b
        }) {
            override fun onCreateViewHolder(p: ViewGroup, t: Int) =
                object : RecyclerView.ViewHolder(ItemPurchaseBinding.inflate(LayoutInflater.from(p.context), p, false).root) {}
            override fun onBindViewHolder(h: RecyclerView.ViewHolder, pos: Int) {
                val binding = ItemPurchaseBinding.bind(h.itemView)
                val item = getItem(pos)
                binding.tvProductName.text = "${item.productName} ×${item.quantity}"
                val date = Date(item.dateCreated)
                binding.tvDate.text = "${dateFmt.format(date)} • ${timeFmt.format(date)}"
                binding.tvAmount.text = CalcEngine.formatRs(item.totalAmount)
            }
        }
        b.rvPurchases.layoutManager = LinearLayoutManager(requireContext())
        b.rvPurchases.adapter = purAdapter
        b.rvPurchases.isNestedScrollingEnabled = false
        vm.purchases.observe(viewLifecycleOwner) { list ->
            val preview = list.take(2)
            purAdapter.submitList(preview)
            b.emptyPurchases.visibility = if (preview.isEmpty()) View.VISIBLE else View.GONE
        }

        // Payments list
        val payAdapter = object : ListAdapter<ShopPayment, RecyclerView.ViewHolder>(object : DiffUtil.ItemCallback<ShopPayment>() {
            override fun areItemsTheSame(a: ShopPayment, b: ShopPayment) = a.id == b.id
            override fun areContentsTheSame(a: ShopPayment, b: ShopPayment) = a == b
        }) {
            override fun onCreateViewHolder(p: ViewGroup, t: Int) =
                object : RecyclerView.ViewHolder(ItemPaymentBinding.inflate(LayoutInflater.from(p.context), p, false).root) {}
            override fun onBindViewHolder(h: RecyclerView.ViewHolder, pos: Int) {
                val binding = ItemPaymentBinding.bind(h.itemView)
                val item = getItem(pos)
                val date = Date(item.datePaid)
                binding.tvPaymentDate.text = "${dateFmt.format(date)} • ${timeFmt.format(date)}"
                binding.tvPaymentAmount.text = CalcEngine.formatRs(item.amountPaid)
            }
        }
        b.rvPayments.layoutManager = LinearLayoutManager(requireContext())
        b.rvPayments.adapter = payAdapter
        b.rvPayments.isNestedScrollingEnabled = false
        vm.payments.observe(viewLifecycleOwner) { list ->
            val preview = list.take(1)
            payAdapter.submitList(preview)
            b.emptyPayments.visibility = if (preview.isEmpty()) View.VISIBLE else View.GONE
        }

        b.btnAddPurchase.setOnClickListener {
            val action = ShopDetailFragmentDirections.actionShopDetailToAddPurchase(args.shopId)
            findNavController().navigate(action)
        }

        b.tvViewAllPurchases.setOnClickListener {
            val action = ShopDetailFragmentDirections.actionShopDetailToShopTransactions(args.shopId, 0)
            findNavController().navigate(action)
        }

        b.tvViewAllPayments.setOnClickListener {
            val action = ShopDetailFragmentDirections.actionShopDetailToShopTransactions(args.shopId, 1)
            findNavController().navigate(action)
        }

        b.btnRecordPayment.setOnClickListener { showPaymentDialog() }
    }

    private fun showPaymentDialog() {
        val dialogBinding = DialogRecordPaymentBinding.inflate(layoutInflater)
        val dateFmt = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        var selectedDate = System.currentTimeMillis()

        dialogBinding.etDate.setText(dateFmt.format(Date(selectedDate)))
        dialogBinding.etDate.setOnClickListener {
            val cal = Calendar.getInstance().apply { timeInMillis = selectedDate }
            DatePickerDialog(
                requireContext(),
                { _, y, m, d ->
                    cal.set(Calendar.YEAR, y)
                    cal.set(Calendar.MONTH, m)
                    cal.set(Calendar.DAY_OF_MONTH, d)
                    cal.set(Calendar.HOUR_OF_DAY, 0)
                    cal.set(Calendar.MINUTE, 0)
                    cal.set(Calendar.SECOND, 0)
                    cal.set(Calendar.MILLISECOND, 0)
                    selectedDate = cal.timeInMillis
                    dialogBinding.etDate.setText(dateFmt.format(cal.time))
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
            ).show()
        }

        dialogBinding.etAmount.doOnTextChanged { text, _, _, _ ->
            if (!text.isNullOrEmpty()) dialogBinding.tilAmount.error = null
        }

        val dialog = Dialog(requireContext()).apply {
            requestWindowFeature(Window.FEATURE_NO_TITLE)
            setContentView(dialogBinding.root)
            window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }

        dialogBinding.btnCancel.setOnClickListener { dialog.dismiss() }
        dialogBinding.btnSave.setOnClickListener {
            val amt = dialogBinding.etAmount.text.toString().toDoubleOrNull() ?: 0.0
            if (amt <= 0.0) {
                dialogBinding.tilAmount.error = getString(R.string.error_field_required)
                return@setOnClickListener
            }
            vm.recordPayment(amt, selectedDate)
            Snackbar.make(b.root, getString(R.string.payment_recorded), Snackbar.LENGTH_SHORT).show()
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun showDeleteConfirmation() {
        val shopName = vm.shop.value?.shopName ?: "this shop"
        val dialogBinding = com.balencio.app.databinding.DialogDeleteShopBinding.inflate(layoutInflater)
        
        dialogBinding.tvDeleteMessage.text = "Are you sure you want to delete \"$shopName\"? All purchases and payments will be permanently removed."
        
        val dialog = Dialog(requireContext()).apply {
            requestWindowFeature(Window.FEATURE_NO_TITLE)
            setContentView(dialogBinding.root)
            window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }

        dialogBinding.btnCancel.setOnClickListener { dialog.dismiss() }
        dialogBinding.btnDelete.setOnClickListener {
            vm.deleteShop { findNavController().popBackStack() }
            dialog.dismiss()
        }

        dialog.show()
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}
