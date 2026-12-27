package com.balencio.app.ui

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.os.bundleOf
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.navigation.FloatingWindow
import androidx.navigation.NavController
import androidx.navigation.NavOptions
import androidx.navigation.fragment.NavHostFragment
import com.balencio.app.R
import com.balencio.app.data.model.OrderStatus
import com.balencio.app.databinding.ActivityMainBinding
import com.balencio.app.ui.kit.BottomBarView.Tab

class MainActivity : AppCompatActivity() {

    private lateinit var b: ActivityMainBinding
    private lateinit var nav: NavController

    private val screenOf = mapOf(
        Tab.HOME to R.id.homeFragment, Tab.SHOPS to R.id.shopsFragment,
        Tab.ORDERS to R.id.ordersFragment, Tab.RESELLERS to R.id.resellersFragment
    )

    /** Screens that show the bottom bar, and the tab each belongs to. Forms and one order use the full height. */
    private val tabOf = screenOf.entries.associate { (tab, screen) -> screen to tab } + mapOf(
        R.id.toPayFragment to Tab.HOME, R.id.reportsFragment to Tab.HOME,
        R.id.shopFragment to Tab.SHOPS, R.id.resellerFragment to Tab.RESELLERS
    )
    private var barWanted = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityMainBinding.inflate(layoutInflater)
        setContentView(b.root)
        nav = (supportFragmentManager.findFragmentById(R.id.main_nav) as NavHostFragment).navController

        b.bottomBar.onTab = ::showTab
        b.bottomBar.onAdd = { if (nav.currentDestination !is FloatingWindow) nav.navigate(R.id.addSheet) }

        nav.addOnDestinationChangedListener { _, screen, _ ->
            if (screen is FloatingWindow) return@addOnDestinationChangedListener // A sheet: what is behind it stays.
            val tab = tabOf[screen.id]
            barWanted = tab != null
            b.bottomBar.isVisible = barWanted
            if (tab != null) b.bottomBar.select(tab)
        }
        // The bar would sit on top of the keyboard and hide half the list.
        ViewCompat.setOnApplyWindowInsetsListener(b.root) { _, insets ->
            b.bottomBar.isVisible = barWanted && !insets.isVisible(WindowInsetsCompat.Type.ime())
            insets
        }
    }

    /** Orders with only this status, from the parcel counts on Home. */
    fun showOrders(status: OrderStatus) =
        nav.navigate(R.id.ordersFragment, bundleOf("status" to status.name), tabOptions(remember = false))

    private fun showTab(tab: Tab) {
        val screen = screenOf.getValue(tab)
        val here = nav.currentDestination?.id
        when {
            here == screen -> Unit
            // Tapping the tab you are in goes back to its first page.
            tabOf[here] == tab -> nav.popBackStack(screen, false) || showFirst(screen)
            // Home is always underneath. Navigating to it would bring back the tab just left instead.
            tab == Tab.HOME -> nav.popBackStack(screen, inclusive = false, saveState = true)
            else -> nav.navigate(screen, null, tabOptions(remember = true))
        }
    }

    private fun showFirst(screen: Int): Boolean {
        nav.navigate(screen, null, tabOptions(remember = false))
        return true
    }

    private fun tabOptions(remember: Boolean) = NavOptions.Builder()
        .setPopUpTo(R.id.homeFragment, inclusive = false, saveState = remember)
        .setLaunchSingleTop(true)
        .setRestoreState(remember)
        .setEnterAnim(R.anim.tab_in).setExitAnim(R.anim.tab_out)
        .setPopEnterAnim(R.anim.tab_in).setPopExitAnim(R.anim.tab_out)
        .build()
}
