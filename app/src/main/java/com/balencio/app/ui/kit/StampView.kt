package com.balencio.app.ui.kit

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.util.AttributeSet
import android.view.HapticFeedbackConstants
import androidx.appcompat.widget.AppCompatTextView
import androidx.core.content.ContextCompat
import com.balencio.app.R
import com.balencio.app.data.model.OrderStatus

/** A parcel's status, like a rubber stamp. Always the word, never colour alone. */
class StampView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) :
    AppCompatTextView(context, attrs) {

    private val large = context.obtainStyledAttributes(attrs, R.styleable.StampView).run {
        getBoolean(R.styleable.StampView_large, false).also { recycle() }
    }
    private val face = GradientDrawable().apply {
        cornerRadius = dp(4f)
        setStroke(dp(if (large) 2.5f else 1.5f).toInt(), ContextCompat.getColor(context, R.color.purple_900))
    }

    init {
        setTextAppearance(if (large) R.style.Text_Stamp_Large else R.style.Text_Stamp)
        val side = dp(if (large) 16f else 8f).toInt()
        val top = dp(if (large) 10f else 5f).toInt()
        setPadding(side, top, side, top)
        includeFontPadding = false
        maxLines = 1
        rotation = -4f
        background = face
    }

    /** [press] stamps it down, for a change the person just made. */
    fun show(status: OrderStatus, press: Boolean = false) {
        setText(status.label)
        face.setColor(ContextCompat.getColor(context, status.tint))
        if (press) {
            performHapticFeedback(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM
                else HapticFeedbackConstants.VIRTUAL_KEY
            )
            Motion.press(this)
        }
    }

    private fun dp(value: Float) = value * resources.displayMetrics.density
}
