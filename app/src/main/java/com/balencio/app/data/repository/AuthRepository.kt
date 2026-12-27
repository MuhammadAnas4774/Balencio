package com.balencio.app.data.repository

import at.favre.lib.crypto.bcrypt.BCrypt
import com.balencio.app.data.db.UserDao
import com.balencio.app.data.model.User
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class AuthProblem { NO_ACCOUNT, WRONG_PASSWORD, PHONE_TAKEN, EMAIL_TAKEN }

sealed class AuthResult {
    data class Success(val userId: Long) : AuthResult()
    data class Error(val problem: AuthProblem) : AuthResult()
}

class AuthRepository(private val userDao: UserDao) {

    private val phoneRegex = Regex("^03[0-9]{9}$")
    private val emailRegex = Regex("^[a-z0-9+_.-]+@[a-z0-9.-]+\\.[a-z]{2,}$")

    fun validatePhone(phone: String): Boolean = phoneRegex.matches(cleanPhone(phone))
    fun validateEmail(email: String): Boolean = emailRegex.matches(cleanEmail(email))
    fun validatePassword(password: String): Boolean = password.length >= 6 && fits(password)

    suspend fun signup(fullName: String, phone: String, email: String, password: String): AuthResult {
        if (byPhone(phone) != null) return AuthResult.Error(AuthProblem.PHONE_TAKEN)
        if (byEmail(email) != null) return AuthResult.Error(AuthProblem.EMAIL_TAKEN)
        val user = User(
            fullName = fullName.trim(),
            phoneNumber = cleanPhone(phone),
            email = cleanEmail(email),
            passwordHash = hash(password)
        )
        return AuthResult.Success(userDao.insert(user))
    }

    suspend fun login(identifier: String, password: String): AuthResult {
        val user = findAccount(identifier) ?: return AuthResult.Error(AuthProblem.NO_ACCOUNT)
        return if (matches(password, user)) AuthResult.Success(user.id)
        else AuthResult.Error(AuthProblem.WRONG_PASSWORD)
    }

    suspend fun findAccount(identifier: String): User? =
        if ('@' in identifier) byEmail(identifier) else byPhone(identifier)

    /** The account that has both this phone number and this email, if there is one. */
    suspend fun matchesBoth(phone: String, email: String): User? =
        byPhone(phone)?.takeIf { cleanEmail(it.email) == cleanEmail(email) }

    suspend fun resetPassword(userId: Long, newPassword: String) =
        userDao.setPasswordHash(userId, hash(newPassword))

    suspend fun changePassword(userId: Long, current: String, new: String): AuthResult {
        val user = userDao.findById(userId) ?: return AuthResult.Error(AuthProblem.NO_ACCOUNT)
        if (!matches(current, user)) return AuthResult.Error(AuthProblem.WRONG_PASSWORD)
        resetPassword(userId, new)
        return AuthResult.Success(userId)
    }

    private suspend fun byEmail(email: String) = userDao.findByEmail(cleanEmail(email))

    /** Accounts made before this update may be saved with +92 in front. */
    private suspend fun byPhone(phone: String): User? {
        val clean = cleanPhone(phone)
        return userDao.findByPhone(clean, "+92" + clean.removePrefix("0"))
    }

    private fun cleanEmail(email: String) = email.trim().lowercase()

    private fun cleanPhone(phone: String): String {
        val digits = phone.filterNot { it.isWhitespace() || it == '-' }
        return if (digits.startsWith("+92")) "0" + digits.drop(3) else digits
    }

    // Slow on purpose, so it stays off the screen's thread.
    private suspend fun hash(password: String): String = withContext(Dispatchers.Default) {
        BCrypt.withDefaults().hashToString(12, password.toCharArray())
    }

    private suspend fun matches(password: String, user: User): Boolean = withContext(Dispatchers.Default) {
        fits(password) && BCrypt.verifyer().verify(password.toCharArray(), user.passwordHash).verified
    }

    /** BCrypt refuses anything longer. In Urdu that is about 36 letters. */
    private fun fits(password: String) = password.toByteArray().size <= 71
}
