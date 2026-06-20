package com.balencio.app.ui.shops

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.balencio.app.R
import com.balencio.app.data.model.Shop
import com.balencio.app.data.repository.SessionManager
import com.balencio.app.databinding.FragmentShopsBinding
import androidx.core.widget.doOnTextChanged
import kotlinx.coroutines.launch

class ShopsFragment : Fragment() {

    private var _binding: FragmentShopsBinding? = null
    private val binding get() = _binding!!

    private val vm: ShopViewModel by viewModels {
        ShopViewModel.Factory(requireContext(), SessionManager(requireContext()).getUserId())
    }

    override fun onCreateView(inf: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _binding = FragmentShopsBinding.inflate(inf, c, false)
        return binding.root
    }

    private var allShops: List<Shop> = emptyList()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val adapter = ShopAdapter(
            onClick = { shop ->
                val action = ShopsFragmentDirections.actionShopsToShopDetail(shop.id)
                findNavController().navigate(action)
            }
        )

        binding.rvShops.layoutManager = LinearLayoutManager(requireContext())
        binding.rvShops.adapter = adapter

        vm.shops.observe(viewLifecycleOwner) { shops ->
            allShops = shops
            // Load all balances first, then filter so search always has accurate values
            lifecycleScope.launch {
                val balanceMap = mutableMapOf<Long, Double>()
                shops.forEach { shop ->
                    balanceMap[shop.id] = vm.getShopBalance(shop.id)
                }
                adapter.updateBalances(balanceMap)
                filterShops(binding.etSearch.text?.toString() ?: "")
            }
        }

        binding.btnSearch.setOnClickListener {
            binding.tilSearch.visibility = if (binding.tilSearch.visibility == View.VISIBLE) {
                binding.etSearch.text?.clear()
                View.GONE
            } else {
                View.VISIBLE
            }
        }

        binding.etSearch.doOnTextChanged { text, _, _, _ ->
            filterShops(text?.toString() ?: "")
        }

        binding.fab.setOnClickListener {
            findNavController().navigate(R.id.addShopFragment)
        }
    }

    private fun filterShops(query: String) {
        val filtered = if (query.isEmpty()) {
            allShops
        } else {
            allShops.filter { it.shopName.contains(query, ignoreCase = true) || it.phoneNumber.contains(query, ignoreCase = true) }
        }
        (binding.rvShops.adapter as ShopAdapter).submitList(filtered)
        binding.tvEmpty.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
    }

    override fun onDestroyView() { super.onDestroyView(); _binding = null }
}
