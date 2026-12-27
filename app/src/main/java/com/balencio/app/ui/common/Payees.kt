package com.balencio.app.ui.common

import android.content.res.Resources
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import com.balencio.app.R
import com.balencio.app.ui.home.PayeeKind
import com.balencio.app.ui.kit.Money
import com.balencio.app.ui.kit.isOwed
import com.balencio.app.ui.kit.open

fun Fragment.openPayee(kind: PayeeKind, id: Long) = when (kind) {
    PayeeKind.SHOP -> open(R.id.shopFragment, bundleOf("shopId" to id))
    PayeeKind.RESELLER -> open(R.id.resellerFragment, bundleOf("resellerId" to id))
}

/** "You owe Rs 980", "Bilal owes you Rs 280" or "Nothing to pay". */
fun Resources.oweSentence(name: String, owed: Double): String = when {
    owed.isOwed -> getString(R.string.you_owe, Money.rs(owed))
    (-owed).isOwed -> getString(R.string.name_owes_you, name, Money.rs(-owed))
    else -> getString(R.string.nothing_to_pay)
}
