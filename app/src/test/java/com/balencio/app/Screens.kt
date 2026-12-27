package com.balencio.app

import android.animation.ValueAnimator
import android.app.Activity
import android.app.Dialog
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import org.junit.Assert.assertTrue
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowDialog
import org.robolectric.util.ReflectionHelpers
import org.robolectric.util.ReflectionHelpers.ClassParameter
import java.io.File
import java.util.concurrent.TimeUnit

/** Lets everything that is waiting to happen on screen happen, animations included. */
fun settle(ms: Long = 600) = shadowOf(Looper.getMainLooper()).idleFor(ms, TimeUnit.MILLISECONDS)

/** 0 is what the phone's "remove animations" setting does. */
fun animationScale(scale: Float) = ReflectionHelpers.callStaticMethod<Unit>(
    ValueAnimator::class.java, "setDurationScale", ClassParameter.from(Float::class.javaPrimitiveType, scale)
)

/** For work done on another thread, such as checking a password. */
fun waitFor(what: String, seconds: Int = 15, done: () -> Boolean) {
    repeat(seconds * 50) {
        settle(20)
        if (done()) return
        Thread.sleep(20)
    }
    throw AssertionError("Still waiting for: $what")
}

/** Saves a picture to app/build/screens so a person can look at it. */
fun shoot(view: View, name: String) {
    settle()
    val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
    view.draw(Canvas(bitmap))
    File("build/screens").apply { mkdirs() }.resolve("$name.png").outputStream().use {
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
    }
}

fun shoot(activity: Activity, name: String) = shoot(activity.window.decorView, name)

val topDialog: Dialog get() = ShadowDialog.getLatestDialog()

fun View.all(): Sequence<View> = sequence {
    yield(this@all)
    if (this@all is ViewGroup) for (i in 0 until childCount) yieldAll(getChildAt(i).all())
}

/** Fails when any words on screen are cut short or run off the side. */
fun assertNothingCutOff(root: View) {
    val here = IntArray(2)
    for (view in root.all().filterIsInstance<TextView>().filter { it.isShown && it.width > 0 && it.text.isNotEmpty() }) {
        val layout = view.layout ?: continue
        val name = "'${view.text}'"
        val allowed = view.width - view.compoundPaddingLeft - view.compoundPaddingRight
        for (line in 0 until layout.lineCount) {
            assertTrue("$name is shortened with dots", layout.getEllipsisCount(line) == 0)
            assertTrue("$name is wider than its place", layout.getLineWidth(line) <= allowed + 1)
        }
        assertTrue("$name is cut off below", layout.height <= view.height + 1)
        view.getLocationInWindow(here)
        assertTrue("$name runs off the side", here[0] >= 0 && here[0] + view.width <= root.rootView.width + 1)
    }
}
