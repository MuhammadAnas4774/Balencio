package com.balencio.app.ui.account

import android.app.Application
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.balencio.app.R
import com.balencio.app.data.Repos
import com.balencio.app.data.repository.AuthResult
import com.balencio.app.databinding.FragmentAccountBinding
import com.balencio.app.databinding.SheetPasswordBinding
import com.balencio.app.ui.auth.AuthActivity
import com.balencio.app.ui.kit.Once
import com.balencio.app.ui.kit.Sheet
import com.balencio.app.ui.kit.ask
import com.balencio.app.ui.kit.open
import com.balencio.app.ui.kit.snack
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

class AccountViewModel(app: Application) : AndroidViewModel(app) {
    private val repos = Repos(app)
    val user = repos.users.observe(repos.userId)

    private val _busy = MutableLiveData(false)
    private val _changed = MutableLiveData<Once<AuthResult>>()
    val busy: LiveData<Boolean> = _busy
    val changed: LiveData<Once<AuthResult>> = _changed

    fun isLongEnough(password: String) = repos.auth.validatePassword(password)

    fun changePassword(current: String, new: String) {
        if (_busy.value == true) return
        _busy.value = true
        viewModelScope.launch {
            _changed.value = Once(repos.auth.changePassword(repos.userId, current, new))
            _busy.value = false
        }
    }

    fun logOut() = repos.session.clearSession()
}

class AccountFragment : Fragment(R.layout.fragment_account) {

    private val vm: AccountViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentAccountBinding.bind(view)
        vm.user.observe(viewLifecycleOwner) { user ->
            b.name.text = user?.fullName
            b.phone.text = user?.phoneNumber
            b.email.text = user?.email
        }
        b.password.setOnClickListener { open(R.id.passwordSheet) }
        b.logout.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.log_out_title)
                .setMessage(R.string.log_out_text)
                .setNegativeButton(R.string.stay, null)
                .setPositiveButton(R.string.log_out) { _, _ -> logOut() }
                .ask()
        }
    }

    private fun logOut() {
        vm.logOut()
        // Clears every open screen, so Back cannot return to them.
        startActivity(
            Intent(requireContext(), AuthActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        )
        requireActivity().finish()
    }
}

class PasswordSheet : Sheet<SheetPasswordBinding>(SheetPasswordBinding::inflate) {

    private val vm: AccountViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        b.close.setOnClickListener { dismiss() }
        b.save.setOnClickListener {
            if (!vm.isLongEnough(b.fresh.text)) b.fresh.fail(getString(R.string.password_short))
            if (b.current.text.isEmpty()) b.current.fail(getString(R.string.type_password))
            if (b.fresh.error == null && b.current.error == null) vm.changePassword(b.current.text, b.fresh.text)
        }
        vm.busy.observe(viewLifecycleOwner) { b.save.isEnabled = !it }
        vm.changed.observe(viewLifecycleOwner) { once ->
            when (once.take()) {
                is AuthResult.Success -> { snack(R.string.password_changed); dismiss() }
                is AuthResult.Error -> b.current.fail(getString(R.string.current_password_wrong))
                null -> Unit
            }
        }
    }
}
