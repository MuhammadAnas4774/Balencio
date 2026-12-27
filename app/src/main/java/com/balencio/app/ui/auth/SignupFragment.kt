package com.balencio.app.ui.auth

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.balencio.app.R
import com.balencio.app.data.repository.AuthProblem
import com.balencio.app.databinding.FragmentSignupBinding
import com.balencio.app.ui.kit.askBeforeLeaving

class SignupFragment : Fragment(R.layout.fragment_signup) {

    private val vm: AuthViewModel by activityViewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentSignupBinding.bind(view)
        val fields = listOf(b.name, b.phone, b.email, b.password)
        askBeforeLeaving { fields.any { it.text.isNotBlank() } }

        b.create.setOnClickListener {
            // From the bottom up, so the first mistake on the page is the one in focus.
            if (!vm.check.validatePassword(b.password.text)) b.password.fail(getString(R.string.password_short))
            if (!vm.check.validateEmail(b.email.text)) b.email.fail(getString(R.string.email_wrong))
            if (!vm.check.validatePhone(b.phone.text)) b.phone.fail(getString(R.string.phone_wrong))
            if (b.name.text.isBlank()) b.name.fail(getString(R.string.type_name))
            if (fields.all { it.error == null }) vm.signUp(b.name.text, b.phone.text, b.email.text, b.password.text)
        }

        vm.busy.observe(viewLifecycleOwner) { b.create.isEnabled = !it }
        vm.problem.observe(viewLifecycleOwner) { once ->
            when (once.take()) {
                AuthProblem.PHONE_TAKEN -> b.phone.fail(getString(R.string.phone_taken))
                AuthProblem.EMAIL_TAKEN -> b.email.fail(getString(R.string.email_taken))
                else -> Unit
            }
        }
    }
}
