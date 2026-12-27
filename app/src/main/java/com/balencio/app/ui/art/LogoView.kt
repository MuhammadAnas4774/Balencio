package com.balencio.app.ui.art

import android.content.Context
import android.graphics.Canvas
import android.util.AttributeSet
import android.view.animation.OvershootInterpolator
import androidx.core.graphics.PathParser

/**
 * The Balencio logo: a B that is one of the app's own parcel slips. The upper bowl is the peach label,
 * with a barcode that rises like a chart. The lower bowl is the paper, with a parcel on it. The tear
 * line runs across its waist. Its shape follows the B of the title font, so the two sit well together.
 *
 * The label arrives, the paper feeds out from the tear line, the bars rise and the parcel lands.
 * The app icon in res/drawable/ic_launcher_foreground.xml uses the same shapes.
 */
class LogoView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) :
    SceneView(context, attrs, wide = 64f, tall = 96f, entrance = LENGTH) {

    private val label = sprite(-1f, -1f, 61f, 47f) { it.drawPath(PathParser.createPathFromPathData(LABEL), ink.fill(ink.peach)) }
    private val paper = sprite(-1f, 40f, 61f, 93f) { it.drawPath(PathParser.createPathFromPathData(PAPER), ink.fill(ink.white)) }
    private val parcel = sprite(-16f, -16f, 16f, 16f) { ink.parcel(it, 0f, 0f, 15f, ink.peach) }
    private val settle = OvershootInterpolator(1.5f)

    init { setOnClickListener { replay() } }

    override fun paint(on: Canvas) {
        on.translate(2f, 2f)

        val arrive = part(0, 320)
        val size = 0.92f + 0.08f * arrive
        on.save()
        on.scale(size, size, 30f, TEAR)
        on.put(label, arrive)

        // The paper comes out of the tear line, the way a slip leaves a printer.
        val out = part(180, 380)
        if (out > 0) {
            on.save()
            on.clipRect(-1f, TEAR - 6, 61f, TEAR + 47 * out)
            on.translate(0f, -10f * (1 - out))
            on.put(paper)
            on.restore()
        }

        // Each bar starts a little sooner after the last, like a wave.
        var left = 11.5f
        for (i in WIDTHS.indices) {
            val tall = HEIGHTS[i] * part(STARTS[i], 280, settle)
            if (tall > 0) on.drawRect(left, 35f - tall, left + WIDTHS[i], 35f, ink.fill(ink.purple))
            left += WIDTHS[i] + 2.6f
        }

        val along = part(420, 260)
        for (i in 0..4) {
            val from = 9.5f + i * 7.3f
            val to = (9.5f + 32.5f * along).coerceAtMost(from + 4.2f)
            if (to > from) on.drawLine(from, TEAR, to, TEAR, ink.line(ink.purple, 2.2f, round = false))
        }

        val land = part(560, 380, settle)
        on.put(parcel, 29.5f, 69f - 16f * (1 - land), alpha = part(560, 140))
        on.restore()
    }

    companion object {
        /** How long the logo takes to put itself together. */
        const val LENGTH = 1050

        private const val TEAR = 46f
        private const val LABEL = "M5.2,46A5.2,5.2 0 0 0 0,40.8V4A4,4 0 0 1 4,0H33C49,0 57,7.5 57,21C57,32.5 52,40 43,44.5V46z"
        private const val PAPER = "M5.2,46H43C54.5,49.5 60,57 60,68.5C60,84.5 51,92 34,92H4A4,4 0 0 1 0,88V51.2A5.2,5.2 0 0 0 5.2,46z"
        private val WIDTHS = floatArrayOf(4f, 2f, 5f, 2f, 5f)
        private val HEIGHTS = floatArrayOf(8f, 11.5f, 15f, 18.5f, 23f)
        private val STARTS = intArrayOf(330, 390, 440, 480, 510)
    }
}
