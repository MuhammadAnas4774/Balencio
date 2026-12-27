package com.balencio.app.ui.art

import android.content.Context
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.util.AttributeSet
import android.view.animation.OvershootInterpolator
import android.view.animation.PathInterpolator
import androidx.core.content.res.ResourcesCompat
import com.balencio.app.R
import com.balencio.app.data.model.OrderStatus
import com.balencio.app.ui.kit.label
import kotlin.math.PI
import kotlin.math.sin

private val settle = OvershootInterpolator(1.7f)
private val fall = PathInterpolator(0.45f, 0f, 0.9f, 0.6f)

private fun wave(turn: Float) = sin(turn * 2 * PI).toFloat()

/** A parcel on its way, going from Dispatched to Received to Paid, while the van drives below. */
class DeliveryScene @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) :
    SceneView(context, attrs, wide = 320f, tall = 280f, entrance = 1300, loop = 6000) {

    private val route = Path().apply { moveTo(48f, 118f); quadTo(160f, -30f, 272f, 118f) }
    private val measure = PathMeasure(route, false)
    private val drawn = Path()
    private val place = FloatArray(2)
    private val dashes = DashPathEffect(floatArrayOf(7f, 8f), 0f)
    private val steps = listOf(OrderStatus.DISPATCHED, OrderStatus.RECEIVED, OrderStatus.PAID)
    private val words = steps.map { context.getString(it.label) }
    private val type = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = ResourcesCompat.getFont(context, R.font.sofia_condensed_extrabold)
        textSize = 23f
        textAlign = Paint.Align.CENTER
        color = ink.purple
    }

    override fun paint(on: Canvas) {
        val ground = part(0, 380)
        on.drawCircle(160f, 142f, 104f * (0.86f + 0.14f * ground), ink.fill(ink.lilac, 0.6f * ground))
        on.drawLine(160 - 142 * ground, 244f, 160 + 142 * ground, 244f, ink.line(ink.purple, 3f))

        // The route, then the pin it ends at.
        val along = part(480, 480)
        if (along > 0) {
            drawn.rewind()
            measure.getSegment(0f, measure.length * along, drawn, true)
            on.drawPath(drawn, ink.line(ink.violet, 2.5f).apply { pathEffect = dashes })
            ink.line(ink.violet, 1f).pathEffect = null
        }
        pin(on, 48f, 118f, ink.violet, part(420, 300, settle))
        pin(on, 272f, 118f, ink.green, part(860, 300, settle))

        // One trip per loop. It rests at the end long enough to read "Paid".
        val trip = if (still) 0.5f else (turn / 0.82f).coerceAtMost(1f)
        val step = if (still) 1 else (trip * 3).toInt().coerceAtMost(2)
        val shown = part(980, 260, settle)
        measure.getPosTan(measure.length * trip, place, null)
        val since = ((trip * 3 - step) / 0.16f).coerceIn(0f, 1f) // Just after each change.
        val hop = if (step == 0 || trip >= 1f) 0f else 7f * sin(since * PI).toFloat()
        val leaving = if (turn > 0.94f) 1 - (turn - 0.94f) / 0.06f else 1f
        ink.parcel(on, place[0], place[1] - 14f - hop, 17f * shown, color(step), leaving.coerceIn(0f, 1f), edge = ink.white)

        if (shown > 0) {
            val press = if (still) 1f else 1f + 0.55f * (1 - since) * (if (step == 0) 0f else 1f)
            stamp(on, step, shown * press, leaving * (0.35f + 0.65f * since))
        }

        // The van rolls in and slows down. Its wheels turn exactly as far as it travels.
        val x = -190f + 262f * part(120, 1000)
        val rolled = (x + 190f) + turn * 6 * 2 * PI.toFloat() * 13f
        val bob = if (still) 0f else wave(turn * 14) * 0.9f
        van(on, x, 244f, rolled, bob)
        if (!still && part(1100, 200) > 0) for (i in 0..2) { // Air rushing past.
            val far = ((turn * 7 + i * 0.33f) % 1f)
            on.drawLine(60 - far * 46, 196f + i * 13, 46 - far * 46, 196f + i * 13, ink.line(ink.grey, 2.4f, alpha = (1 - far) * part(1100, 200)))
        }
    }

    private fun color(step: Int) = when (step) { 0 -> ink.violet; 1 -> ink.peach; else -> ink.green }

    private fun pin(on: Canvas, x: Float, y: Float, color: Int, size: Float) {
        if (size <= 0) return
        on.drawCircle(x, y, 8f * size, ink.fill(color))
        on.drawCircle(x, y, 3.2f * size, ink.fill(ink.white))
    }

    private fun stamp(on: Canvas, step: Int, size: Float, alpha: Float) {
        val half = type.measureText(words[step]) / 2 + 9
        on.save()
        on.rotate(-4f, 160f, 118f)
        on.scale(size, size, 160f, 118f)
        ink.block(on, 160 - half, 101f, 160 + half, 133f, 4f, ink.fill(when (step) { 0 -> ink.lilac; 1 -> ink.peach; else -> ink.mint }, alpha))
        ink.block(on, 160 - half, 101f, 160 + half, 133f, 4f, ink.line(ink.purple, 2f, alpha = alpha))
        type.alpha = (alpha.coerceIn(0f, 1f) * 255).toInt()
        on.drawText(words[step], 160f, 125f, type)
        on.restore()
    }

    private val cab = Path().apply {
        moveTo(104f, -66f); lineTo(134f, -66f); quadTo(141f, -66f, 145f, -59f); lineTo(156f, -39f)
        quadTo(160f, -36f, 160f, -30f); lineTo(160f, -13f); lineTo(104f, -13f); close()
    }
    private val glass = Path().apply { moveTo(114f, -58f); lineTo(132f, -58f); quadTo(136f, -58f, 138f, -54f); lineTo(145f, -40f); lineTo(114f, -40f); close() }

    private fun van(on: Canvas, x: Float, floor: Float, rolled: Float, bob: Float) {
        ink.shadow(on, x + 80, floor + 1, 84f)
        on.save()
        on.translate(x, floor - bob)
        ink.block(on, 0f, -86f, 100f, -13f, 7f, ink.fill(ink.purple))
        ink.block(on, 0f, -34f, 100f, -26f, 0f, ink.fill(ink.peach))
        ink.parcel(on, 50f, -60f, 17f, ink.peach)
        on.drawPath(cab, ink.fill(ink.peach))
        on.drawPath(glass, ink.fill(ink.white))
        ink.block(on, 154f, -24f, 162f, -14f, 2f, ink.fill(ink.white))
        on.restore()
        for (wheel in floatArrayOf(28f, 128f)) {
            on.save()
            on.translate(x + wheel, floor - 13)
            on.drawCircle(0f, 0f, 13f, ink.fill(ink.purple))
            on.drawCircle(0f, 0f, 13f, ink.line(ink.white, 2f))
            on.rotate(rolled / 13f * 180f / PI.toFloat())
            on.drawCircle(0f, 0f, 5.5f, ink.fill(ink.lilac))
            on.drawLine(0f, -9f, 0f, 9f, ink.line(ink.lilac, 2f))
            on.drawLine(-9f, 0f, 9f, 0f, ink.line(ink.lilac, 2f))
            on.restore()
        }
    }
}

