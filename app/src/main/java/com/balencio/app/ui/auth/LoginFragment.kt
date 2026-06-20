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
import com.balencio.app.databinding.FragmentLoginBinding
import com.balencio.app.ui.MainActivity
import kotlinx.coroutines.launch

class LoginFragment : Fragment() {

    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!
    private val vm: AuthViewModel by viewModels { AuthViewModel.Factory(requireContext()) }

    override fun onCreateView(inf: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _binding = FragmentLoginBinding.inflate(inf, c, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.btnLogin.setOnClickListener {
            val id = binding.etIdentifier.text.toString()
            val pw = binding.etPassword.text.toString()
            
            binding.tilIdentifier.error = if (id.isBlank()) "Required" else null
            binding.tilPassword.error = if (pw.isBlank()) "Required" else null

            if (id.isNotBlank() && pw.isNotBlank()) {
                binding.tvError.visibility = View.GONE
                vm.login(id, pw)
            }
        }

        binding.etIdentifier.doOnTextChanged { _, _, _, _ -> binding.tilIdentifier.error = null }
        binding.etPassword.doOnTextChanged { _, _, _, _ -> binding.tilPassword.error = null }

        binding.tvSignupLink.setOnClickListener {
            findNavController().navigate(R.id.action_login_to_signup)
        }

        lifecycleScope.launch {
            vm.state.collect { state ->
                when (state) {
                    is AuthUiState.Loading -> binding.btnLogin.isEnabled = false
                    is AuthUiState.Success -> goToMain()
                    is AuthUiState.Error -> {
                        binding.btnLogin.isEnabled = true
                        binding.tvError.text = state.message
                        binding.tvError.visibility = View.VISIBLE
                    }
                    else -> binding.btnLogin.isEnabled = true
                }
            }
        }
    }

    private fun goToMain() {
        startActivity(Intent(requireContext(), MainActivity::class.java))
        requireActivity().finish()
    }

    override fun onDestroyView() { super.onDestroyView(); _binding = null }
}
