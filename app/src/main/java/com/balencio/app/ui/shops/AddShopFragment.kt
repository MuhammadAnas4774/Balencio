package com.balencio.app.ui.shops

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.core.widget.doOnTextChanged
import com.balencio.app.data.engine.CalcEngine
import com.balencio.app.databinding.FragmentAddShopBinding
import com.google.android.material.snackbar.Snackbar

class AddShopFragment : Fragment() {

    private var _binding: FragmentAddShopBinding? = null
    private val binding get() = _binding!!

    private val vm: ShopViewModel by viewModels {
        ShopViewModel.Factory(requireContext(),
            com.balencio.app.data.repository.SessionManager(requireContext()).getUserId())
    }

    override fun onCreateView(inf: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _binding = FragmentAddShopBinding.inflate(inf, c, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.etShopName.doOnTextChanged { text, _, _, _ ->
            if (!text.isNullOrEmpty()) binding.tilShopName.error = null
        }
        binding.etPhone.doOnTextChanged { text, _, _, _ ->
            if (!text.isNullOrEmpty()) binding.tilPhone.error = null
        }

        binding.btnSave.setOnClickListener {
            val name = binding.etShopName.text.toString().trim()
            val phone = binding.etPhone.text.toString().trim()
            val account = binding.etAccount.text.toString().trim()
            val balanceStr = binding.etBalance.text.toString().trim()
            val initialBalance = balanceStr.toDoubleOrNull() ?: 0.0

            var isValid = true

            if (name.isEmpty()) {
                binding.tilShopName.error = getString(com.balencio.app.R.string.error_field_required)
                isValid = false
            } else {
                binding.tilShopName.error = null
            }

            if (phone.isEmpty()) {
                binding.tilPhone.error = getString(com.balencio.app.R.string.error_field_required)
                isValid = false
            } else {
                binding.tilPhone.error = null
            }

            if (!isValid) {
                return@setOnClickListener
            }
            vm.addShop(name, phone, account, initialBalance)
            Snackbar.make(binding.root, "Shop saved", Snackbar.LENGTH_SHORT).show()
            findNavController().popBackStack()
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _binding = null }
}