/** A shop opening up: the awning unrolls, stock lands on the shelf, and the bill comes out. */
class ShopScene @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) :
    SceneView(context, attrs, wide = 320f, tall = 280f, entrance = 1450, loop = 5000) {

    private val stripe = Path()

    override fun paint(on: Canvas) {
        val ground = part(0, 380)
        on.drawCircle(160f, 142f, 104f * (0.86f + 0.14f * ground), ink.fill(ink.lilac, 0.6f * ground))
        on.drawLine(160 - 142 * ground, 244f, 160 + 142 * ground, 244f, ink.line(ink.purple, 3f))

        // The building stands up from the ground.
        val up = part(80, 420)
        if (up <= 0) return
        on.save()
        on.scale(1f, up, 160f, 243f)
        ink.block(on, 58f, 92f, 242f, 243f, 4f, ink.fill(ink.white))
        ink.block(on, 58f, 92f, 242f, 243f, 4f, ink.line(ink.purple, 3f))
        ink.block(on, 176f, 152f, 222f, 243f, 3f, ink.fill(ink.violet))
        ink.block(on, 184f, 160f, 214f, 200f, 2f, ink.fill(ink.lilac))
        on.drawCircle(213f, 212f, 3f, ink.fill(ink.peach))
        ink.block(on, 76f, 152f, 162f, 214f, 3f, ink.fill(ink.mist))
        ink.block(on, 76f, 152f, 162f, 214f, 3f, ink.line(ink.purple, 2.5f))
        on.drawLine(70f, 216f, 168f, 216f, ink.line(ink.purple, 5f))
        on.restore()

        // Stock on the shelf, each landing sooner after the one before.
        val lands = intArrayOf(720, 820, 900)
        val colors = intArrayOf(ink.peach, ink.violet, ink.coral)
        on.save()
        on.clipRect(78f, 120f, 160f, 214f)
        for (i in 0..2) {
            val down = part(lands[i], 340, settle)
            ink.parcel(on, 96f + i * 23, 201f - 52 * (1 - down), 12f, colors[i], part(lands[i], 90))
        }
        on.restore()

        on.save()
        on.scale(1f, up, 160f, 243f)
        ink.block(on, 50f, 78f, 250f, 98f, 4f, ink.fill(ink.purple))
        on.restore()
        for (i in 0..5) {
            val length = 36f * part(400 + i * 45 - i * i * 3, 420, settle)
            if (length <= 0.5f) continue
            val left = 54f + i * 32f
            val sway = if (still) 0f else 1.8f * wave(turn + i * 0.11f)
            stripe.rewind()
            stripe.moveTo(left, 97f)
            stripe.lineTo(left + 32, 97f)
            stripe.lineTo(left + 32, 97f + length)
            stripe.quadTo(left + 16, 97f + length + 17 + sway, left, 97f + length)
            stripe.close()
            on.drawPath(stripe, ink.fill(if (i % 2 == 0) ink.peach else ink.white))
            on.drawPath(stripe, ink.line(ink.purple, 2.5f))
        }

        bill(on, part(1000, 420))
    }

    /** What you owe, on a slip like the ones in the app. */
    private fun bill(on: Canvas, out: Float) {
        if (out <= 0) return
        on.save()
        on.translate(0f, 70 * (1 - out))
        on.rotate(5f + (if (still) 0f else 1.4f * wave(turn)), 252f, 160f)
        ink.block(on, 206f, 142f, 298f, 262f, 7f, ink.fill(ink.purple, 0.12f * out).also { on.translate(0f, 4f) })
        on.translate(0f, -4f)
        ink.block(on, 206f, 142f, 298f, 262f, 7f, ink.fill(ink.peach, out))
        val lines = floatArrayOf(44f, 32f, 38f)
        for (i in 0..2) {
            val wide = part(1080 + i * 60, 260)
            val y = 162f + i * 15
            if (wide > 0) {
                on.drawLine(218f, y, 218 + lines[i] * wide, y, ink.line(ink.purple, 4f, alpha = 0.55f))
                on.drawLine(286 - 14 * wide, y, 286f, y, ink.line(ink.purple, 4f))
            }
        }
        for (dash in 0..6) on.drawLine(218f + dash * 10, 210f, 223f + dash * 10, 210f, ink.line(ink.purple, 2f, alpha = out))
        on.drawCircle(206f, 210f, 6f, ink.fill(ink.white, out))
        on.drawCircle(298f, 210f, 6f, ink.fill(ink.white, out))
        val total = part(1220, 230, settle)
        if (total > 0) ink.block(on, 286 - 52 * total, 226f, 286f, 242f, 3f, ink.fill(ink.purple))
        on.restore()
    }
}

