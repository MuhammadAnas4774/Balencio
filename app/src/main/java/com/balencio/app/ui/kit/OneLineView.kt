package com.balencio.app.ui.kit

import android.content.Context
import android.util.AttributeSet
import android.util.TypedValue.COMPLEX_UNIT_PX
import androidx.appcompat.widget.AppCompatTextView

/**
 * A tracking number on one line. A long one is written smaller to fit, down to about half the size.
 * Only then does it go on to a second line, since every digit has to be there.
 */
class OneLineView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : AppCompatTextView(context, attrs) {

    private val full = textSize

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val room = MeasureSpec.getSize(widthMeasureSpec) - compoundPaddingLeft - compoundPaddingRight
        val wide = paint.measureText(text.toString()) * full / textSize
        val size = if (room > 0 && wide > room) (full * room / wide * 0.98f).coerceAtLeast(full * LEAST) else full
        if (size != textSize) setTextSize(COMPLEX_UNIT_PX, size)
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }

    private companion object { const val LEAST = 0.55f }
}
