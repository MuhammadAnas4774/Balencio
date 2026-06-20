package com.balencio.app.ui.widget

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.animation.DecelerateInterpolator
import androidx.core.content.ContextCompat

/**
 * Curved bottom navigation bar.
 *
 * Layout split:
 *   ┌───────────────────────────────────┐  ← top of view (transparent)
 *   │     [●]   active circle           │  ← upper 45% of view height
 *   ├─────╱ ╲───────────────────────────┤  ← arch at barTop
 *   │  [■]  [■]  [■]  inactive icons   │  ← lower 55% = purple bar
 *   └───────────────────────────────────┘
 *
 * Everything is drawn inside the view bounds — no clipping issues.
 */
class CurvedBottomNavView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    data class NavItem(val iconRes: Int, val label: String, var bmp: Bitmap? = null)

    private val items = mutableListOf<NavItem>()
    private var selectedIndex = 0
    private var animPos = 0f   // animated fractional index position

    // ── Brand palette ─────────────────────────────────────────────────────────
    private val purpleDark   = Color.parseColor("#312C51")
    private val peach        = Color.parseColor("#F0C38E")
    private val iconMuted    = Color.parseColor("#8A7FA8")
    private val iconOnPeach  = Color.parseColor("#312C51")

    // ── Paints ────────────────────────────────────────────────────────────────
    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = purpleDark }

    private val circleShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#40000000")
        maskFilter = BlurMaskFilter(14f, BlurMaskFilter.Blur.NORMAL)
    }

    private val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = peach }

    private val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        colorFilter = PorterDuffColorFilter(iconMuted, PorterDuff.Mode.SRC_IN)
        alpha = 200
    }

    private val selectedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        colorFilter = PorterDuffColorFilter(iconOnPeach, PorterDuff.Mode.SRC_IN)
    }

    private val bgPath = Path()

    // ── Geometry (all derived from view dimensions at draw time) ──────────────
    /** Y where the purple bar background starts */
    private val barTop       get() = height * 0.40f
    /** Radius of the floating circle — smaller to avoid slot overflow */
    private val circleR      get() = (height - barTop) * 0.50f
    /** Y-center of the circle (sits just above the bar top) */
    private val circleCY     get() = barTop - circleR * 0.10f
    /** How wide the Bezier arch spans around the circle */
    private val archSpan     get() = circleR * 2.7f
    /** How deep the arch dips below barTop */
    private val archDepth    get() = circleR * 0.68f
    /** Icon pixel size for the active (circle) icon */
    private val iconActive   get() = (circleR * 0.68f).toInt()
    /** Icon pixel size for inactive icons */
    private val iconInactive get() = (circleR * 0.80f).toInt()

    private var anim: ValueAnimator? = null
    var onItemSelected: ((Int) -> Unit)? = null

    init { setLayerType(LAYER_TYPE_SOFTWARE, null) }  // needed for BlurMaskFilter

    // ── Public API ────────────────────────────────────────────────────────────
    fun setItems(newItems: List<NavItem>) {
        items.clear()
        items.addAll(newItems)
        preRenderIcons()
        invalidate()
    }

    private fun preRenderIcons() {
        val dp = resources.displayMetrics.density
        val px = (56 * dp).toInt()
        items.forEach { item ->
            val d = try {
                ContextCompat.getDrawable(context, item.iconRes)
            } catch (e: Exception) { null } ?: return@forEach
            val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
            d.setBounds(0, 0, px, px)
            d.draw(Canvas(bmp))
            item.bmp = bmp
        }
    }

    fun select(index: Int, animate: Boolean = true) {
        val target = index.toFloat()
        if (animate && index != selectedIndex) {
            anim?.cancel()
            anim = ValueAnimator.ofFloat(animPos, target).apply {
                duration = 340L
                interpolator = DecelerateInterpolator(1.8f)
                addUpdateListener { animPos = animatedValue as Float; invalidate() }
                start()
            }
        } else if (!animate) {
            animPos = target
            invalidate()
        }
        selectedIndex = index
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_UP && items.isNotEmpty()) {
            val idx = ((event.x / width) * items.size).toInt().coerceIn(0, items.size - 1)
            if (idx != selectedIndex) { select(idx); onItemSelected?.invoke(idx) }
        }
        return true
    }

    private fun lerp(start: Float, stop: Float, fraction: Float): Float {
        return start + (stop - start) * fraction
    }

    // ── Drawing ───────────────────────────────────────────────────────────────
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (items.isEmpty()) return

        val w  = width.toFloat()
        val h  = height.toFloat()
        val sw = w / items.size
        val cx = (animPos + 0.5f) * sw   // animated circle center X

        // ── Purple bar background with arch ───────────────────────────────────
        val al = (cx - archSpan / 2f).coerceAtLeast(0f)
        val ar = (cx + archSpan / 2f).coerceAtMost(w)
        val archBottom = barTop + archDepth

        bgPath.reset()
        bgPath.moveTo(0f, barTop)
        bgPath.lineTo(al, barTop)
        bgPath.cubicTo(
            al + archSpan * 0.22f, barTop,
            cx - circleR * 1.08f,  archBottom,
            cx,                    archBottom
        )
        bgPath.cubicTo(
            cx + circleR * 1.08f,  archBottom,
            ar - archSpan * 0.22f, barTop,
            ar, barTop
        )
        bgPath.lineTo(w, barTop)
        bgPath.lineTo(w, h)
        bgPath.lineTo(0f, h)
        bgPath.close()
        canvas.drawPath(bgPath, barPaint)

        // ── Circle shadow then circle ─────────────────────────────────────────
        canvas.drawCircle(cx, circleCY, circleR + 2f, circleShadowPaint)
        canvas.drawCircle(cx, circleCY, circleR, circlePaint)

        // ── Icons ─────────────────────────────────────────────────────────────
        items.forEachIndexed { i, item ->
            val bmp = item.bmp ?: return@forEachIndexed
            val itemCx = (i + 0.5f) * sw

            // Distance from animated position (0.0 to 1.0 means it's crossing this slot)
            val distance = Math.abs(animPos - i)
            // Progress: 1.0 = fully active/elevated, 0.0 = fully inactive/lowered
            // Use a slight curve for snappier pop effect
            val rawProgress = (1f - distance).coerceIn(0f, 1f)
            val p = rawProgress * rawProgress 

            // Adjust visual weight for Home icon (index 0) since it has more internal padding
            val scaleModifier = if (i == 0) 1.15f else 1.0f
            
            val sz = lerp(iconInactive.toFloat(), iconActive.toFloat(), p) * scaleModifier
            val barMid = barTop + archDepth + (h - barTop - archDepth) * 0.30f
            val cy = lerp(barMid, circleCY, p)
            
            val dst = RectF(itemCx - sz/2f, cy - sz/2f, itemCx + sz/2f, cy + sz/2f)

            // Cross-fade colors
            mutedPaint.alpha = ((1f - p) * 200).toInt().coerceIn(0, 255)
            selectedPaint.alpha = (p * 255).toInt().coerceIn(0, 255)

            if (mutedPaint.alpha > 0) {
                canvas.drawBitmap(bmp, null, dst, mutedPaint)
            }
            if (selectedPaint.alpha > 0) {
                canvas.drawBitmap(bmp, null, dst, selectedPaint)
            }
        }
    }
}
