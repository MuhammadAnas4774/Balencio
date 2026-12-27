package com.balencio.app.ui

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.balencio.app.R
import com.balencio.app.data.repository.SessionManager
import com.balencio.app.databinding.ActivitySplashBinding
import com.balencio.app.ui.art.LogoView
import com.balencio.app.ui.auth.AuthActivity
import com.balencio.app.ui.kit.FullScreenActivity
import com.balencio.app.ui.kit.Motion

/**
 * The logo puts itself together once, in about a second, and the app opens.
 * A tap skips it, and it is left out when the phone has animations turned off.
 */
class SplashActivity : FullScreenActivity() {

    private val handler = Handler(Looper.getMainLooper())
    private var left = false

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        if (!Motion.isOn(this)) return goOn(logoShown = false)

        val b = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(b.root)
        b.opening.setOnClickListener { goOn() }
        b.logo.setOnClickListener { goOn() }
        b.name.alpha = 0f
        b.name.translationY = 10 * resources.displayMetrics.density
        b.name.animate().alpha(1f).translationY(0f).setStartDelay(520).setDuration(420).setInterpolator(Motion.easeOut).start()
        handler.postDelayed({ goOn() }, LogoView.LENGTH + 120L)
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacksAndMessages(null)
    }

    private fun goOn(logoShown: Boolean = true) {
        if (left) return
        left = true
        val next = if (SessionManager(this).isLoggedIn()) MainActivity::class.java else AuthActivity::class.java
        startActivity(Intent(this, next).putExtra(AuthActivity.LOGO_SHOWN, logoShown))
        @Suppress("DEPRECATION") // The new way needs Android 14.
        overridePendingTransition(R.anim.tab_in, R.anim.tab_out)
        finish()
    }
}
