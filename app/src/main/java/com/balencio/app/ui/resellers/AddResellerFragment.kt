package com.balencio.app.ui.resellers

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.balencio.app.data.repository.SessionManager
import com.balencio.app.databinding.FragmentAddResellerBinding
import com.google.android.material.snackbar.Snackbar

class AddResellerFragment : Fragment() {

    private var _b: FragmentAddResellerBinding? = null
    private val b get() = _b!!

    private val vm: ResellerViewModel by viewModels {
        ResellerViewModel.Factory(requireContext(), SessionManager(requireContext()).getUserId())
    }

    override fun onCreateView(inf: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentAddResellerBinding.inflate(inf, c, false); return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        b.btnSave.setOnClickListener {
            val name    = b.etName.text.toString().trim()
            val phone   = b.etPhone.text.toString().trim()
            val account = b.etAccount.text.toString().trim()
            val address = b.etAddress.text.toString().trim()
            if (name.isEmpty() || phone.isEmpty() || account.isEmpty() || address.isEmpty()) {
                Snackbar.make(b.root, "Please fill all fields", Snackbar.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            vm.addReseller(name, phone, account, address)
            Snackbar.make(b.root, "Reseller added", Snackbar.LENGTH_SHORT).show()
            findNavController().popBackStack()
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}
