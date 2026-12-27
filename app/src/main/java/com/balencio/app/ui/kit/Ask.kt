package com.balencio.app.ui.kit

import android.view.LayoutInflater
import android.widget.TextView
import androidx.annotation.StringRes
import androidx.fragment.app.Fragment
import com.balencio.app.R
import com.balencio.app.databinding.SheetMenuBinding
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/** Asks before deleting. [text] says what else goes with it. */
fun Fragment.askToDelete(title: CharSequence, text: CharSequence, delete: () -> Unit) {
    MaterialAlertDialogBuilder(requireContext())
        .setTitle(title)
        .setMessage(text)
        .setNegativeButton(R.string.keep, null)
        .setPositiveButton(R.string.delete) { _, _ -> delete() }
        .ask()
}

/** What the three dots offer for [title]. */
fun Fragment.showMenu(title: CharSequence, vararg items: Pair<Int, () -> Unit>) {
    val sheet = BottomSheetDialog(requireContext(), R.style.Sheet)
    val b = SheetMenuBinding.inflate(LayoutInflater.from(sheet.context))
    b.title.text = title
    b.close.setOnClickListener { sheet.dismiss() }
    for ((@StringRes label, action) in items) {
        (layoutInflater.inflate(R.layout.item_menu, b.items, false) as TextView).apply {
            setText(label)
            setOnClickListener { sheet.dismiss(); action() }
            b.items.addView(this)
        }
    }
    sheet.setContentView(b.root)
    sheet.behavior.skipCollapsed = true
    sheet.behavior.state = com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_EXPANDED
    sheet.window?.hideBars()
    sheet.show()
}
