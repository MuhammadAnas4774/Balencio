package com.balencio.app.ui.auth

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.view.View
import androidx.navigation.fragment.NavHostFragment
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.balencio.app.R
import com.balencio.app.assertNothingCutOff
import com.balencio.app.data.db.BalencioDatabase
import com.balencio.app.data.db.testDb
import com.balencio.app.data.repository.AuthRepository
import com.balencio.app.data.repository.AuthResult
import com.balencio.app.data.repository.SessionManager
import com.balencio.app.settle
import com.balencio.app.shoot
import com.balencio.app.ui.MainActivity
import com.balencio.app.ui.kit.FieldView
import com.balencio.app.waitFor
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-xhdpi")
class AuthScreensTest {
    private val app: Context = ApplicationProvider.getApplicationContext()
    private val db = testDb()
    private lateinit var scenario: ActivityScenario<AuthActivity>

    @Before fun start() = BalencioDatabase.use(db)
    @After fun stop() { scenario.close(); BalencioDatabase.use(null); db.close() }

    private fun open(welcomeSeen: Boolean = true) {
        app.getSharedPreferences("balencio_app", Context.MODE_PRIVATE).edit().putBoolean("welcome_seen", welcomeSeen).commit()
        scenario = ActivityScenario.launch(AuthActivity::class.java)
        settle()
    }

    private fun <T> on(block: (AuthActivity) -> T): T {
        var result: T? = null
        scenario.onActivity { result = block(it) }
        @Suppress("UNCHECKED_CAST") return result as T
    }
    private fun tap(id: Int) { on { it.findViewById<View>(id).performClick() }; settle() }
    private fun type(id: Int, text: String) = on { it.findViewById<FieldView>(id).text = text }
    private fun errorOn(id: Int): String? = on { it.findViewById<FieldView>(id).error?.toString() }
    private fun shown(id: Int): Boolean = on { it.findViewById<View>(id)?.isShown == true }
    private fun page(): Int? = on {
        (it.supportFragmentManager.findFragmentById(R.id.auth_nav_host) as NavHostFragment).navController.currentDestination?.id
    }
    private fun picture(name: String) = on { assertNothingCutOff(it.window.decorView); shoot(it, name) }
    private fun word(id: Int) = app.getString(id)

    private fun account() = runBlocking {
        (AuthRepository(db.userDao()).signup("Sana", "03001234567", "sana@mail.com", "secret1") as AuthResult.Success).userId
    }

    @Test fun `welcome shows once, then log in`() {
        open(welcomeSeen = false)
        assertEquals(R.id.welcomeFragment, page())
        picture("welcome")
        tap(R.id.next); tap(R.id.next); tap(R.id.next)
        assertEquals(R.id.loginFragment, page())
        scenario.close()
        scenario = ActivityScenario.launch(AuthActivity::class.java); settle()
        assertEquals(R.id.loginFragment, page())
    }

    @Test fun `log in says what is missing and what is wrong`() {
        account(); open()
        picture("login")
        tap(R.id.login)
        assertEquals(word(R.string.type_phone_or_email), errorOn(R.id.identifier))
        assertEquals(word(R.string.type_password), errorOn(R.id.password))

        type(R.id.identifier, "SANA@mail.com"); type(R.id.password, "nope12"); tap(R.id.login)
        waitFor("the password mistake") { errorOn(R.id.password) == word(R.string.wrong_password) }
        assertNull(errorOn(R.id.identifier))
        picture("login_wrong")
    }

    @Test fun `log in opens the app`() {
        val id = account(); open()
        type(R.id.identifier, "0300 1234567"); type(R.id.password, "secret1"); tap(R.id.login)
        waitFor("the app to open") { SessionManager(app).isLoggedIn() }
        settle()
        assertEquals(id, SessionManager(app).getUserId())
        assertEquals(MainActivity::class.java.name, shadowOf(app as android.app.Application).nextStartedActivity.component?.className)
    }

    @Test fun `sign up shows each mistake under its own field`() {
        open(); tap(R.id.signup)
        type(R.id.phone, "12345"); type(R.id.email, "sana"); type(R.id.password, "123")
        tap(R.id.create)
        assertEquals(word(R.string.type_name), errorOn(R.id.name))
        assertEquals(word(R.string.phone_wrong), errorOn(R.id.phone))
        assertEquals(word(R.string.email_wrong), errorOn(R.id.email))
        assertEquals(word(R.string.password_short), errorOn(R.id.password))
        picture("signup_mistakes")
    }

    @Test fun `sign up goes straight into the app`() {
        open(); tap(R.id.signup)
        picture("signup")
        type(R.id.name, "Sana"); type(R.id.phone, "03001234567"); type(R.id.email, "sana@mail.com"); type(R.id.password, "secret1")
        tap(R.id.create)
        waitFor("the app to open") { SessionManager(app).isLoggedIn() }
        settle()
        assertEquals(MainActivity::class.java.name, shadowOf(app as android.app.Application).nextStartedActivity.component?.className)
    }

    @Test fun `sign up with a used phone says so`() {
        account(); open(); tap(R.id.signup)
        type(R.id.name, "Sana"); type(R.id.phone, "+923001234567"); type(R.id.email, "new@mail.com"); type(R.id.password, "secret1")
        tap(R.id.create)
        waitFor("the phone mistake") { errorOn(R.id.phone) == word(R.string.phone_taken) }
    }

    @Test fun `what was typed stays when the phone turns`() {
        open(); tap(R.id.signup)
        type(R.id.name, "Sana"); type(R.id.phone, "03001234567")
        scenario.recreate(); settle()
        assertEquals(R.id.signupFragment, page())
        assertEquals("Sana", on { it.findViewById<FieldView>(R.id.name).text })
        assertEquals("03001234567", on { it.findViewById<FieldView>(R.id.phone).text })
    }

    @Test fun `with no phone lock, both details must match`() {
        account(); open(); tap(R.id.forgot)
        assertTrue(shown(R.id.email))
        picture("forgot")
        type(R.id.identifier, "03001234567"); type(R.id.email, "other@mail.com"); tap(R.id.next)
        waitFor("no match") { errorOn(R.id.identifier) == word(R.string.no_match) }
        type(R.id.email, "sana@mail.com"); tap(R.id.next)
        waitFor("the password step") { shown(R.id.stepPassword) }
        picture("forgot_password")
        type(R.id.password, "fresh123"); tap(R.id.save)
        waitFor("the app to open") { SessionManager(app).isLoggedIn() }
        assertTrue(runBlocking { AuthRepository(db.userDao()).login("sana@mail.com", "fresh123") } is AuthResult.Success)
    }

    @Test fun `with a phone lock, unlocking comes first and cancelling changes nothing`() {
        shadowOf(app.getSystemService(KeyguardManager::class.java)).setIsDeviceSecure(true)
        account(); open(); tap(R.id.forgot)
        assertFalse(shown(R.id.email))

        fun askAndAnswer(answer: Int) {
            type(R.id.identifier, "sana@mail.com"); tap(R.id.next)
            var asked: Intent? = null
            waitFor("the phone lock") { asked = on { shadowOf(it).nextStartedActivityForResult?.intent } ; asked != null }
            on { shadowOf(it).receiveResult(asked, answer, null) }
            settle()
        }
        askAndAnswer(Activity.RESULT_CANCELED)
        assertFalse(shown(R.id.stepPassword))
        askAndAnswer(Activity.RESULT_OK)
        assertTrue(shown(R.id.stepPassword))
    }
}
