package com.balencio.app.ui

import android.view.View
import android.view.Window
import android.view.WindowInsets
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.balencio.app.R
import com.balencio.app.ScreenTest
import com.balencio.app.data.db.ownOrder
import com.balencio.app.settle
import com.balencio.app.ui.kit.FieldView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.shadows.ShadowDialog
import org.robolectric.util.ReflectionHelpers

class FullScreenTest : ScreenTest() {

    private fun assertBarsHidden(where: String, window: Window) {
        val asked: Int = ReflectionHelpers.callInstanceMethod(window.decorView.windowInsetsController!!, "getRequestedVisibleTypes")
        assertEquals("$where shows the battery or the bottom bar", 0, asked and (WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars()))
    }
    private fun assertBarsHiddenOnTop(where: String) =
        assertBarsHidden(where, ShadowDialog.getShownDialogs().last { it.isShowing }.window!!)

    private fun insets(camera: Int = 0, keyboard: Int = 0) = on {
        val all = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.displayCutout(), Insets.of(0, camera, 0, 0))
            .setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, keyboard)).build()
        ViewCompat.dispatchApplyWindowInsets(it.window.decorView, all)
    }.also { settle() }

    @Test fun `the bars are hidden on pages, sheets, questions and the calendar`() {
        parcel(ownOrder(me, "TRK-4821"))
        start()
        on { assertBarsHidden("Home", it.window) }
        tap(R.id.add); assertBarsHiddenOnTop("The + sheet")
        tap(R.id.parcel); on { assertBarsHidden("The form", it.window) }
        tap(view<FieldView>(R.id.date).input); assertBarsHiddenOnTop("The calendar")
        tapWords("Cancel")
        type(R.id.tracking, "TRK-1"); back(); assertBarsHiddenOnTop("The question")
        tapWords(word(R.string.leave_go))
        tap(R.id.tabOrders); tap(list().single().findViewById<View>(R.id.slip))
        tap(R.id.action); assertBarsHiddenOnTop("The menu")
    }

    @Test fun `titles stay clear of the camera, and the colour runs up behind it`() {
        shop("Rehman Shoes", 500.0); start()
        val before = view<View>(R.id.content).paddingTop
        val band = view<View>(R.id.band).height
        insets(camera = 90)
        assertEquals(before + 90, view<View>(R.id.content).paddingTop)
        assertEquals(band + 90, view<View>(R.id.band).height)
        insets(camera = 90)
        assertEquals("it is added once, not every time", before + 90, view<View>(R.id.content).paddingTop)
    }

    @Test fun `the keyboard pushes the page up and hides the bar`() {
        start(); tap(R.id.tabOrders)
        insets(keyboard = 700)
        assertFalse(shows(R.id.bottomBar))
        assertEquals(700, on { it.findViewById<View>(R.id.main_nav).let { page -> (page.parent as View).paddingBottom } })
        insets()
        assertTrue(shows(R.id.bottomBar))
    }

    @Test fun `on a form the bar stays away after the keyboard closes`() {
        start(); tap(R.id.add); tap(R.id.parcel)
        insets(keyboard = 700); insets()
        assertFalse(shows(R.id.bottomBar))
    }
}
