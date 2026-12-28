package com.balencio.app.ui.kit

import android.content.Context
import android.os.Parcelable
import android.text.InputFilter
import android.text.InputType
import android.util.AttributeSet
import android.util.SparseArray
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import androidx.core.os.bundleOf
import androidx.core.widget.doAfterTextChanged
import com.balencio.app.R
import com.balencio.app.databinding.ViewFieldBinding
import com.google.android.material.textfield.TextInputLayout

/**
 * One form field: its name above, the box, and a mistake or a hint underneath.
 * A field of kind "pick" cannot be typed in; tapping it calls [onPick].
 */
open class FieldView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) :
    LinearLayout(context, attrs) {

    private val b = ViewFieldBinding.inflate(LayoutInflater.from(context), this)
    val input get() = b.input

    var text: String
        get() = b.input.text?.toString().orEmpty()
        set(value) {
            if (value == text) return
            b.input.setText(value)
            b.input.setSelection(b.input.text?.length ?: 0)
        }

    var error: CharSequence?
        get() = b.box.error
        set(value) { b.box.error = value; b.box.isErrorEnabled = value != null }

    /** A quiet line under the box. A mistake takes its place while there is one. */
    var note: CharSequence?
        get() = b.box.helperText
        set(value) { if (value?.toString() != note?.toString()) b.box.helperText = value }

    var label: CharSequence
        get() = b.label.text
        set(value) { b.label.text = value }

    /** The amount typed, or null when there is none. */
    val amount: Double? get() = Money.parse(text)

    init {
        orientation = VERTICAL
        // Every field has the same parts inside, so give each input its own id and save its text here.
        b.input.id = View.generateViewId()
        b.label.labelFor = b.input.id
        context.obtainStyledAttributes(attrs, R.styleable.FieldView).run {
            label = getString(R.styleable.FieldView_label).orEmpty()
            b.box.prefixText = getString(R.styleable.FieldView_prefix)?.plus("\u00A0")
            b.box.suffixText = getString(R.styleable.FieldView_suffix)
            getString(R.styleable.FieldView_help)?.let { b.box.helperText = it }
            applyKind(getInt(R.styleable.FieldView_kind, KIND_TEXT))
            recycle()
        }
        onChange { }
    }

    /** Called after every change. The old mistake is cleared, because it is being fixed. */
    fun onChange(action: (String) -> Unit) {
        b.input.doAfterTextChanged { if (error != null) error = null; action(it.toString()) }
    }

    fun onPick(action: () -> Unit) {
        b.input.setOnClickListener { action() }
        b.box.setEndIconOnClickListener { action() }
    }

    /** Shows the mistake and moves to the field. */
    fun fail(message: CharSequence) {
        error = message
        requestRectangleOnScreen(android.graphics.Rect(0, 0, width, height), false)
        if (b.input.isFocusable) b.input.requestFocus()
    }

    override fun setEnabled(enabled: Boolean) {
        super.setEnabled(enabled)
        b.box.isEnabled = enabled
    }

    private fun applyKind(kind: Int) {
        val typing = InputType.TYPE_CLASS_TEXT
        b.input.inputType = when (kind) {
            KIND_MONEY -> InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            KIND_PHONE -> InputType.TYPE_CLASS_PHONE
            KIND_EMAIL -> typing or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
            KIND_PASSWORD -> typing or InputType.TYPE_TEXT_VARIATION_PASSWORD
            KIND_NAME -> typing or InputType.TYPE_TEXT_FLAG_CAP_WORDS
            KIND_CODE -> typing or InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            KIND_PICK -> InputType.TYPE_NULL
            else -> typing or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        }
        b.input.filters = arrayOf(InputFilter.LengthFilter(if (kind == KIND_MONEY) 12 else 60))
        if (kind == KIND_PASSWORD) {
            b.box.endIconMode = TextInputLayout.END_ICON_PASSWORD_TOGGLE
        }
        if (kind == KIND_PICK) {
            b.input.isFocusable = false
            b.input.isCursorVisible = false
            b.box.endIconMode = TextInputLayout.END_ICON_CUSTOM
            b.box.setEndIconDrawable(R.drawable.ic_down)
        }
        // A password field changes the font, so set it last.
        b.input.setTextAppearance(R.style.Text_Input)
    }

    override fun dispatchSaveInstanceState(container: SparseArray<Parcelable>) = dispatchFreezeSelfOnly(container)
    override fun dispatchRestoreInstanceState(container: SparseArray<Parcelable>) = dispatchThawSelfOnly(container)

    override fun onSaveInstanceState(): Parcelable =
        bundleOf("super" to super.onSaveInstanceState(), "text" to text)

    @Suppress("DEPRECATION")
    override fun onRestoreInstanceState(state: Parcelable?) {
        val saved = state as? android.os.Bundle ?: return super.onRestoreInstanceState(state)
        super.onRestoreInstanceState(saved.getParcelable("super"))
        text = saved.getString("text").orEmpty()
    }

    private companion object {
        const val KIND_TEXT = 0
        const val KIND_MONEY = 1
        const val KIND_PHONE = 2
        const val KIND_EMAIL = 3
        const val KIND_PASSWORD = 4
        const val KIND_NAME = 5
        const val KIND_CODE = 6
        const val KIND_PICK = 7
    }
}
