package com.balencio.app.ui.home

import android.os.Bundle
import android.view.View
import com.balencio.app.R
import com.balencio.app.databinding.SheetAddBinding
import com.balencio.app.ui.common.PaySheet
import com.balencio.app.ui.kit.Sheet
import com.balencio.app.ui.kit.open

/** What the + button offers. */
class AddSheet : Sheet<SheetAddBinding>(SheetAddBinding::inflate) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        fun go(row: View, screen: Int, args: Bundle? = null) =
            row.setOnClickListener { open(screen, args, instead = true) }

        b.close.setOnClickListener { dismiss() }
        go(b.parcel, R.id.orderFormFragment)
        go(b.stock, R.id.purchaseFormFragment)
        go(b.payShop, R.id.paySheet, PaySheet.args(PayeeKind.SHOP))
        go(b.payReseller, R.id.paySheet, PaySheet.args(PayeeKind.RESELLER))
        go(b.shop, R.id.shopFormFragment)
        go(b.reseller, R.id.resellerFormFragment)
    }
}
