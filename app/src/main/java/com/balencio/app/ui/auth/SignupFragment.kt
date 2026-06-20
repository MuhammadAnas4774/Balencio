package com.balencio.app.ui.auth

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.widget.doOnTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.balencio.app.R
import com.balencio.app.databinding.FragmentSignupBinding
import com.balencio.app.ui.MainActivity
import kotlinx.coroutines.launch

class SignupFragment : Fragment() {

    private var _binding: FragmentSignupBinding? = null
    private val binding get() = _binding!!
    private val vm: AuthViewModel by viewModels { AuthViewModel.Factory(requireContext()) }

    override fun onCreateView(inf: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _binding = FragmentSignupBinding.inflate(inf, c, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.etFullName.doOnTextChanged { _, _, _, _ -> binding.tilFullName.error = null }
        binding.etPhone.doOnTextChanged { _, _, _, _ -> binding.tilPhone.error = null }
        binding.etEmail.doOnTextChanged { _, _, _, _ -> binding.tilEmail.error = null }
        binding.etPassword.doOnTextChanged { _, _, _, _ -> binding.tilPassword.error = null }
        binding.etConfirmPassword.doOnTextChanged { _, _, _, _ -> binding.tilConfirmPassword.error = null }

        binding.btnCreateAccount.setOnClickListener {
            val fullName = binding.etFullName.text.toString()
            val phone = binding.etPhone.text.toString()
            val email = binding.etEmail.text.toString()
            val pw = binding.etPassword.text.toString()
            val confirm = binding.etConfirmPassword.text.toString()

            vm.validatePhone(phone)
            vm.validateEmail(email)
            vm.validatePassword(pw)
            vm.validateConfirm(pw, confirm)

            var isValid = true

            if (fullName.isBlank()) { binding.tilFullName.error = "Required"; isValid = false }
            if (!vm.phoneValid.value) { binding.tilPhone.error = getString(R.string.error_phone_invalid); isValid = false }
            if (!vm.emailValid.value) { binding.tilEmail.error = getString(R.string.error_email_invalid); isValid = false }
            if (!vm.passwordValid.value) { binding.tilPassword.error = getString(R.string.error_password_short); isValid = false }
            if (!vm.confirmValid.value) { binding.tilConfirmPassword.error = getString(R.string.error_password_mismatch); isValid = false }

            if (isValid) {
                vm.signup(fullName, phone, email, pw)
            }
        }

        binding.tvLoginLink.setOnClickListener {
            findNavController().navigate(R.id.action_signup_to_login)
        }

        lifecycleScope.launch {
            vm.state.collect { state ->
                when (state) {
                    is AuthUiState.Loading -> binding.btnCreateAccount.isEnabled = false
                    is AuthUiState.Success -> {
                        vm.resetState()
                        findNavController().navigate(R.id.action_signup_to_login)
                    }
                    is AuthUiState.Error -> {
                        binding.btnCreateAccount.isEnabled = true
                        binding.tvError.text = state.message
                        binding.tvError.visibility = View.VISIBLE
                    }
                    else -> binding.btnCreateAccount.isEnabled = true
                }
            }
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _binding = null }
}
