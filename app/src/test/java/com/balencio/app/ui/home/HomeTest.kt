package com.balencio.app.ui.home

import com.balencio.app.R
import com.balencio.app.ScreenTest
import com.balencio.app.data.db.ownOrder
import com.balencio.app.data.model.OrderStatus
import com.balencio.app.data.model.ReturnPayer
import com.balencio.app.ui.kit.FieldView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeTest : ScreenTest() {

    /** One parcel that keeps exactly [net]: 4% tax and 280 delivery are added on top. */
    private fun keeps(net: Double, tracking: String = "TRK-1") =
        parcel(ownOrder(me, tracking, price = (net + 280) / 0.96, kg = 1.0, status = OrderStatus.PAID))

    @Test fun `ahead is what parcels brought less what was bought`() {
        keeps(61360.0); shop("Rehman Shoes", 54700.0)
        start()
        assertEquals(word(R.string.ahead_by), text(R.id.positionLabel))
        assertEquals("6,660", text(R.id.positionAmount))
        assertEquals("61,360", text(R.id.fromParcels))
        assertEquals("54,700", text(R.id.bought))
    }

    @Test fun `paying a shop does not change the big number`() {
        keeps(15000.0); val rehman = shop("Rehman Shoes", 10000.0)
        start()
        assertEquals("5,000", text(R.id.positionAmount))
        assertEquals("10,000", text(R.id.shopsAmount))
        now { repos.shops.recordPayment(rehman, 10000.0) }
        assertEquals("5,000", text(R.id.positionAmount))
        assertEquals("0", text(R.id.shopsAmount))
        assertEquals(word(R.string.nothing_to_pay), text(R.id.shopsCount))
    }

    @Test fun `below zero reads behind, with no minus`() {
        keeps(5000.0); shop("Rehman Shoes", 9000.0)
        start()
        assertEquals(word(R.string.behind_by), text(R.id.positionLabel))
        assertEquals("4,000", text(R.id.positionAmount))
    }

    @Test fun `the full home screen`() {
        val hina = reseller("Hina"); val bilal = reseller("Bilal")
        shop("Rehman Shoes", 17500.0); shop("City Fabrics", 8200.0); shop("Noor Cosmetics")
        keeps(40000.0, "TRK-4806")
        parcel(ownOrder(me, "TRK-4821"))
        hinas(hina); hinas(bilal, "TRK-4820")
        val back = parcel(ownOrder(me, "TRK-4812", price = 4000.0, kg = 1.0))
        now { repos.orders.markReturned(back, ReturnPayer.SELF, 280.0) }
        start()
        assertEquals("25,700", text(R.id.shopsAmount))
        assertEquals(word(R.string.count_to_pay, 2), text(R.id.shopsCount))
        assertEquals("1,960", text(R.id.resellersAmount))
        assertNothingDead()
        picture("home")

        tap(R.id.position)
        assertEquals("40,000", text(R.id.collected))
        assertEquals("11,500", text(R.id.toCome))
        assertEquals("\u2212280", text(R.id.returns))
        assertEquals("\u221225,700", text(R.id.bought))
        assertEquals("Rs 25,520", text(R.id.total))
        picture("home_breakdown")
    }

    @Test fun `each parcel count opens that list`() {
        keeps(1000.0, "TRK-PAID"); parcel(ownOrder(me, "TRK-SENT"))
        start()
        tap(R.id.paid)
        assertScreen("ordersFragment")
        assertEquals(listOf("TRK-PAID"), column(R.id.tracking))
        tap(R.id.tabHome); tap(R.id.dispatched)
        assertEquals(listOf("TRK-SENT"), column(R.id.tracking))
    }

    @Test fun `a new account is shown where to start`() {
        start()
        assertTrue(shows(R.id.empty))
        assertFalse(shows(R.id.rest))
        picture("home_new")
        tap(R.id.button)
        assertScreen("addSheet")
        assertNothingDead()
        picture("add_sheet")
    }

    @Test fun `every choice behind plus opens its page`() {
        shop("Rehman Shoes", 500.0); reseller("Hina")
        start()
        val pages = mapOf(
            R.id.parcel to "orderFormFragment", R.id.stock to "purchaseFormFragment", R.id.payShop to "paySheet",
            R.id.payReseller to "paySheet", R.id.shop to "shopFormFragment", R.id.reseller to "resellerFormFragment"
        )
        for ((row, page) in pages) {
            tap(R.id.add); tap(row)
            assertScreen(page)
            if (page == "paySheet") tap(R.id.close) else back()
            assertScreen("homeFragment")
        }
    }

    @Test fun `the bottom bar goes everywhere and back home`() {
        shop("Rehman Shoes"); start()
        val tabs = mapOf(R.id.tabShops to "shopsFragment", R.id.tabOrders to "ordersFragment", R.id.tabResellers to "resellersFragment")
        for ((tab, page) in tabs) {
            tap(tab); assertScreen(page)
            tap(R.id.tabHome); assertScreen("homeFragment")
        }
        for ((tab, page) in tabs) { tap(tab); assertScreen(page) }
        back(); assertScreen("homeFragment")
        tap(R.id.account); assertScreen("accountFragment")
        assertNothingDead()
        picture("account")
        assertFalse(shows(R.id.bottomBar))
    }

    @Test fun `log out asks, then forgets who was logged in`() {
        start(); tap(R.id.account); tap(R.id.logout)
        tapWords(word(R.string.log_out))
        assertFalse(com.balencio.app.data.repository.SessionManager(app).isLoggedIn())
    }

    @Test fun `changing the password needs the one used now`() {
        val auth = repos.auth
        val id = kotlinx.coroutines.runBlocking {
            (auth.signup("Ali", "03219999999", "ali@mail.com", "secret1") as com.balencio.app.data.repository.AuthResult.Success).userId
        }
        com.balencio.app.data.repository.SessionManager(app).saveSession(id)
        me = id
        start(); tap(R.id.account); tap(R.id.password)
        type(R.id.current, "wrong12"); type(R.id.fresh, "fresh123")
        tap(R.id.save)
        com.balencio.app.waitFor("the mistake") { mistake(R.id.current) != null }
        picture("password")
        view<FieldView>(R.id.current).text = "secret1"
        tap(R.id.save)
        com.balencio.app.waitFor("the sheet to close") { screen() == "accountFragment" }
    }
}
