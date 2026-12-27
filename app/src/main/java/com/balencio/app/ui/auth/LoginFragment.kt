package com.balencio.app.ui.auth

import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.balencio.app.R
import com.balencio.app.data.repository.AuthProblem
import com.balencio.app.databinding.FragmentLoginBinding
import com.balencio.app.ui.kit.belowCamera

class LoginFragment : Fragment(R.layout.fragment_login) {

    private val vm: AuthViewModel by activityViewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentLoginBinding.bind(view)
        b.content.belowCamera()
        if ((requireActivity() as AuthActivity).takeLogoShown()) b.logo.finish()

        fun logIn() {
            val who = b.identifier.text
            val password = b.password.text
            if (password.isEmpty()) b.password.fail(getString(R.string.type_password))
            if (who.isBlank()) b.identifier.fail(getString(R.string.type_phone_or_email))
            if (who.isNotBlank() && password.isNotEmpty()) vm.logIn(who, password)
        }

        b.login.setOnClickListener { logIn() }
        b.password.input.imeOptions = EditorInfo.IME_ACTION_DONE
        b.password.input.setOnEditorActionListener { _, _, _ -> logIn(); true }
        b.forgot.setOnClickListener { findNavController().navigate(R.id.action_login_to_forgot) }
        b.signup.setOnClickListener { findNavController().navigate(R.id.action_login_to_signup) }

        vm.busy.observe(viewLifecycleOwner) { b.login.isEnabled = !it }
        vm.problem.observe(viewLifecycleOwner) { once ->
            when (once.take()) {
                AuthProblem.WRONG_PASSWORD -> b.password.fail(getString(R.string.wrong_password))
                null -> Unit
                else -> b.identifier.fail(getString(R.string.no_account))
            }
        }
    }
}
