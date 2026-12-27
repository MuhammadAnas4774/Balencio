package com.balencio.app.ui.kit

import android.view.ContextThemeWrapper
import android.view.LayoutInflater
import android.view.View
import android.view.View.MeasureSpec
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.test.core.app.ApplicationProvider
import com.balencio.app.R
import com.balencio.app.all
import com.balencio.app.data.model.OrderStatus
import com.balencio.app.shoot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import com.balencio.app.animationScale

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-xhdpi")
class KitTest {
    private val context = ContextThemeWrapper(ApplicationProvider.getApplicationContext(), R.style.Theme_Balencio)

    @Test fun `each stamp says its status in words`() {
        val stamp = StampView(context)
        val words = OrderStatus.values().map { stamp.show(it); stamp.text.toString() }
        assertEquals(listOf("Dispatched", "Received", "Return", "Paid"), words)
    }

    @Test fun `a stamp does not move when animations are off`() {
        animationScale(0f)
        try {
            val stamp = StampView(context).apply { show(OrderStatus.PAID, press = true) }
            assertEquals(1f, stamp.scaleX, 0f)
            assertEquals(1f, stamp.alpha, 0f)
        } finally {
            animationScale(1f)
        }
    }

    @Test fun `the barcode hides when it cannot be drawn`() {
        val view = BarcodeView(context)
        view.code = "TRK-4815"
        assertEquals(View.VISIBLE, view.visibility)
        view.code = "\u0679"
        assertEquals(View.GONE, view.visibility)
    }

    @Test fun `a field reads amounts and clears its mistake when fixed`() {
        val field = FieldView(context)
        field.error = "Type an amount"
        field.text = "12,500"
        assertNull(field.error)
        assertEquals(12500.0, field.amount!!, 0.0)
    }

    @Test fun `fields keep their own text when the phone turns`() {
        fun form() = LinearLayout(context).apply {
            addView(FieldView(context).apply { id = R.id.title })
            addView(FieldView(context).apply { id = R.id.text })
        }
        val before = form()
        (before.getChildAt(0) as FieldView).text = "TRK-4822"
        (before.getChildAt(1) as FieldView).text = "3000"
        val saved = android.util.SparseArray<android.os.Parcelable>()
        before.saveHierarchyState(saved)
        val after = form().apply { restoreHierarchyState(saved) }
        assertEquals("TRK-4822", (after.getChildAt(0) as FieldView).text)
        assertEquals("3000", (after.getChildAt(1) as FieldView).text)
    }

    @Test fun `picture of every part`() {
        val board = LayoutInflater.from(context).inflate(R.layout.test_kit, FrameLayout(context), false)
        board.parts<StampView>().zip(OrderStatus.values().toList() + OrderStatus.RECEIVED).forEach { (view, status) -> view.show(status) }
        board.parts<BarcodeView>().single().code = "TRK-4815"
        board.parts<BottomBarView>().single().select(BottomBarView.Tab.ORDERS)
        board.parts<FieldView>().last().error = "Type what the customer pays"
        board.measure(
            MeasureSpec.makeMeasureSpec(780, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        )
        board.layout(0, 0, board.measuredWidth, board.measuredHeight)
        shoot(board, "kit")
        assertTrue(board.measuredHeight > 0)
        assertFalse(board.parts<StampView>().any { it.text.isEmpty() })
    }

    private inline fun <reified T : View> View.parts(): List<T> = all().filterIsInstance<T>().toList()
}
