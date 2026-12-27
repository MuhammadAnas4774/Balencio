package com.balencio.app.ui

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.balencio.app.data.repository.SessionManager
import com.balencio.app.ui.auth.AuthActivity

/** Decides where to start. It draws nothing itself: Android shows the icon while the app loads. */
class SplashActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen().setKeepOnScreenCondition { true }
        super.onCreate(savedInstanceState)
        val next = if (SessionManager(this).isLoggedIn()) MainActivity::class.java else AuthActivity::class.java
        startActivity(Intent(this, next))
        finish()
    }
}
