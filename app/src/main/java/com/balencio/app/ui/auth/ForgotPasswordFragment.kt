package com.balencio.app.ui.auth

import android.app.Activity
import android.app.KeyguardManager
import android.os.Bundle
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.core.content.getSystemService
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.balencio.app.R
import com.balencio.app.databinding.FragmentForgotPasswordBinding

/**
 * The app has no server, so it cannot send an email. Instead, whoever can unlock this phone
 * may set a new password. With no phone lock, both details on the account must be known.
 */
class ForgotPasswordFragment : Fragment(R.layout.fragment_forgot_password) {

    private val vm: AuthViewModel by activityViewModels()
    private var waitingFor: Long = NOBODY

    private val phoneLock = registerForActivityResult(StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK && waitingFor != NOBODY) vm.ownerConfirmed(waitingFor)
        waitingFor = NOBODY
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        waitingFor = savedInstanceState?.getLong(WAITING, NOBODY) ?: NOBODY
    }

    override fun onSaveInstanceState(outState: Bundle) = outState.putLong(WAITING, waitingFor)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentForgotPasswordBinding.bind(view)
        val keyguard = requireContext().getSystemService<KeyguardManager>()
        val hasLock = keyguard?.isDeviceSecure == true

        b.intro.setText(if (hasLock) R.string.forgot_with_lock else R.string.forgot_without_lock)
        b.email.isVisible = !hasLock
        b.identifier.label = getString(if (hasLock) R.string.phone_or_email else R.string.phone)

        b.next.setOnClickListener {
            val id = b.identifier.text
            when {
                id.isBlank() -> b.identifier.fail(getString(if (hasLock) R.string.type_phone_or_email else R.string.type_phone))
                hasLock -> vm.findAccount(id)
                b.email.text.isBlank() -> b.email.fail(getString(R.string.type_email))
                else -> vm.matchBoth(id, b.email.text)
            }
        }
        b.save.setOnClickListener {
            if (vm.check.validatePassword(b.password.text)) vm.setNewPassword(b.password.text)
            else b.password.fail(getString(R.string.password_short))
        }

        vm.found.observe(viewLifecycleOwner) { once ->
            val userId = once.take() ?: return@observe
            @Suppress("DEPRECATION") // The replacement needs another library, and this still works.
            val ask = keyguard?.createConfirmDeviceCredentialIntent(
                getString(R.string.confirm_phone_title), getString(R.string.confirm_phone_text)
            ) ?: return@observe
            waitingFor = userId
            phoneLock.launch(ask)
        }
        vm.mayReset.observe(viewLifecycleOwner) { userId ->
            b.stepFind.isVisible = userId == null
            b.stepPassword.isVisible = userId != null
        }
        vm.problem.observe(viewLifecycleOwner) { once ->
            if (once.take() != null) {
                b.identifier.fail(getString(if (hasLock) R.string.no_account else R.string.no_match))
            }
        }
        vm.busy.observe(viewLifecycleOwner) { b.next.isEnabled = !it; b.save.isEnabled = !it }
    }

    private companion object {
        const val WAITING = "waiting_for"
        const val NOBODY = -1L
    }
}
