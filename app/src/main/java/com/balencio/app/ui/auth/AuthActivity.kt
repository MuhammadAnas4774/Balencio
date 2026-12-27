package com.balencio.app.ui.auth

import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.core.content.edit
import androidx.navigation.fragment.NavHostFragment
import com.balencio.app.R
import com.balencio.app.databinding.ActivityAuthBinding
import com.balencio.app.ui.MainActivity
import com.balencio.app.ui.kit.FullScreenActivity

class AuthActivity : FullScreenActivity() {

    private val vm: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val page = ActivityAuthBinding.inflate(layoutInflater).root
        setContentView(page)
        fit(page)

        // Set every time, because this is also what brings the open page back after the phone turns.
        val nav = (supportFragmentManager.findFragmentById(R.id.auth_nav_host) as NavHostFragment).navController
        nav.graph = nav.navInflater.inflate(R.navigation.auth_nav_graph).apply {
            setStartDestination(if (welcomeSeen) R.id.loginFragment else R.id.welcomeFragment)
        }
        vm.loggedIn.observe(this) { yes ->
            if (!yes) return@observe
            welcomeSeen = true
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }
    }

    /** True once, when the logo has just played on the way in. The log in page then shows it finished. */
    fun takeLogoShown(): Boolean = intent.getBooleanExtra(LOGO_SHOWN, false).also { intent.removeExtra(LOGO_SHOWN) }

    /** The welcome pages are shown once per phone. */
    var welcomeSeen: Boolean
        get() = getSharedPreferences("balencio_app", MODE_PRIVATE).getBoolean("welcome_seen", false)
        set(value) = getSharedPreferences("balencio_app", MODE_PRIVATE).edit { putBoolean("welcome_seen", value) }

    companion object { const val LOGO_SHOWN = "logo_shown" }
}
