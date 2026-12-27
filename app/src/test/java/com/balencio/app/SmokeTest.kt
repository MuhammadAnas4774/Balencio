package com.balencio.app

import androidx.test.core.app.ActivityScenario
import com.balencio.app.ui.auth.AuthActivity
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SmokeTest {
    @Test fun `the app opens`() {
        ActivityScenario.launch(AuthActivity::class.java).use { scenario ->
            scenario.onActivity { assertTrue(it.window.decorView.isShown || it.hasWindowFocus() || !it.isFinishing) }
        }
    }
}
