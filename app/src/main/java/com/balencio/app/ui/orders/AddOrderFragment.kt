package com.balencio.app.ui.orders

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.balencio.app.data.model.DispatchedByType
import com.balencio.app.data.model.OrderStatus
import com.balencio.app.data.model.Reseller
import com.balencio.app.data.repository.SessionManager
import com.balencio.app.databinding.FragmentAddOrderBinding
import com.google.android.material.snackbar.Snackbar
import java.text.SimpleDateFormat
import java.util.*

class AddOrderFragment : Fragment() {

    private var _b: FragmentAddOrderBinding? = null
    private val b get() = _b!!
    private val fmt = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    private var selectedDate = System.currentTimeMillis()
    private var resellers: List<Reseller> = emptyList()
    private var selectedResellerId: Long? = null

    private val vm: OrderViewModel by viewModels {
        OrderViewModel.Factory(requireContext(), SessionManager(requireContext()).getUserId())
    }

    override fun onCreateView(inf: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentAddOrderBinding.inflate(inf, c, false); return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        // Date picker
        b.etDate.setText(fmt.format(Date(selectedDate)))
        b.etDate.setOnClickListener {
            val cal = Calendar.getInstance()
            DatePickerDialog(requireContext(), { _, y, m, d ->
                cal.set(y, m, d)
                selectedDate = cal.timeInMillis
                b.etDate.setText(fmt.format(cal.time))
            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
        }

        // Dispatched By toggle
        b.btnMyself.isChecked = true
        b.toggleDispatchedBy.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (isChecked) {
                val isReseller = checkedId == b.btnReseller.id
                b.tilReseller.visibility = if (isReseller) View.VISIBLE else View.GONE
                b.tilRealAmount.visibility = if (isReseller) View.VISIBLE else View.GONE
            }
        }

        // Populate reseller dropdown
        vm.resellers.observe(viewLifecycleOwner) { list ->
            resellers = list
            val names = list.map { it.name }
            val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, names)
            b.spinnerReseller.setAdapter(adapter)
            b.spinnerReseller.setOnItemClickListener { _, _, pos, _ ->
                selectedResellerId = list[pos].id
            }
        }

        b.btnSave.setOnClickListener { saveOrder() }
    }

    private fun saveOrder() {
        val trackingId = b.etTrackingId.text.toString().trim()
        val weight = b.etWeight.text.toString().toDoubleOrNull()
        val parcel = b.etParcelAmount.text.toString().toDoubleOrNull()
        val isReseller = b.btnReseller.isChecked

        if (trackingId.isEmpty() || weight == null || parcel == null) {
            Snackbar.make(b.root, "Please fill all required fields", Snackbar.LENGTH_SHORT).show()
            return
        }

        if (isReseller && selectedResellerId == null) {
            Snackbar.make(b.root, "Please select a reseller", Snackbar.LENGTH_SHORT).show()
            return
        }

        val realAmount = if (isReseller) b.etRealAmount.text.toString().toDoubleOrNull() else null
        if (isReseller && realAmount == null) {
            Snackbar.make(b.root, "Please enter the Real Amount for reseller orders", Snackbar.LENGTH_SHORT).show()
            return
        }

        vm.addOrder(
            trackingId = trackingId,
            orderDate = selectedDate,
            weightKg = weight,
            parcelAmount = parcel,
            dispatchedBy = if (isReseller) DispatchedByType.RESELLER else DispatchedByType.SELF,
            resellerId = if (isReseller) selectedResellerId else null,
            realAmount = realAmount
        )
        Snackbar.make(b.root, "Order saved", Snackbar.LENGTH_SHORT).show()
        findNavController().popBackStack()
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}
