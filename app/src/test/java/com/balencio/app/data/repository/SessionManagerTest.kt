package com.balencio.app.data.repository

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SessionManagerTest {
    private val app: Application = ApplicationProvider.getApplicationContext()

    private fun remembersAndForgets(id: Long) {
        assertFalse(SessionManager(app).isLoggedIn())
        SessionManager(app).saveSession(id)
        assertTrue(SessionManager(app).isLoggedIn())
        assertEquals(id, SessionManager(app).getUserId())
        SessionManager(app).clearSession()
        assertFalse(SessionManager(app).isLoggedIn())
    }

    // The same check several times, because each test is a fresh phone.
    @Test fun `remembers who logged in`() = remembersAndForgets(1)
    @Test fun `on another phone too`() = remembersAndForgets(2)
    @Test fun `and on a third`() = remembersAndForgets(3)
}
