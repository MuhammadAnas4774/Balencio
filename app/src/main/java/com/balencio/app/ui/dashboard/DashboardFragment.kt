package com.balencio.app.ui.dashboard

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.balencio.app.R
import com.balencio.app.data.engine.CalcEngine
import com.balencio.app.data.repository.SessionManager
import com.balencio.app.databinding.FragmentDashboardBinding

class DashboardFragment : Fragment() {

    private var _binding: FragmentDashboardBinding? = null
    private val binding get() = _binding!!

    private val vm: DashboardViewModel by viewModels {
        val userId = SessionManager(requireContext()).getUserId()
        DashboardViewModel.Factory(requireContext(), userId)
    }

    override fun onCreateView(inf: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _binding = FragmentDashboardBinding.inflate(inf, c, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        // Set stat card labels
        binding.cardParcels.tvStatLabel.text = getString(R.string.total_parcels)
        binding.cardShops.tvStatLabel.text = getString(R.string.payable_shops)
        binding.cardExpected.tvStatLabel.text = getString(R.string.expected_receivable)
        binding.cardCollected.tvStatLabel.text = getString(R.string.already_collected)
        binding.cardResellers.tvStatLabel.text = getString(R.string.reseller_profit_owed)

        vm.netBusinessPosition.observe(viewLifecycleOwner) { net ->
            binding.tvNetPosition.text = CalcEngine.formatRs(net)
            val color = if (net >= 0) R.color.success_500 else R.color.error_500
            binding.tvNetPosition.setTextColor(ContextCompat.getColor(requireContext(), color))
        }

        vm.totalParcels.observe(viewLifecycleOwner) {
            binding.cardParcels.tvStatValue.text = it.toString()
        }

        vm.totalPayableToShops.observe(viewLifecycleOwner) {
            binding.cardShops.tvStatValue.text = CalcEngine.formatRs(it)
            binding.cardShops.tvStatValue.setTextColor(
                ContextCompat.getColor(requireContext(),
                    if (it > 0) R.color.error_500 else R.color.ink_900)
            )
        }

        vm.expectedReceivable.observe(viewLifecycleOwner) {
            binding.cardExpected.tvStatValue.text = CalcEngine.formatRs(it)
        }

        vm.alreadyCollected.observe(viewLifecycleOwner) {
            binding.cardCollected.tvStatValue.text = CalcEngine.formatRs(it)
            binding.cardCollected.tvStatValue.setTextColor(
                ContextCompat.getColor(requireContext(), R.color.success_500))
        }

        vm.totalResellerProfitOwed.observe(viewLifecycleOwner) {
            binding.cardResellers.tvStatValue.text = CalcEngine.formatRs(it)
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _binding = null }
}
