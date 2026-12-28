package com.balencio.app.ui.kit

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.View
import android.widget.TextView
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.fragment.app.Fragment
import com.balencio.app.R
import com.google.android.material.snackbar.Snackbar

tailrec fun Context.activity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.activity()
    else -> null
}

/** A short message at the bottom, above the bar, with Undo when the change can be reversed. */
fun Fragment.snack(text: CharSequence, undo: (() -> Unit)? = null) {
    val activity = activity ?: return
    val page = activity.findViewById<View>(android.R.id.content)
    // Often a form is closing at this very moment. Waiting a beat puts the message above the
    // bottom bar that comes back, instead of on top of it.
    page.post {
        if (activity.isFinishing || activity.isDestroyed) return@post
        val bar = Snackbar.make(page, text, if (undo == null) 3000 else 6000)
        val context = bar.context
        bar.setBackgroundTint(ContextCompat.getColor(context, R.color.ink_900))
        bar.setTextColor(ContextCompat.getColor(context, R.color.surface_0))
        bar.setActionTextColor(ContextCompat.getColor(context, R.color.peach_400))
        bar.view.findViewById<TextView>(com.google.android.material.R.id.snackbar_text).apply {
            typeface = ResourcesCompat.getFont(context, R.font.sofia_medium)
            textSize = 16f
            maxLines = 3
        }
        activity.findViewById<View>(R.id.bottomBar)?.takeIf { it.isShown }?.let { bar.anchorView = it }
        if (undo != null) bar.setAction(R.string.undo) { undo() }
        // While an earlier message slides away, this one waits in a queue that does not hold on to it.
        // If the phone cleared its memory just then, the message and its Undo would never appear.
        page.setTag(R.id.message, bar)
        bar.show()
    }
}

fun Fragment.snack(@StringRes text: Int, undo: (() -> Unit)? = null) = snack(getString(text), undo)
