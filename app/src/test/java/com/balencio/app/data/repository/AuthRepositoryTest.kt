package com.balencio.app.data.repository

import com.balencio.app.data.db.testDb
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AuthRepositoryTest {
    private val db = testDb()
    private val repo = AuthRepository(db.userDao())

    @After fun close() = db.close()

    private fun signUp(phone: String = "03001234567", email: String = "Sana@Mail.com") =
        runBlocking { repo.signup("Sana", phone, email, "secret1") }
    private fun logIn(who: String, password: String = "secret1") = runBlocking { repo.login(who, password) }

    @Test fun `capital letters and spaces do not matter in an email`() {
        val id = (signUp() as AuthResult.Success).userId
        for (typed in listOf("sana@mail.com", "SANA@MAIL.COM", "  Sana@mail.com ")) {
            assertEquals(typed, AuthResult.Success(id), logIn(typed))
        }
    }

    @Test fun `a phone number works however it is written`() {
        val id = (signUp(phone = "+923001234567") as AuthResult.Success).userId
        for (typed in listOf("03001234567", "+923001234567", "0300 1234567", "0300-1234567")) {
            assertEquals(typed, AuthResult.Success(id), logIn(typed))
        }
    }

    @Test fun `one account per phone and per email`() {
        signUp()
        assertEquals(AuthResult.Error(AuthProblem.EMAIL_TAKEN), signUp(phone = "03110000000", email = "SANA@mail.com"))
        assertEquals(AuthResult.Error(AuthProblem.PHONE_TAKEN), signUp(phone = "+923001234567", email = "b@mail.com"))
    }

    @Test fun `says which part is wrong`() {
        signUp()
        assertEquals(AuthResult.Error(AuthProblem.WRONG_PASSWORD), logIn("sana@mail.com", "nope12"))
        assertEquals(AuthResult.Error(AuthProblem.NO_ACCOUNT), logIn("someone@mail.com"))
    }

    @Test fun `a new password replaces the old one`() = runBlocking {
        val id = (signUp() as AuthResult.Success).userId
        repo.resetPassword(id, "fresh123")
        assertEquals(AuthResult.Error(AuthProblem.WRONG_PASSWORD), logIn("sana@mail.com", "secret1"))
        assertEquals(AuthResult.Success(id), logIn("sana@mail.com", "fresh123"))
    }

    @Test fun `changing the password needs the current one`() = runBlocking {
        val id = (signUp() as AuthResult.Success).userId
        assertEquals(AuthResult.Error(AuthProblem.WRONG_PASSWORD), repo.changePassword(id, "nope12", "fresh123"))
        assertEquals(AuthResult.Success(id), repo.changePassword(id, "secret1", "fresh123"))
        assertEquals(AuthResult.Success(id), logIn("sana@mail.com", "fresh123"))
    }

    @Test fun `without a phone lock both details must match`() = runBlocking {
        val id = (signUp() as AuthResult.Success).userId
        assertEquals(id, repo.matchesBoth("0300 1234567", "SANA@mail.com")?.id)
        assertNull(repo.matchesBoth("03001234567", "other@mail.com"))
        assertNull(repo.matchesBoth("03110000000", "sana@mail.com"))
        assertEquals(id, repo.findAccount("+923001234567")?.id)
        assertNull(repo.findAccount(""))
    }

    @Test fun `checks what is typed`() {
        assertTrue(repo.validatePhone("0300 1234567"))
        assertTrue(repo.validatePhone("+923001234567"))
        assertFalse(repo.validatePhone("04001234567"))
        assertFalse(repo.validatePhone("0300123456"))
        assertTrue(repo.validateEmail(" sana@mail.com "))
        assertFalse(repo.validateEmail("sana@mail"))
        assertFalse(repo.validatePassword("12345"))
        assertTrue(repo.validatePassword("123456"))
    }
}
