package com.balencio.app.ui.dashboard

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.balencio.app.databinding.FragmentDebtDetailsBinding
import com.balencio.app.data.repository.SessionManager
import com.github.mikephil.charting.animation.Easing
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import com.github.mikephil.charting.formatter.PercentFormatter
import com.github.mikephil.charting.formatter.ValueFormatter

class DebtDetailsFragment : Fragment() {

    private var _binding: FragmentDebtDetailsBinding? = null
    private val binding get() = _binding!!

    private val vm: DashboardViewModel by viewModels {
        val userId = SessionManager(requireContext()).getUserId()
        DashboardViewModel.Factory(requireContext(), userId)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDebtDetailsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnBack.setOnClickListener {
            findNavController().navigateUp()
        }

        setupPieChart()
        updateUI(0f, 0f) // Empty initial state

        // Observe real data and update both charts
        vm.totalPayableToShops.observe(viewLifecycleOwner) { shopsDebt ->
            val resellersDebt = vm.totalResellerProfitOwed.value ?: 0.0
            updateUI(shopsDebt.toFloat(), resellersDebt.toFloat())
        }

        vm.totalResellerProfitOwed.observe(viewLifecycleOwner) { resellersDebt ->
            val shopsDebt = vm.totalPayableToShops.value ?: 0.0
            updateUI(shopsDebt.toFloat(), resellersDebt.toFloat())
        }
    }

    private fun updateUI(shopsDebt: Float, resellersDebt: Float) {
        if (shopsDebt <= 0f && resellersDebt <= 0f) {
            binding.groupGraphs.visibility = View.GONE
            binding.llEmptyState.visibility = View.VISIBLE
        } else {
            binding.groupGraphs.visibility = View.VISIBLE
            binding.llEmptyState.visibility = View.GONE
            updatePieChart(shopsDebt, resellersDebt)
            setupBarChart(shopsDebt, resellersDebt)
        }
    }

    // ── PIE CHART ─────────────────────────────────────────────────────────────

    private fun setupPieChart() {
        binding.pieChart.apply {
            description.isEnabled = false
            setUsePercentValues(true)
            centerText = "Debt\nBreakdown"
            setCenterTextSize(15f)
            setCenterTextColor(Color.parseColor("#1E1B33"))  // ink_900
            setHoleColor(Color.WHITE)
            setTransparentCircleColor(Color.parseColor("#F7F5F2"))  // surface_50
            setTransparentCircleAlpha(80)
            holeRadius = 55f
            transparentCircleRadius = 60f
            legend.isEnabled = false  // We use our own custom legends
            setDrawEntryLabels(false) // Remove names on slices
        }
        updatePieChart(0f, 0f)
    }

    private fun updatePieChart(shopsDebt: Float, resellersDebt: Float) {
        val pieEntries = mutableListOf<PieEntry>()
        if (shopsDebt > 0) pieEntries.add(PieEntry(shopsDebt))
        if (resellersDebt > 0) pieEntries.add(PieEntry(resellersDebt))
        if (pieEntries.isEmpty()) pieEntries.add(PieEntry(1f))

        val dataSet = PieDataSet(pieEntries, "").apply {
            // Light theme-matching colors
            colors = listOf(
                Color.parseColor("#F0C38E"), // Peach (theme match)
                Color.parseColor("#9490D4")  // Light Purple (theme match)
            )
            valueTextSize = 13f
            sliceSpace = 3f
            selectionShift = 8f
        }
        // Alternating text colors: peach slice → purple text, purple slice → peach text
        dataSet.setValueTextColors(listOf(
            Color.parseColor("#48426D"), // Purple text on Peach slice
            Color.parseColor("#F0C38E")  // Peach text on Purple slice
        ))

        val pieData = PieData(dataSet)
        pieData.setValueFormatter(PercentFormatter(binding.pieChart))

        binding.pieChart.apply {
            data = pieData
            animateY(1000, Easing.EaseInOutQuad)
            invalidate()
        }
    }

    // ── BAR CHART ─────────────────────────────────────────────────────────────

    private fun setupBarChart(shopsDebt: Float, resellersDebt: Float) {
        // One grouped bar: Shops (index 0) and Resellers (index 1) side by side
        val shopsEntry = BarEntry(0f, shopsDebt)
        val resellersEntry = BarEntry(1f, resellersDebt)

        val shopsDataSet = BarDataSet(listOf(shopsEntry), "Shops").apply {
            color = Color.parseColor("#F0C38E")    // Light Peach (theme)
            valueTextColor = Color.parseColor("#48426D")
            valueTextSize = 11f
        }

        val resellersDataSet = BarDataSet(listOf(resellersEntry), "Resellers").apply {
            color = Color.parseColor("#9490D4")   // Light Purple (theme)
            valueTextColor = Color.parseColor("#48426D")
            valueTextSize = 11f
        }

        val barData = BarData(shopsDataSet, resellersDataSet).apply {
            barWidth = 0.35f
        }

        val xLabels = listOf("Shops", "Resellers")

        binding.barChart.apply {
            data = barData
            description.isEnabled = false
            legend.isEnabled = false
            setFitBars(true)
            setDrawGridBackground(false)
            setBackgroundColor(Color.WHITE)

            // X Axis
            xAxis.apply {
                valueFormatter = object : ValueFormatter() {
                    override fun getFormattedValue(value: Float): String {
                        return if (value.toInt() < xLabels.size) xLabels[value.toInt()] else ""
                    }
                }
                setDrawGridLines(false)
                textColor = Color.parseColor("#1E1B33")  // ink_900
                textSize = 12f
                granularity = 1f
                setDrawAxisLine(false)
                position = com.github.mikephil.charting.components.XAxis.XAxisPosition.BOTTOM
                setCenterAxisLabels(false)
                yOffset = 8f  // push labels down so they don't clip
            }

            setExtraBottomOffset(16f)  // extra room for x-axis labels

            // Left Y Axis
            axisLeft.apply {
                textColor = Color.parseColor("#8884A3")  // ink_500
                setDrawGridLines(true)
                gridColor = Color.parseColor("#E7E4F0")  // ink_100
                setDrawAxisLine(false)
                axisMinimum = 0f
            }

            axisRight.isEnabled = false
            animateY(1000, Easing.EaseInOutQuad)
            invalidate()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
