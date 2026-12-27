package com.balencio.app.ui.art

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import androidx.core.content.ContextCompat
import com.balencio.app.R

/** The app's colours as paint, and the shapes more than one drawing uses. */
class Ink(context: Context) {
    val purple = ContextCompat.getColor(context, R.color.purple_900)
    val violet = ContextCompat.getColor(context, R.color.purple_600)
    val peach = ContextCompat.getColor(context, R.color.peach_400)
    val coral = ContextCompat.getColor(context, R.color.coral_400)
    val green = ContextCompat.getColor(context, R.color.success_500)
    val mint = ContextCompat.getColor(context, R.color.payment_surface_icon)
    val lilac = ContextCompat.getColor(context, R.color.purchase_border)
    val mist = ContextCompat.getColor(context, R.color.ink_100)
    val grey = ContextCompat.getColor(context, R.color.ink_500)
    val white = Color.WHITE

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val path = Path()
    val box = RectF()

    fun fill(color: Int, alpha: Float = 1f): Paint = fill.apply {
        this.color = color
        this.alpha = (alpha.coerceIn(0f, 1f) * 255).toInt()
    }

    fun line(color: Int, width: Float, round: Boolean = true, alpha: Float = 1f): Paint = stroke.apply {
        this.color = color
        this.alpha = (alpha.coerceIn(0f, 1f) * 255).toInt()
        strokeWidth = width
        strokeCap = if (round) Paint.Cap.ROUND else Paint.Cap.BUTT
        strokeJoin = if (round) Paint.Join.ROUND else Paint.Join.MITER
    }

    private fun Canvas.shape(paint: Paint, vararg points: Float) {
        path.rewind()
        path.moveTo(points[0], points[1])
        for (i in 2 until points.size step 2) path.lineTo(points[i], points[i + 1])
        path.close()
        drawPath(path, paint)
    }

    /** A parcel. [r] is from the middle to the top corner. An [edge] colour draws a gap around it. */
    fun parcel(on: Canvas, x: Float, y: Float, r: Float, color: Int, alpha: Float = 1f, edge: Int? = null) {
        val w = r * 0.9f
        val h = r / 2
        fun outline(paint: Paint) = on.shape(paint, x, y - r, x + w, y - h, x + w, y + h, x, y + r, x - w, y + h, x - w, y - h)
        if (edge != null) outline(line(edge, r * 0.36f, alpha = alpha))
        outline(fill(color, alpha))
        on.shape(fill(purple, 0.16f * alpha), x, y, x + w, y - h, x + w, y + h, x, y + r)
        on.shape(fill(white, 0.4f * alpha), x - w, y - h, x, y - r, x + w, y - h, x, y)
        // Tape, over the top and a little way down the front.
        val a = 0.38f
        val b = 0.62f
        on.shape(
            fill(purple, 0.85f * alpha), x - w + w * a, y - h - h * a, x - w + w * b, y - h - h * b,
            x + w * b, y - h * b, x + w * b, y - h * b + r * 0.34f, x + w * a, y - h * a + r * 0.34f, x + w * a, y - h * a
        )
    }

    fun shadow(on: Canvas, x: Float, y: Float, halfWidth: Float, strength: Float = 1f) {
        box.set(x - halfWidth, y - halfWidth * 0.13f, x + halfWidth, y + halfWidth * 0.13f)
        on.drawOval(box, fill(purple, 0.13f * strength))
    }

    fun block(on: Canvas, l: Float, t: Float, r: Float, b: Float, corner: Float, paint: Paint) {
        box.set(l, t, r, b)
        on.drawRoundRect(box, corner, corner, paint)
    }
}
