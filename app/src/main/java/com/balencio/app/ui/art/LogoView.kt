package com.balencio.app.ui.art

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.RectF
import android.util.AttributeSet
import android.view.animation.OvershootInterpolator
import android.view.animation.PathInterpolator

/**
 * The Balencio logo: a B with a parcel and rising bars inside it, crossed by an arrow going up.
 * The B arrives first, the parcel drops in, the bars grow, and the arrow draws itself through them.
 * Made for the app's purple; the gaps around each piece are painted in that colour.
 */
class LogoView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) :
    SceneView(context, attrs, wide = 108f, tall = 104f, entrance = LENGTH) {

    private val outer = letter(0f)
    private val inner = letter(6.5f)
    private val holes = letter(13f)
    private val rise = Path().apply { moveTo(2f, 97.5f); lineTo(40f, 51f); lineTo(51f, 64f); lineTo(90f, 17f) }
    private val measure = PathMeasure(rise, false)
    private val drawn = Path()
    private val head = Path().apply { moveTo(97f, 8.5f); lineTo(80.6f, 11.8f); lineTo(96.8f, 25.3f); close() }
    private val settle = OvershootInterpolator(1.6f)
    private val through = PathInterpolator(0.65f, 0f, 0.2f, 1f)

    private val b = sprite(11f, 1f, 87f, 97.5f) {
        it.drawPath(outer, ink.fill(ink.white))
        it.drawPath(inner, ink.fill(ink.mist))
        it.drawPath(holes, ink.fill(ink.purple))
    }
    private val parcel = sprite(-20f, -20f, 20f, 20f) { ink.parcel(it, 0f, 0f, 15.5f, ink.peach, edge = ink.purple) }

    init { setOnClickListener { replay() } }

    override fun paint(on: Canvas) {
        val gap = ink.purple
        on.translate(4f, 2f) // Room for the ends of the arrow.

        val letter = part(0, 340)
        val size = 0.9f + 0.1f * letter
        on.save()
        on.scale(size, size, 48f, 50f)
        on.put(b, letter)
        on.restore()

        // Each bar starts a little sooner after the last, like a wave.
        val starts = intArrayOf(300, 360, 410, 450)
        val heights = floatArrayOf(9f, 16f, 11f, 22f)
        for (i in 0..3) {
            val tall = heights[i] * part(starts[i], 300)
            val left = 29f + i * 8.4f
            if (tall > 0) on.drawRect(left, 82.2f - tall, left + 5.6f, 82.2f, ink.fill(ink.peach))
        }

        val drop = part(170, 420, settle)
        on.put(parcel, 43.5f, 33f - 20f * (1 - drop), alpha = part(170, 160))

        // The line, then its head, which lands as the line gets there. Both gaps go down first,
        // so the head joins the line instead of being cut off from it.
        val along = part(440, 430, through)
        val tip = part(800, 250, settle)
        drawn.rewind()
        measure.getSegment(0f, measure.length * along, drawn, true)
        on.save()
        on.clipRect(-4f, 0f, 104f, 95.2f)
        if (along > 0) on.drawPath(drawn, ink.line(gap, 14f, round = false))
        head(on, tip, ink.line(gap, 6f))
        if (along > 0) {
            on.drawPath(drawn, ink.line(ink.peach, 8.5f, round = false))
            on.save()
            on.translate(-1.4f, -1.2f)
            on.drawPath(drawn, ink.line(ink.white, 2.6f, round = false, alpha = 0.4f))
            on.restore()
        }
        head(on, tip, ink.fill(ink.peach))
        on.restore()
    }

    private fun head(on: Canvas, size: Float, paint: Paint) {
        if (size <= 0) return
        on.save()
        on.scale(size, size, 90f, 17f)
        on.drawPath(head, paint)
        on.restore()
    }

    /** The B, drawn [inset] units inside its own edge: two bowls that share a stem. */
    private fun letter(inset: Float) = Path().apply {
        fillType = Path.FillType.WINDING
        bowl(13.5f + inset, 3.3f + inset, 54f, 49.1f - inset)
        bowl(13.5f + inset, 43f + inset, 57.5f, 95.2f - inset)
    }

    private fun Path.bowl(left: Float, top: Float, middle: Float, bottom: Float) {
        val r = (bottom - top) / 2
        moveTo(left, top)
        lineTo(middle, top)
        arcTo(RectF(middle - r, top, middle + r, bottom), -90f, 180f)
        lineTo(left, bottom)
        close()
    }

    companion object {
        /** How long the logo takes to put itself together. */
        const val LENGTH = 1050
    }
}
