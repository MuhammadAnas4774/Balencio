package com.balencio.app.ui.art

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.TimeInterpolator
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import androidx.annotation.VisibleForTesting
import com.balencio.app.ui.kit.Motion
import kotlin.math.min

/**
 * A picture drawn in code. It plays its entrance once when it first appears, then repeats a quiet
 * loop if it has one. With animations turned off on the phone, the finished picture is simply there.
 *
 * Drawings use their own units, [wide] by [tall], and are scaled to fit whatever room they get.
 */
abstract class SceneView(
    context: Context, attrs: AttributeSet?,
    private val wide: Float, private val tall: Float,
    private val entrance: Int, private val loop: Int = 0
) : View(context, attrs) {

    protected val ink = Ink(context)

    /** Milliseconds since the entrance began. */
    private var now = 0f

    /** How far through the loop, from 0 to 1. */
    protected var turn = 0f
        private set

    /** True when nothing may move, so a scene can pick the moment that tells its story best. */
    protected var still = false
        private set

    private var entered = false
    private var running: ValueAnimator? = null

    private val sprites = mutableListOf<Sprite>()
    private var unit = 0f

    /** The entrance is over, so everything is in its final place. */
    protected val settled: Boolean get() = now >= entrance

    /** False holds it still, for a page that is off to the side. It goes on from there when true again. */
    var active = true
        set(value) {
            if (field == value) return
            field = value
            if (value) goOn() else halt()
        }

    init { importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO }

    /** A piece that keeps its shape, drawn within these edges. */
    protected fun sprite(left: Float, top: Float, right: Float, bottom: Float, art: (Canvas) -> Unit) =
        Sprite(left, top, right, bottom, art).also { sprites += it }

    protected fun Canvas.put(sprite: Sprite, alpha: Float = 1f) = sprite.draw(this, unit, alpha)

    /** Draws [sprite] with its own middle at [x], [y]. */
    protected fun Canvas.put(sprite: Sprite, x: Float, y: Float, size: Float = 1f, turned: Float = 0f, alpha: Float = 1f) {
        if (size <= 0) return
        save()
        translate(x, y)
        if (turned != 0f) rotate(turned)
        if (size != 1f) scale(size, size)
        put(sprite, alpha)
        restore()
    }

    /** Draws the moment given by [part] and [turn]. */
    protected abstract fun paint(on: Canvas)

    /** How far along one part is, from 0 to 1, when it starts at [from] and takes [length]. */
    protected fun part(from: Int, length: Int, ease: TimeInterpolator = Motion.easeOut): Float =
        ease.getInterpolation(((now - from) / length).coerceIn(0f, 1f))

    @get:VisibleForTesting val isPlaying: Boolean get() = running?.isRunning == true

    /** Plays the entrance again from the start. */
    fun replay() {
        entered = false
        goOn()
    }

    /** Skips to the finished entrance. */
    fun finish() {
        entered = true
        now = entrance.toFloat()
        goOn()
    }

    /** One exact moment, held. For checking the drawing. */
    fun hold(atMs: Int, turn: Float = 0f) {
        halt()
        now = atMs.toFloat()
        this.turn = turn
        invalidate()
    }

    /** Goes on from wherever it is: the entrance if that has not been seen, or else the loop. */
    private fun goOn() {
        halt()
        still = !Motion.isOn(context)
        when {
            still -> { entered = true; now = entrance.toFloat(); turn = 0f; invalidate() }
            !isShown || !active -> invalidate() // It starts when it is seen.
            !entered -> play(entrance, repeat = false) { now = it * entrance; turn = 0f }
            loop > 0 && loops -> play(loop, repeat = true) { now = entrance.toFloat(); turn = it }
            else -> { now = entrance.toFloat(); invalidate() }
        }
    }

    private fun play(length: Int, repeat: Boolean, step: (Float) -> Unit) {
        running = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = length.toLong()
            interpolator = LinearInterpolator()
            if (repeat) repeatCount = ValueAnimator.INFINITE
            addUpdateListener { step(it.animatedValue as Float); invalidate() }
            if (!repeat) addListener(object : AnimatorListenerAdapter() {
                private var cancelled = false
                override fun onAnimationCancel(animation: Animator) { cancelled = true }
                override fun onAnimationEnd(animation: Animator) {
                    if (cancelled) return
                    entered = true
                    goOn()
                }
            })
            start()
        }
    }

    private fun halt() {
        running?.cancel()
        running = null
    }

    override fun onVisibilityAggregated(isVisible: Boolean) {
        super.onVisibilityAggregated(isVisible)
        if (isVisible) goOn() else halt()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        halt()
        sprites.forEach { it.forget() }
    }

    // Ahead of the first frame, so the entrance does not start with a stutter.
    override fun onSizeChanged(width: Int, height: Int, oldWidth: Int, oldHeight: Int) {
        unit = min(width / wide, height / tall)
        sprites.forEach { it.prepare(unit) }
    }

    override fun onMeasure(widthSpec: Int, heightSpec: Int) {
        val width = MeasureSpec.getSize(widthSpec)
        val wanted = (width * tall / wide).toInt()
        val height = when (MeasureSpec.getMode(heightSpec)) {
            MeasureSpec.EXACTLY -> MeasureSpec.getSize(heightSpec)
            MeasureSpec.AT_MOST -> min(wanted, MeasureSpec.getSize(heightSpec))
            else -> wanted
        }
        setMeasuredDimension(width, height)
    }

    override fun onDraw(canvas: Canvas) {
        canvas.save()
        canvas.translate((width - wide * unit) / 2, (height - tall * unit) / 2)
        canvas.scale(unit, unit)
        paint(canvas)
        canvas.restore()
    }

    companion object {
        /** Tests wait for the screen to be quiet, which it never is while a loop runs. */
        @VisibleForTesting var loops = true
    }
}