/** The scale in Balencio's name: a parcel on one side, and coins on the other until both are level. */
class BalanceScene @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) :
    SceneView(context, attrs, wide = 320f, tall = 280f, entrance = 1700, loop = 5200) {

    private val coins = intArrayOf(760, 960, 1130)
    private val dish = Path().apply { moveTo(-46f, 0f); lineTo(46f, 0f); quadTo(38f, 17f, 0f, 17f); quadTo(-38f, 17f, -46f, 0f); close() }

    override fun paint(on: Canvas) {
        val ground = part(0, 380)
        on.drawCircle(160f, 142f, 104f * (0.86f + 0.14f * ground), ink.fill(ink.lilac, 0.6f * ground))

        val up = part(60, 380)
        ink.shadow(on, 160f, 246f, 70f, up)
        ink.block(on, 104f, 234f, 216f, 245f, 5f, ink.fill(ink.purple, up))
        ink.block(on, 155f, 235 - 157 * up, 165f, 236f, 4f, ink.fill(ink.purple, up))
        if (up <= 0) return

        // The parcel tips it. Every coin that lands brings it a third of the way back.
        var tilt = -13f * part(520, 460, settle)
        for (coin in coins) tilt += 13f / 3 * part(coin + 170, 420, settle)
        if (!still) tilt += 1.5f * wave(turn)

        val wide = 100 * part(180, 380)
        val angle = Math.toRadians(tilt.toDouble())
        val dx = (Math.cos(angle) * wide).toFloat()
        val dy = (Math.sin(angle) * wide).toFloat()
        val top = 82f
        on.drawLine(160 - dx, top - dy, 160 + dx, top + dy, ink.line(ink.purple, 7f))
        on.drawCircle(160f, top, 11f * part(120, 300, settle), ink.fill(ink.peach))
        on.drawCircle(160f, top, 11f * part(120, 300, settle), ink.line(ink.purple, 4f))

        val hung = part(320, 300)
        pan(on, 160 - dx, top - dy, hung) {
            val down = part(330, 230, fall)
            if (down > 0) ink.parcel(on, 0f, -27f - 80 * (1 - down), 27f, ink.peach, part(330, 90))
        }
        pan(on, 160 + dx, top + dy, hung) {
            for (i in coins.indices) {
                val down = part(coins[i], 200, fall)
                if (down > 0) coin(on, -7f - i * 11f - 80 * (1 - down), part(coins[i], 80))
            }
        }
    }

    /** A dish on two strings. It hangs straight down however the beam leans. */
    private fun pan(on: Canvas, x: Float, y: Float, hung: Float, what: () -> Unit) {
        if (hung <= 0) return
        val drop = 88 * hung
        on.drawLine(x, y, x - 42 * hung, y + drop, ink.line(ink.violet, 2f))
        on.drawLine(x, y, x + 42 * hung, y + drop, ink.line(ink.violet, 2f))
        on.save()
        on.translate(x, y + drop)
        what()
        on.scale(hung, 1f)
        on.drawPath(dish, ink.fill(ink.purple))
        on.restore()
    }

    private fun coin(on: Canvas, y: Float, alpha: Float) {
        ink.box.set(-24f, y - 7, 24f, y + 7)
        on.save()
        on.translate(0f, 5f)
        on.drawOval(ink.box, ink.fill(ink.purple, alpha))
        on.restore()
        on.drawOval(ink.box, ink.fill(ink.peach, alpha))
        on.drawOval(ink.box, ink.line(ink.purple, 2f, alpha = alpha))
        ink.box.inset(8f, 3f)
        on.drawOval(ink.box, ink.line(ink.purple, 1.5f, alpha = 0.6f * alpha))
    }
}

