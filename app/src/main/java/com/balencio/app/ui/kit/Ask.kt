package com.balencio.app.ui.kit

import android.view.View
import android.widget.PopupMenu
import androidx.annotation.StringRes
import androidx.fragment.app.Fragment
import com.balencio.app.R
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/** Asks before deleting. [text] says what else goes with it. */
fun Fragment.askToDelete(title: CharSequence, text: CharSequence, delete: () -> Unit) {
    MaterialAlertDialogBuilder(requireContext())
        .setTitle(title)
        .setMessage(text)
        .setNegativeButton(R.string.keep, null)
        .setPositiveButton(R.string.delete) { _, _ -> delete() }
        .show()
}

/** The menu behind the three dots. */
fun showMenu(anchor: View, vararg items: Pair<Int, () -> Unit>) {
    val menu = PopupMenu(anchor.context, anchor)
    items.forEachIndexed { i, (@StringRes label, _) -> menu.menu.add(0, i, i, label) }
    menu.setOnMenuItemClickListener { items[it.itemId].second(); true }
    menu.show()
}
