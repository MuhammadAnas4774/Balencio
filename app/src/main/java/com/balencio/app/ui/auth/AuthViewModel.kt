package com.balencio.app.ui.auth

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.balencio.app.data.Repos
import com.balencio.app.data.repository.AuthProblem
import com.balencio.app.data.repository.AuthResult
import com.balencio.app.ui.kit.Once
import kotlinx.coroutines.launch

class AuthViewModel(app: Application) : AndroidViewModel(app) {
    private val repos = Repos(app)
    val check get() = repos.auth

    private val _busy = MutableLiveData(false)
    private val _problem = MutableLiveData<Once<AuthProblem>>()
    private val _loggedIn = MutableLiveData(false)
    private val _found = MutableLiveData<Once<Long>>()
    private val _mayReset = MutableLiveData<Long?>(null)

    val busy: LiveData<Boolean> = _busy
    val problem: LiveData<Once<AuthProblem>> = _problem
    val loggedIn: LiveData<Boolean> = _loggedIn

    /** An account was found. The person still has to show the phone is theirs. */
    val found: LiveData<Once<Long>> = _found

    /** The account whose password may now be changed. */
    val mayReset: LiveData<Long?> = _mayReset

    fun logIn(identifier: String, password: String) = run { finish(repos.auth.login(identifier, password)) }

    fun signUp(name: String, phone: String, email: String, password: String) =
        run { finish(repos.auth.signup(name, phone, email, password)) }

    fun findAccount(identifier: String) = run {
        val user = repos.auth.findAccount(identifier)
        if (user == null) fail(AuthProblem.NO_ACCOUNT) else _found.value = Once(user.id)
    }

    /** For a phone with no lock: knowing both details is the check. */
    fun matchBoth(phone: String, email: String) = run {
        val user = repos.auth.matchesBoth(phone, email)
        if (user == null) fail(AuthProblem.NO_ACCOUNT) else _mayReset.value = user.id
    }

    fun ownerConfirmed(userId: Long) { _mayReset.value = userId }

    fun setNewPassword(password: String) = run {
        val userId = _mayReset.value ?: return@run
        repos.auth.resetPassword(userId, password)
        finish(AuthResult.Success(userId))
    }

    private fun finish(result: AuthResult) = when (result) {
        is AuthResult.Success -> {
            repos.session.saveSession(result.userId)
            _loggedIn.value = true
        }
        is AuthResult.Error -> fail(result.problem)
    }

    private fun fail(problem: AuthProblem) { _problem.value = Once(problem) }

    private fun run(block: suspend () -> Unit) {
        if (_busy.value == true) return
        _busy.value = true
        viewModelScope.launch {
            try { block() } finally { _busy.value = false }
        }
    }
}
