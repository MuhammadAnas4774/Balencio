package com.balencio.app.ui

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.navigation.NavOptions
import androidx.navigation.fragment.NavHostFragment
import com.balencio.app.R
import com.balencio.app.databinding.ActivityMainBinding
import com.balencio.app.ui.widget.CurvedBottomNavView

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val navHost = supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        val navController = navHost.navController

        // Register all nav items with our custom curved view
        binding.bottomNav.setItems(
            listOf(
                CurvedBottomNavView.NavItem(R.drawable.ic_home_nav, getString(R.string.nav_dashboard)),
                CurvedBottomNavView.NavItem(R.drawable.ic_shop_nav, getString(R.string.nav_shops)),
                CurvedBottomNavView.NavItem(R.drawable.ic_order_nav, getString(R.string.nav_orders)),
                CurvedBottomNavView.NavItem(R.drawable.ic_reseller_nav, getString(R.string.nav_resellers))
            )
        )

        // Select home (index 0) on launch without animation
        binding.bottomNav.select(0, animate = false)

        // Wire tab clicks to NavController
        binding.bottomNav.onItemSelected = { index ->
            val destinationId = when (index) {
                0 -> R.id.dashboardFragment
                1 -> R.id.shopsFragment
                2 -> R.id.ordersFragment
                3 -> R.id.resellersFragment
                else -> -1
            }
            if (destinationId != -1 && navController.currentDestination?.id != destinationId) {
                val navOptions = NavOptions.Builder()
                    .setPopUpTo(R.id.dashboardFragment, false)
                    .setLaunchSingleTop(true)
                    .setEnterAnim(R.anim.tab_enter)
                    .setExitAnim(R.anim.tab_exit)
                    .setPopEnterAnim(R.anim.tab_enter)
                    .setPopExitAnim(R.anim.tab_exit)
                    .build()
                navController.navigate(destinationId, null, navOptions)
            }
        }

        // Keep the bar in sync when fragments change via other means
        navController.addOnDestinationChangedListener { _, destination, _ ->
            val idx = when (destination.id) {
                R.id.dashboardFragment -> 0
                R.id.shopsFragment -> 1
                R.id.ordersFragment -> 2
                R.id.resellersFragment -> 3
                else -> -1
            }
            if (idx >= 0) binding.bottomNav.select(idx)
        }
    }
}
