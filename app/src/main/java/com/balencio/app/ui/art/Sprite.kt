package com.balencio.app.ui.art

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import androidx.annotation.VisibleForTesting
import kotlin.math.ceil

/**
 * A piece of a drawing that never changes shape. It is drawn once at the size it is shown, and after
 * that only moved, turned or faded, which costs the phone almost nothing.
 */
class Sprite(left: Float, top: Float, right: Float, bottom: Float, private val art: (Canvas) -> Unit) {

    private val place = RectF(left, top, right, bottom)
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
    private var kept: Bitmap? = null
    private var keptAt = 0f

    /** Gets it ready at [scale] pixels to one unit. Does nothing when it already is. */
    fun prepare(scale: Float) {
        if (scale <= 0 || scale == keptAt && kept != null) return
        val wide = ceil(place.width() * scale).toInt().coerceAtLeast(1)
        val tall = ceil(place.height() * scale).toInt().coerceAtLeast(1)
        kept = Bitmap.createBitmap(wide, tall, Bitmap.Config.ARGB_8888).also {
            Canvas(it).run {
                scale(wide / place.width(), tall / place.height())
                translate(-place.left, -place.top)
                art(this)
            }
            it.prepareToDraw()
        }
        keptAt = scale
    }

    fun draw(on: Canvas, scale: Float, alpha: Float = 1f) {
        if (alpha <= 0) return
        paint.alpha = (alpha.coerceAtMost(1f) * 255).toInt()
        if (keepThem) {
            prepare(scale)
            kept?.let { on.drawBitmap(it, null, place, paint) }
        } else {
            val whole = on.saveLayerAlpha(place, paint.alpha)
            art(on)
            on.restoreToCount(whole)
        }
    }

    fun forget() { kept = null }

    companion object {
        /** False draws every piece from scratch each time, to compare the two. */
        @VisibleForTesting var keepThem = true
    }
}
