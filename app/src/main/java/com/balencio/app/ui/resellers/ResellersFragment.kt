package com.balencio.app.ui.resellers

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.balencio.app.R
import com.balencio.app.data.engine.CalcEngine
import com.balencio.app.data.model.ResellerBalance
import com.balencio.app.ui.kit.Money
import com.balencio.app.data.repository.SessionManager
import com.balencio.app.databinding.FragmentResellersBinding
import com.balencio.app.databinding.ItemResellerBinding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ResellersFragment : Fragment() {

    private var _b: FragmentResellersBinding? = null
    private val b get() = _b!!

    private val vm: ResellerViewModel by viewModels {
        ResellerViewModel.Factory(requireContext(), SessionManager(requireContext()).getUserId())
    }

    override fun onCreateView(inf: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentResellersBinding.inflate(inf, c, false); return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val adapter = object : ListAdapter<ResellerBalance, RecyclerView.ViewHolder>(DIFF) {
            override fun onCreateViewHolder(p: ViewGroup, t: Int) =
                object : RecyclerView.ViewHolder(
                    ItemResellerBinding.inflate(LayoutInflater.from(p.context), p, false).root) {}

            override fun onBindViewHolder(h: RecyclerView.ViewHolder, pos: Int) {
                val bd = ItemResellerBinding.bind(h.itemView)
                val balance = getItem(pos)
                val reseller = balance.reseller
                bd.tvName.text = reseller.name
                bd.tvPhone.text = reseller.phoneNumber
                bd.tvInitial.text = reseller.name.firstOrNull()?.uppercase() ?: "R"
                bd.tvProfit.text = Money.rs(balance.owed)
                h.itemView.setOnClickListener {
                    val action = ResellersFragmentDirections
                        .actionResellersToResellerDetail(reseller.id)
                    findNavController().navigate(action)
                }
            }
        }

        b.rvResellers.layoutManager = LinearLayoutManager(requireContext())
        b.rvResellers.adapter = adapter

        vm.balances.observe(viewLifecycleOwner) { list ->
            adapter.submitList(list)
            b.tvEmpty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
        }

        b.fab.setOnClickListener { findNavController().navigate(R.id.addResellerFragment) }
    }

    companion object {
        val DIFF = object : DiffUtil.ItemCallback<ResellerBalance>() {
            override fun areItemsTheSame(a: ResellerBalance, b: ResellerBalance) = a.reseller.id == b.reseller.id
            override fun areContentsTheSame(a: ResellerBalance, b: ResellerBalance) = a == b
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}
