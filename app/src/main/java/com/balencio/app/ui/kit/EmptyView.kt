package com.balencio.app.ui.kit

import android.content.Context
import android.util.AttributeSet
import android.view.Gravity
import android.view.LayoutInflater
import android.widget.LinearLayout
import androidx.core.view.isVisible
import com.balencio.app.R
import com.balencio.app.databinding.ViewEmptyBinding
import com.balencio.app.ui.art.BalanceScene
import com.balencio.app.ui.art.DeliveryScene
import com.balencio.app.ui.art.ParcelScene
import com.balencio.app.ui.art.ShopScene

/** What an empty list shows: a small moving picture, what belongs here, and the button to add it. */
class EmptyView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) :
    LinearLayout(context, attrs) {

    private val b = ViewEmptyBinding.inflate(LayoutInflater.from(context), this)

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        context.obtainStyledAttributes(attrs, R.styleable.EmptyView).run {
            picture(Picture.values()[getInt(R.styleable.EmptyView_scene, 0)])
            show(
                getString(R.styleable.EmptyView_title).orEmpty(),
                getString(R.styleable.EmptyView_text).orEmpty(),
                getString(R.styleable.EmptyView_button)
            )
            recycle()
        }
    }

    enum class Picture { PARCEL, DELIVERY, SHOP, BALANCE }

    fun picture(picture: Picture) {
        val (view, width) = when (picture) {
            Picture.PARCEL -> ParcelScene(context) to 170
            Picture.DELIVERY -> DeliveryScene(context) to 250
            Picture.SHOP -> ShopScene(context) to 230
            Picture.BALANCE -> BalanceScene(context) to 230
        }
        b.scene.removeAllViews()
        b.scene.addView(view, (width * resources.displayMetrics.density).toInt(), LayoutParams.WRAP_CONTENT)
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