/** One parcel dropping in, for a list with nothing in it yet. */
class ParcelScene @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) :
    SceneView(context, attrs, wide = 200f, tall = 150f, entrance = 900, loop = 4200) {

    override fun paint(on: Canvas) {
        val down = part(60, 300, fall)
        // It squashes as it lands, then lifts a little now and then, as if asking to be picked up.
        val squash = if (down < 1) 0f else 0.14f * (1 - part(360, 340, settle))
        val lift = if (still || turn < 0.7f) 0f else 9f * sin((turn - 0.7f) / 0.3f * PI).toFloat()
        ink.shadow(on, 100f, 132f, (30 + 18 * down) * (1 - lift / 40), down)
        on.save()
        on.scale(1 + squash, 1 - squash, 100f, 130f)
        ink.parcel(on, 100f, 84f - 110 * (1 - down) - lift, 46f, ink.lilac, part(60, 80))
        on.restore()

        // Three short lines burst out as it hits the ground.
        val burst = part(350, 260)
        if (burst > 0 && burst < 1) for (side in intArrayOf(-1, 1)) for (i in 0..1) {
            val x = 100f + side * (56 + 16 * burst)
            val y = 120f - i * 16
            on.drawLine(x, y, x + side * 12 * (1 - burst), y - i * 6 * (1 - burst), ink.line(ink.peach, 4f, alpha = 1 - burst))
        }
    }
}
