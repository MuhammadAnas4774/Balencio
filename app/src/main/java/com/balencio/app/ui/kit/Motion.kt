package com.balencio.app.ui.kit

import android.animation.ValueAnimator
import android.content.Context
import android.os.Build
import android.provider.Settings
import android.view.View
import android.view.animation.BounceInterpolator
import android.view.animation.PathInterpolator

object Motion {
    val easeOut = PathInterpolator(0.23f, 1f, 0.32f, 1f)

    /** False when the phone's settings turn animations off. */
    fun isOn(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) ValueAnimator.areAnimatorsEnabled()
        else Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f

    /** A stamp coming down on paper. */
    fun press(view: View) {
        if (!isOn(view.context)) return
        view.animate().cancel()
        view.scaleX = 1.7f
        view.scaleY = 1.7f
        view.alpha = 0f
        view.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(260).setInterpolator(easeOut).start()
    }

    /** A small jump, for something that has just been added to. */
    fun hop(view: View) {
        if (!isOn(view.context)) return
        val up = 9 * view.resources.displayMetrics.density
        view.animate().cancel()
        view.animate().translationY(-up).setDuration(120).setInterpolator(easeOut).withEndAction {
            view.animate().translationY(0f).setDuration(260).setInterpolator(BounceInterpolator()).start()
        }.start()
    }
}
