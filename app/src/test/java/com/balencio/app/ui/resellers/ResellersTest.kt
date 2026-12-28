package com.balencio.app.ui.resellers

import android.view.View
import com.balencio.app.R
import com.balencio.app.ScreenTest
import com.balencio.app.data.model.OrderStatus
import com.balencio.app.data.db.ownOrder
import com.balencio.app.data.db.resellerOrder
import com.balencio.app.data.model.Purchase
import com.balencio.app.data.model.ReturnPayer
import com.balencio.app.ui.kit.FieldView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ResellersTest : ScreenTest() {

    private fun openTab() { start(); tap(R.id.tabResellers) }
    private fun openPerson(name: String) =
        tap(list().first { it.words(R.id.name) == name }.findViewById<View>(R.id.slip))

    @Test fun `balances are real, and a return changes them`() {
        val hina = reseller("Hina"); reseller("Bilal")
        hinas(hina, "TRK-1"); val second = hinas(hina, "TRK-2")
        openTab()
        assertEquals(listOf("Hina", "Bilal"), column(R.id.name))
        assertEquals(listOf("1,960", "0"), column(R.id.amount))
        now { repos.orders.markReturned(second, ReturnPayer.RESELLER, 280.0) }
        assertEquals(listOf("700", "0"), column(R.id.amount))
        picture("resellers")
    }

    @Test fun `a reseller who owes you is said in words`() {
        val back = hinas(reseller("Bilal"))
        now { repos.orders.markReturned(back, ReturnPayer.RESELLER, 280.0) }
        openTab()
        assertEquals(word(R.string.owes_you_short), list().single().words(R.id.sentence))
        openPerson("Bilal")
        assertEquals("Bilal owes you", text(R.id.owedLabel))
        assertEquals("280", text(R.id.owed))
    }

    @Test fun `every parcel shows its own status`() {
        val hina = reseller("Hina")
        OrderStatus.values().filter { it != OrderStatus.RETURN }.forEachIndexed { i, status ->
            parcel(resellerOrder(me, hina, "TRK-$i", status, december(20 - i)))
        }
        val back = parcel(resellerOrder(me, hina, "TRK-9", date = december(10)))
        now { repos.orders.markReturned(back, ReturnPayer.RESELLER, 280.0); repos.resellers.recordPayout(hina, 500.0, december(21)) }
        openTab(); openPerson("Hina")
        assertEquals(
            listOf("21 December", "Dispatched, 20 December", "Received, 19 December", "Paid, 18 December", "Return, 10 December"),
            column(R.id.date)
        )
        assertEquals("1,180", text(R.id.owed))
        assertTrue("Rs 980" in text(R.id.onTheWay))
        assertNothingDead()
        picture("reseller")
        tap(list()[1]); assertScreen("orderFragment")
    }

    @Test fun `a new parcel from their page is already theirs`() {
        reseller("Hina"); openTab(); openPerson("Hina"); tap(R.id.other)
        assertEquals("Hina", view<FieldView>(R.id.who).text)
        assertTrue(shows(R.id.resellerPart))
    }

    @Test fun `add, edit and delete a reseller`() {
        openTab(); tap(R.id.button); tap(R.id.save)
        assertEquals(word(R.string.type_reseller_name), mistake(R.id.name))
        type(R.id.name, "Hina"); picture("reseller_form"); tap(R.id.save)
        assertScreen("resellersFragment")
        openPerson("Hina"); menu(R.string.edit); type(R.id.name, "Hina K"); tap(R.id.save)
        assertEquals("Hina K", view<com.balencio.app.ui.kit.HeaderView>(R.id.header).title)
        val id = kotlinx.coroutines.runBlocking { db.resellerDao().getResellerByIdSync(1)!!.id }
        val order = hinas(id)
        com.balencio.app.settle()
        menu(R.string.delete)
        assertTrue(words().any { "1 parcel stays" in it && "Rs 980" in it })
        tapWords(word(R.string.delete))
        assertScreen("resellersFragment")
        tap(R.id.tabOrders)
        assertEquals("Leopards, sent by Deleted reseller", list().single().words(R.id.by))
        assertEquals(4500.0, order(order)!!.netAmount, 0.0)
    }

    @Test fun `reports add up, one month at a time`() {
        val hina = reseller("Hina"); val rehman = shop("Rehman Shoes")
        parcel(resellerOrder(me, hina, "TRK-1"))
        parcel(ownOrder(me, "TRK-2"))
        val back = parcel(ownOrder(me, "TRK-3")); val theirs = parcel(resellerOrder(me, hina, "TRK-4"))
        now {
            repos.orders.markReturned(back, ReturnPayer.SELF, 380.0)
            repos.orders.markReturned(theirs, ReturnPayer.RESELLER, 280.0)
            repos.shops.savePurchase(Purchase(shopId = rehman, productName = "Boots", quantity = 1, totalAmount = 900.0))
        }
        start(); tap(R.id.reports)
        assertEquals("6,620", text(R.id.kept))
        assertEquals("4", text(R.id.sent))
        assertEquals("2", text(R.id.cameBack))
        fun lines(id: Int) = view<android.view.ViewGroup>(id).let { box -> (0 until box.childCount).map { box.getChildAt(it).words(R.id.value) } }
        assertEquals(listOf("360", "660", "380", "900"), lines(R.id.lines))
        assertEquals(listOf("700"), lines(R.id.resellers))
        picture("reports")
        tap(R.id.earlier)
        assertTrue(shows(R.id.empty))
        picture("reports_empty")
        tap(R.id.later)
        assertEquals("6,620", text(R.id.kept))
    }
}
