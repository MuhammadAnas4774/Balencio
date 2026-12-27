package com.balencio.app.ui.kit

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import androidx.activity.ComponentActivity
import androidx.core.view.ViewCompat
import androidx.core.view.isVisible
import com.balencio.app.R
import com.balencio.app.databinding.ViewHeaderBinding

/** The purple bar on inner screens: back, a title, and one optional button. */
class HeaderView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) :
    LinearLayout(context, attrs) {

    private val b = ViewHeaderBinding.inflate(LayoutInflater.from(context), this)

    var title: CharSequence
        get() = b.title.text
        set(value) { b.title.text = value }

    val action: View get() = b.action

    init {
        orientation = HORIZONTAL
        belowCamera()
        ViewCompat.setAccessibilityHeading(b.title, true)
        context.obtainStyledAttributes(attrs, R.styleable.HeaderView).run {
            title = getString(R.styleable.HeaderView_title).orEmpty()
            val icon = getResourceId(R.styleable.HeaderView_actionIcon, 0)
            b.action.isVisible = icon != 0
            if (icon != 0) b.action.setImageResource(icon)
            b.action.contentDescription = getString(R.styleable.HeaderView_actionLabel)
            recycle()
        }
        // Goes through the same path as the phone's back gesture, so a half-filled form can ask first.
        b.back.setOnClickListener { (context.activity() as? ComponentActivity)?.onBackPressedDispatcher?.onBackPressed() }
    }
}
