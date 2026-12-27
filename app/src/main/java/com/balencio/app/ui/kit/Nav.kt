package com.balencio.app.ui.kit

import android.os.Bundle
import androidx.annotation.IdRes
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.NavController
import androidx.navigation.fragment.findNavController
import androidx.navigation.navOptions
import com.balencio.app.R

val Fragment.nav: NavController get() = findNavController()

/** Opens a screen or sheet. A second quick tap does nothing. [instead] closes the current one on the way. */
fun Fragment.open(@IdRes screen: Int, args: Bundle? = null, instead: Boolean = false) {
    val here = nav.currentDestination?.id
    if (here == screen) return
    nav.navigate(screen, args, navOptions {
        anim {
            enter = R.anim.open_in
            exit = R.anim.open_out
            popEnter = R.anim.close_in
            popExit = R.anim.close_out
        }
        if (instead && here != null) popUpTo(here) { inclusive = true }
    })
}

/** The model that belongs to [screen], so a sheet above it can change what it shows. */
inline fun <reified VM : ViewModel> Fragment.modelOf(@IdRes screen: Int): Lazy<VM> =
    lazy(LazyThreadSafetyMode.NONE) { ViewModelProvider(nav.getBackStackEntry(screen))[VM::class.java] }
