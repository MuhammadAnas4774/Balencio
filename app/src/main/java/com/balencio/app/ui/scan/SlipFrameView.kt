package com.balencio.app.ui.scan

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.balencio.app.R

/** The outline of a slip, notches and all, over the camera. What is outside it is darker. */
class SlipFrameView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {

    private val dp = resources.displayMetrics.density
    private val slip = Path()
    private val around = Path()
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3 * dp
        color = ContextCompat.getColor(context, R.color.peach_400)
    }
    private val shade = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.ink_900)
        alpha = 150
    }

    /** Turns green once everything has been read. */
    var isFound = false
        set(value) {
            if (field == value) return
            field = value
            line.color = ContextCompat.getColor(context, if (value) R.color.success_500 else R.color.peach_400)
            invalidate()
        }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        val edge = 16 * dp
        val corner = 12 * dp
        val notch = 10 * dp
        val box = RectF(edge, edge, w - edge, h - edge)
        val tear = box.top + box.height() * 0.64f
        slip.reset()
        slip.moveTo(box.left + corner, box.top)
        slip.lineTo(box.right - corner, box.top)
        slip.quadTo(box.right, box.top, box.right, box.top + corner)
        slip.lineTo(box.right, tear - notch)
        slip.arcTo(RectF(box.right - notch, tear - notch, box.right + notch, tear + notch), 270f, -180f)
        slip.lineTo(box.right, box.bottom - corner)
        slip.quadTo(box.right, box.bottom, box.right - corner, box.bottom)
        slip.lineTo(box.left + corner, box.bottom)
        slip.quadTo(box.left, box.bottom, box.left, box.bottom - corner)
        slip.lineTo(box.left, tear + notch)
        slip.arcTo(RectF(box.left - notch, tear - notch, box.left + notch, tear + notch), 90f, -180f)
        slip.lineTo(box.left, box.top + corner)
        slip.quadTo(box.left, box.top, box.left + corner, box.top)
        slip.close()
        around.set(slip)
        around.addRect(0f, 0f, w.toFloat(), h.toFloat(), Path.Direction.CW)
        around.fillType = Path.FillType.EVEN_ODD
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawPath(around, shade)
        canvas.drawPath(slip, line)
    }
}
