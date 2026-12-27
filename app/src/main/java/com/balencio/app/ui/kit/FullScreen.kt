package com.balencio.app.ui.kit

import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.Window
import android.view.WindowManager
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.doOnAttach
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/**
 * Uses the whole screen: no battery and clock at the top, no buttons or line at the bottom.
 * Swiping in from the top or bottom edge shows them for a moment.
 */
abstract class FullScreenActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        // Every sheet and calendar is a window of its own, and would bring the bars back.
        supportFragmentManager.registerFragmentLifecycleCallbacks(object : FragmentManager.FragmentLifecycleCallbacks() {
            override fun onFragmentViewCreated(manager: FragmentManager, fragment: Fragment, view: View, state: Bundle?) {
                (fragment as? DialogFragment)?.dialog?.window?.hideBars()
            }
        }, true)
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                    else WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        window.hideBars()
    }

    // The phone brings them back after a call, a notification or another app.
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) window.hideBars()
    }

    /**
     * Keeps [page] above the keyboard, and clear of a camera at the side when the phone is turned.
     * The top is left to each page, so its colour can run up behind the camera.
     */
    protected fun fit(page: View, onKeyboard: (Boolean) -> Unit = {}) {
        ViewCompat.setOnApplyWindowInsetsListener(page) { view, insets ->
            val camera = insets.getInsets(WindowInsetsCompat.Type.displayCutout())
            val keyboard = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom
            view.setPadding(camera.left, 0, camera.right, keyboard)
            onKeyboard(keyboard > 0)
            insets
        }
    }
}

fun Window.hideBars() {
    WindowCompat.getInsetsController(this, decorView).run {
        systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        hide(WindowInsetsCompat.Type.systemBars())
    }
}

/** Like show(), without the bars coming back while the question is open. */
fun MaterialAlertDialogBuilder.ask(): AlertDialog = create().apply {
    window?.hideBars()
    show()
}

/** Starts this view's content below the camera. Its background still reaches the top edge. */
fun View.belowCamera() {
    val own = paddingTop
    onCamera { updatePadding(top = own + it) }
}

/** Makes a coloured block taller by the height of the camera, to match content that moved down. */
fun View.tallerByCamera() {
    val own = layoutParams.height
    onCamera { extra -> updateLayoutParams { height = own + extra } }
}

private fun View.onCamera(change: (Int) -> Unit) {
    ViewCompat.setOnApplyWindowInsetsListener(this) { _, insets ->
        change(insets.getInsets(WindowInsetsCompat.Type.displayCutout()).top)
        insets
    }
    // A page opened later has missed the first round.
    doOnAttach { ViewCompat.requestApplyInsets(it) }
}
