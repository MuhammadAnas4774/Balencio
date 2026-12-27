package com.balencio.app.ui.kit

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import com.balencio.app.R

/** The tracking number as a barcode. Hidden when the number cannot be written as one. */
class BarcodeView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {

    private val paint = Paint().apply { color = ContextCompat.getColor(context, R.color.purple_900) }
    private var modules: BooleanArray? = null

    init { importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO }

    var code: String = ""
        set(value) {
            field = value
            modules = Code128.modules(value)
            isVisible = modules != null
            invalidate()
        }

    override fun onDraw(canvas: Canvas) {
        val bars = modules ?: return
        // Whole pixels per bar keep the edges sharp, which a scanner needs.
        val unit = (width / bars.size).coerceAtLeast(1)
        bars.forEachIndexed { i, on ->
            if (on) canvas.drawRect((i * unit).toFloat(), 0f, ((i + 1) * unit).toFloat(), height.toFloat(), paint)
        }
    }
}
