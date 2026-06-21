package com.balencio.app.ui.shops

import android.app.DatePickerDialog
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
import com.balencio.app.data.model.Purchase
import com.balencio.app.data.model.ShopPayment
import com.balencio.app.databinding.FragmentShopTransactionsBinding
import com.balencio.app.databinding.ItemPaymentBinding
import com.balencio.app.databinding.ItemPurchaseBinding
import com.balencio.app.data.engine.CalcEngine
import java.text.SimpleDateFormat
import java.util.*

class ShopTransactionsFragment : Fragment() {

    private var _binding: FragmentShopTransactionsBinding? = null
    private val binding get() = _binding!!
    private val args: ShopTransactionsFragmentArgs by navArgs()
    
    private val vm: ShopTransactionsViewModel by viewModels {
        ShopTransactionsViewModel.Factory(requireContext(), args.shopId, args.transactionType)
    }

    private val dateFmt = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    private val timeFmt = SimpleDateFormat("hh:mm a", Locale.getDefault())

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentShopTransactionsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnBack.setOnClickListener {
            findNavController().navigateUp()
        }

        setupDateFilter()
        applySectionTheme()
        binding.rvTransactions.layoutManager = LinearLayoutManager(requireContext())

        // 0 for Purchases, 1 for Payments
        if (args.transactionType == 0) {
            binding.tvTitle.text = "All Purchases"
            val purAdapter = object : ListAdapter<Purchase, RecyclerView.ViewHolder>(object : DiffUtil.ItemCallback<Purchase>() {
                override fun areItemsTheSame(a: Purchase, b: Purchase) = a.id == b.id
                override fun areContentsTheSame(a: Purchase, b: Purchase) = a == b
            }) {
                override fun onCreateViewHolder(p: ViewGroup, t: Int) =
                    object : RecyclerView.ViewHolder(ItemPurchaseBinding.inflate(LayoutInflater.from(p.context), p, false).root) {}
                override fun onBindViewHolder(h: RecyclerView.ViewHolder, pos: Int) {
                    val bItem = ItemPurchaseBinding.bind(h.itemView)
                    val item = getItem(pos)
                    bItem.tvProductName.text = item.productName
                    val date = Date(item.dateCreated)
                    bItem.tvDate.text = "${dateFmt.format(date)} • ${timeFmt.format(date)}"
                    bItem.tvAmount.text = CalcEngine.formatRs(item.totalAmount)
                }
            }
            binding.rvTransactions.adapter = purAdapter
            vm.filteredPurchases.observe(viewLifecycleOwner) { list ->
                purAdapter.submitList(list)
                binding.emptyTransactions.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
            }
        } else {
            binding.tvTitle.text = "All Payments"
            val payAdapter = object : ListAdapter<ShopPayment, RecyclerView.ViewHolder>(object : DiffUtil.ItemCallback<ShopPayment>() {
                override fun areItemsTheSame(a: ShopPayment, b: ShopPayment) = a.id == b.id
                override fun areContentsTheSame(a: ShopPayment, b: ShopPayment) = a == b
            }) {
                override fun onCreateViewHolder(p: ViewGroup, t: Int) =
                    object : RecyclerView.ViewHolder(ItemPaymentBinding.inflate(LayoutInflater.from(p.context), p, false).root) {}
                override fun onBindViewHolder(h: RecyclerView.ViewHolder, pos: Int) {
                    val bItem = ItemPaymentBinding.bind(h.itemView)
                    val item = getItem(pos)
                    val date = Date(item.datePaid)
                    bItem.tvPaymentDate.text = "${dateFmt.format(date)} • ${timeFmt.format(date)}"
                    bItem.tvPaymentAmount.text = CalcEngine.formatRs(item.amountPaid)
                }
            }
            binding.rvTransactions.adapter = payAdapter
            vm.filteredPayments.observe(viewLifecycleOwner) { list ->
                payAdapter.submitList(list)
                binding.emptyTransactions.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
            }
        }
    }

    private fun applySectionTheme() {
        if (args.transactionType != 1) return
        val ctx = requireContext()
        val green = ContextCompat.getColor(ctx, R.color.success_500)
        binding.cardDateFilter.setCardBackgroundColor(ContextCompat.getColor(ctx, R.color.payment_surface_light))
        binding.cardDateFilterIcon.setCardBackgroundColor(ContextCompat.getColor(ctx, R.color.payment_surface_icon))
        binding.ivDateFilterCalendar.setColorFilter(green)
        binding.tvDateFilterValue.setTextColor(green)
        binding.ivDateFilterArrow.setColorFilter(green)
        // Update empty state icon/colours for payments
        binding.emptyTransactionsIconCard.setCardBackgroundColor(ContextCompat.getColor(ctx, R.color.payment_surface_light))
        binding.emptyTransactionsIcon.setImageResource(R.drawable.ic_wallet)
        binding.emptyTransactionsIcon.setColorFilter(green)
        binding.tvEmptySubtitle.text = "No payments recorded for this period"
    }

    private fun setupDateFilter() {
        binding.cardDateFilter.setOnClickListener { showDatePicker() }
        binding.cardDateFilter.setOnLongClickListener {
            vm.selectedDate.value = null
            true
        }
        vm.selectedDate.observe(viewLifecycleOwner) { date ->
            binding.tvDateFilterValue.text = if (date == null) "All Time" else dateFmt.format(Date(date))
        }
    }

    private fun showDatePicker() {
        val cal = Calendar.getInstance()
        vm.selectedDate.value?.let { cal.timeInMillis = it }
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
                vm.selectedDate.value = cal.timeInMillis
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
