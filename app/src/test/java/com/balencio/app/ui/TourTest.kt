package com.balencio.app.ui

import android.view.View
import com.balencio.app.R
import com.balencio.app.ScreenTest
import com.balencio.app.animationScale
import com.balencio.app.data.db.ownOrder
import com.balencio.app.data.model.OrderStatus
import org.junit.After
import org.junit.Test
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Walks through every page on phones that are hard to design for, checking that no words are cut off. */
class TourTest : ScreenTest() {

    @After fun backToNormal() { RuntimeEnvironment.setFontScale(1f); animationScale(1f) }

    private fun tour(name: String, still: Boolean = false) {
        val hina = reseller("Hina Fatima from Gulshan-e-Iqbal Karachi")
        shop("Rehman and Sons Wholesale Shoes Lahore 1", 9999999.0); shop("City Fabrics", 8200.0)
        parcel(ownOrder(me, "TRK-00000000000000000000004821", price = 12345678.0, status = OrderStatus.PAID))
        hinas(hina)
        start()
        if (still) animationScale(0f)
        fun see(page: String) { assertNothingDead(); picture("tour_${name}_$page") }
        see("home")
        tap(R.id.position); see("breakdown"); tap(R.id.close)
        tap(R.id.shops); see("to_pay"); back()
        tap(R.id.reports); see("reports"); back()
        tap(R.id.add); see("add"); tap(R.id.parcel); see("parcel_form"); back()
        tap(R.id.tabShops); see("shops")
        tap(list().first().findViewById<View>(R.id.slip)); see("shop")
        tap(R.id.other); see("purchase_form"); back()
        tap(R.id.pay); see("pay"); tap(R.id.close)
        tap(R.id.tabResellers); see("resellers")
        tap(list().first().findViewById<View>(R.id.slip)); see("reseller")
        tap(R.id.tabOrders); see("orders")
        tap(R.id.filter); see("filter"); tap(R.id.close)
        tap(list().first().findViewById<View>(R.id.slip)); see("order")
        tap(R.id.other); see("return")
    }

    @Config(qualifiers = "w320dp-h568dp-xhdpi")
    @Test fun `a small phone`() = tour("small")

    @Test fun `big text`() { RuntimeEnvironment.setFontScale(1.5f); tour("bigtext") }

    @Config(qualifiers = "w412dp-h915dp-xhdpi")
    @Test fun `a tall phone with animations off`() = tour("tall", still = true)

    @Config(qualifiers = "w844dp-h390dp-land-xhdpi")
    @Test fun `a phone on its side`() = tour("side")
}
