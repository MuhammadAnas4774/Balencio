package com.balencio.app.ui.kit

import android.content.Context
import android.util.AttributeSet
import android.view.Gravity
import android.view.LayoutInflater
import android.widget.LinearLayout
import androidx.core.view.isVisible
import com.balencio.app.R
import com.balencio.app.databinding.ViewEmptyBinding

/** What an empty list shows: what belongs here, and the button to add it. */
class EmptyView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) :
    LinearLayout(context, attrs) {

    private val b = ViewEmptyBinding.inflate(LayoutInflater.from(context), this)

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        context.obtainStyledAttributes(attrs, R.styleable.EmptyView).run {
            show(
                getString(R.styleable.EmptyView_title).orEmpty(),
                getString(R.styleable.EmptyView_text).orEmpty(),
                getString(R.styleable.EmptyView_button)
            )
            recycle()
        }
    }

    fun show(title: CharSequence, text: CharSequence, button: CharSequence? = null, action: (() -> Unit)? = null) {
        b.title.text = title
        b.text.text = text
        b.button.text = button
        b.button.isVisible = !button.isNullOrEmpty()
        if (action != null) b.button.setOnClickListener { action() }
    }

    fun onButton(action: () -> Unit) = b.button.setOnClickListener { action() }
}
