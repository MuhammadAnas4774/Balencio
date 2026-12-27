package com.balencio.app

import android.view.View
import androidx.test.core.app.ActivityScenario
import com.balencio.app.ui.auth.AuthActivity
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SmokeTest {
    @Test fun `the app opens on the welcome pages the first time`() {
        newApp()
        val scenario = ActivityScenario.launch(AuthActivity::class.java)
        settle()
        scenario.onActivity { assertTrue(it.findViewById<View>(R.id.pager).isShown) }
        scenario.close()
    }
}
