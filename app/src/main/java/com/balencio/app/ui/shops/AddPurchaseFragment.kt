package com.balencio.app.ui.shops

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.widget.doOnTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.balencio.app.R
import com.balencio.app.databinding.FragmentAddPurchaseBinding
import com.google.android.material.snackbar.Snackbar

class AddPurchaseFragment : Fragment() {

    private var _binding: FragmentAddPurchaseBinding? = null
    private val binding get() = _binding!!
    private val args: AddPurchaseFragmentArgs by navArgs()
    private val vm: ShopDetailViewModel by viewModels {
        ShopDetailViewModel.Factory(requireContext(), args.shopId)
    }

    override fun onCreateView(inf: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _binding = FragmentAddPurchaseBinding.inflate(inf, c, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.etProductName.doOnTextChanged { text, _, _, _ ->
            if (!text.isNullOrEmpty()) binding.tilProductName.error = null
        }
        binding.etQuantity.doOnTextChanged { text, _, _, _ ->
            if (!text.isNullOrEmpty()) binding.tilQuantity.error = null
        }
        binding.etAmount.doOnTextChanged { text, _, _, _ ->
            if (!text.isNullOrEmpty()) binding.tilAmount.error = null
        }

        binding.btnSave.setOnClickListener {
            val name = binding.etProductName.text.toString().trim()
            val qty = binding.etQuantity.text.toString().toIntOrNull() ?: 0
            val amt = binding.etAmount.text.toString().toDoubleOrNull() ?: 0.0

            var isValid = true

            if (name.isEmpty()) {
                binding.tilProductName.error = getString(R.string.error_field_required)
                isValid = false
            } else {
                binding.tilProductName.error = null
            }

            if (qty <= 0) {
                binding.tilQuantity.error = getString(R.string.error_field_required)
                isValid = false
            } else {
                binding.tilQuantity.error = null
            }

            if (amt <= 0.0) {
                binding.tilAmount.error = getString(R.string.error_field_required)
                isValid = false
            } else {
                binding.tilAmount.error = null
            }

            if (!isValid) return@setOnClickListener

            vm.addPurchase(name, qty, amt)
            Snackbar.make(binding.root, "Purchase added", Snackbar.LENGTH_SHORT).show()
            findNavController().popBackStack()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
