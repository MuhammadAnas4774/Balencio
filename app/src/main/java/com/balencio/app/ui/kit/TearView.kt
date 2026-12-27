package com.balencio.app.ui.kit

import android.content.Context
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.balencio.app.R

/** The line where a slip tears: dashes, with a half circle cut out of each edge. */
class TearView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {

    private val density = resources.displayMetrics.density
    private val notch = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2 * density
        pathEffect = DashPathEffect(floatArrayOf(6 * density, 5 * density), 0f)
    }
    private val path = Path()

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        context.obtainStyledAttributes(attrs, R.styleable.TearView).run {
            notch.color = getColor(R.styleable.TearView_notchColor, ContextCompat.getColor(context, R.color.surface_50))
            line.color = getColor(R.styleable.TearView_lineColor, ContextCompat.getColor(context, R.color.ink_500))
            recycle()
        }
    }

    override fun onMeasure(widthSpec: Int, heightSpec: Int) =
        setMeasuredDimension(getDefaultSize(0, widthSpec), (20 * density).toInt())

    override fun onDraw(canvas: Canvas) {
        val middle = height / 2f
        canvas.drawCircle(0f, middle, middle, notch)
        canvas.drawCircle(width.toFloat(), middle, middle, notch)
        path.rewind()
        path.moveTo(24 * density, middle)
        path.lineTo(width - 24 * density, middle)
        canvas.drawPath(path, line)
    }
}
