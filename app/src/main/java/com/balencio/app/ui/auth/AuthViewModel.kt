package com.balencio.app.ui.auth

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.balencio.app.data.db.BalencioDatabase
import com.balencio.app.data.repository.AuthRepository
import com.balencio.app.data.repository.AuthResult
import com.balencio.app.data.repository.SessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

sealed class AuthUiState {
    object Idle : AuthUiState()
    object Loading : AuthUiState()
    data class Success(val userId: Long) : AuthUiState()
    data class Error(val message: String) : AuthUiState()
}

class AuthViewModel(
    private val repo: AuthRepository,
    private val session: SessionManager
) : ViewModel() {

    private val _state = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val state: StateFlow<AuthUiState> = _state

    // Validation state (for enabling the Create Account button)
    val phoneValid = MutableStateFlow(false)
    val emailValid = MutableStateFlow(false)
    val passwordValid = MutableStateFlow(false)
    val confirmValid = MutableStateFlow(false)

    fun validatePhone(phone: String) { phoneValid.value = repo.validatePhone(phone) }
    fun validateEmail(email: String) { emailValid.value = repo.validateEmail(email) }
    fun validatePassword(pw: String) { passwordValid.value = repo.validatePassword(pw) }
    fun validateConfirm(pw: String, confirm: String) { confirmValid.value = repo.validateConfirmPassword(pw, confirm) }

    fun signup(fullName: String, phone: String, email: String, password: String) {
        viewModelScope.launch {
            _state.value = AuthUiState.Loading
            val result = repo.signup(fullName, phone, email, password)
            _state.value = when (result) {
                is AuthResult.Success -> {
                    AuthUiState.Success(result.userId)
                }
                is AuthResult.Error -> AuthUiState.Error(result.message)
            }
        }
    }

    fun login(identifier: String, password: String) {
        viewModelScope.launch {
            _state.value = AuthUiState.Loading
            val result = repo.login(identifier, password)
            _state.value = when (result) {
                is AuthResult.Success -> {
                    session.saveSession(result.userId)
                    AuthUiState.Success(result.userId)
                }
                is AuthResult.Error -> AuthUiState.Error(result.message)
            }
        }
    }

    fun resetState() { _state.value = AuthUiState.Idle }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val db = BalencioDatabase.getDatabase(context)
            val repo = AuthRepository(db.userDao())
            val session = SessionManager(context)
            @Suppress("UNCHECKED_CAST")
            return AuthViewModel(repo, session) as T
        }
    }
}
