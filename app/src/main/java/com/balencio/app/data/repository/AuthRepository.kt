package com.balencio.app.data.repository

import com.balencio.app.data.db.UserDao
import com.balencio.app.data.model.User
import at.favre.lib.crypto.bcrypt.BCrypt

sealed class AuthResult {
    data class Success(val userId: Long) : AuthResult()
    data class Error(val message: String) : AuthResult()
}

class AuthRepository(private val userDao: UserDao) {

    private val phoneRegex = Regex("^(03[0-9]{9}|\\+923[0-9]{9})$")
    private val emailRegex = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun validatePhone(phone: String): Boolean = phoneRegex.matches(phone.trim())
    fun validateEmail(email: String): Boolean = emailRegex.matches(email.trim())
    fun validatePassword(password: String): Boolean = password.length >= 6
    fun validateConfirmPassword(password: String, confirm: String): Boolean = password == confirm

    suspend fun signup(
        fullName: String,
        phone: String,
        email: String,
        password: String
    ): AuthResult {
        // Check uniqueness
        if (userDao.findByPhone(phone.trim()) != null)
            return AuthResult.Error("Phone number already registered")
        if (userDao.findByEmail(email.trim()) != null)
            return AuthResult.Error("Email already registered")

        val hash = BCrypt.withDefaults().hashToString(12, password.toCharArray())
        val user = User(
            fullName = fullName.trim(),
            phoneNumber = phone.trim(),
            email = email.trim().lowercase(),
            passwordHash = hash
        )
        val id = userDao.insert(user)
        return AuthResult.Success(id)
    }

    suspend fun login(identifier: String, password: String): AuthResult {
        val user = userDao.findByEmailOrPhone(identifier.trim())
            ?: return AuthResult.Error("No account found with this phone/email")

        val result = BCrypt.verifyer().verify(password.toCharArray(), user.passwordHash)
        return if (result.verified) {
            AuthResult.Success(user.id)
        } else {
            AuthResult.Error("Incorrect password")
        }
    }
}
