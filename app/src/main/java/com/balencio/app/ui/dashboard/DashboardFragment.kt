package com.balencio.app.ui.dashboard

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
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

        // ── User Profile ─────────────────────────────────────────────────────
        vm.user.observe(viewLifecycleOwner) { user ->
            if (user != null) {
                val firstName = user.fullName.split(" ").firstOrNull() ?: user.fullName
                binding.tvUserName.text = firstName
                binding.tvUserPhone.text = user.phoneNumber
                binding.tvUserInitial.text = firstName.firstOrNull()?.uppercase() ?: "U"
            } else {
                binding.tvUserName.text = "User"
                binding.tvUserPhone.text = "—"
                binding.tvUserInitial.text = "U"
            }
        }

        binding.cardResellers.setOnClickListener {
            // Future: Navigate to resellers
        }

        binding.tvViewDetails.setOnClickListener {
            findNavController().navigate(R.id.action_dashboard_to_debtDetails)
        }

        // ── Total Debt Hero Card ─────────────────────────────────────────────
        vm.totalDebt.observe(viewLifecycleOwner) { debt ->
            binding.tvTotalDebt.text = CalcEngine.formatRs(debt)

            if (debt > 0) {
                // In Debt — red money, red badge, red wave, red wallet bg
                binding.tvTotalDebt.setTextColor(ContextCompat.getColor(requireContext(), R.color.error_500))
                binding.cardDebtBadge.setCardBackgroundColor(ContextCompat.getColor(requireContext(), R.color.error_500))
                binding.cardWalletIcon.setCardBackgroundColor(ContextCompat.getColor(requireContext(), R.color.error_surface_light))
                binding.cardWalletIcon.strokeColor = ContextCompat.getColor(requireContext(), R.color.error_surface_icon)
                binding.tvDebtBadgeLabel.text = "In Debt"
                binding.ivDebtBadgeIcon.setImageResource(R.drawable.ic_check_circle_small)
                binding.ivDebtBadgeIcon.setColorFilter(ContextCompat.getColor(requireContext(), R.color.surface_0))
                binding.ivDebtWave.setImageResource(R.drawable.ic_wave_chart_red)
            } else {
                // All Clear — green money, green badge, green wave, peach wallet bg
                binding.tvTotalDebt.setTextColor(ContextCompat.getColor(requireContext(), R.color.success_500))
                binding.cardDebtBadge.setCardBackgroundColor(ContextCompat.getColor(requireContext(), R.color.success_500))
                binding.cardWalletIcon.setCardBackgroundColor(ContextCompat.getColor(requireContext(), R.color.payment_surface_light))
                binding.cardWalletIcon.strokeColor = ContextCompat.getColor(requireContext(), R.color.payment_border)
                binding.tvDebtBadgeLabel.text = "All Clear"
                binding.ivDebtBadgeIcon.setImageResource(R.drawable.ic_check_circle_small)
                binding.ivDebtBadgeIcon.clearColorFilter()
                binding.ivDebtWave.setImageResource(R.drawable.ic_wave_chart_green)
            }
        }

        // ── Shops Breakdown ──────────────────────────────────────────────────
        vm.totalPayableToShops.observe(viewLifecycleOwner) { amount ->
            binding.tvShopsDebt.text = CalcEngine.formatRs(amount)
            val color = if (amount > 0) R.color.error_500 else R.color.ink_900
            binding.tvShopsDebt.setTextColor(ContextCompat.getColor(requireContext(), color))
        }

        // ── Resellers Breakdown ──────────────────────────────────────────────
        vm.totalResellerProfitOwed.observe(viewLifecycleOwner) { amount ->
            binding.tvResellersDebt.text = CalcEngine.formatRs(amount)
            val color = if (amount > 0) R.color.success_500 else R.color.ink_900
            binding.tvResellersDebt.setTextColor(ContextCompat.getColor(requireContext(), color))
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
