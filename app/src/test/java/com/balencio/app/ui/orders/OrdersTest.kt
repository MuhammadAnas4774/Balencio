package com.balencio.app.ui.orders

import android.os.Handler
import android.os.Looper
import android.view.View
import com.balencio.app.R
import com.balencio.app.ScreenTest
import com.balencio.app.data.db.ownOrder
import com.balencio.app.data.model.OrderStatus
import com.balencio.app.data.model.ReturnPayer
import com.balencio.app.settle
import com.balencio.app.ui.kit.FieldView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OrdersTest : ScreenTest() {

    private fun openOrders() { start(); tap(R.id.tabOrders) }
    private fun openOrder(tracking: String) {
        openOrders()
        tap(list().first { it.words(R.id.tracking) == tracking }.findViewById<View>(R.id.slip))
        assertScreen("orderFragment")
    }

    private fun aFew(): Long {
        val hina = reseller("Hina")
        parcel(ownOrder(me, "TRK-4821", date = december(27)))
        hinas(hina)
        parcel(ownOrder(me, "TRK-4806", price = 6000.0, kg = 1.0, status = OrderStatus.PAID, date = december(20)))
        val back = parcel(ownOrder(me, "TRK-4812", date = december(20)))
        now { repos.orders.markReturned(back, ReturnPayer.SELF, 380.0) }
        return hina
    }

    // ── The list ──

    @Test fun `the total is always the sum of the list shown`() {
        aFew(); openOrders()
        fun total() = list().sumOf { it.words(R.id.value).replace("\u2212", "-").replace(",", "").toInt() }
        fun shown() = text(R.id.summary).substringAfter("Rs ").substringBefore(" for").replace(",", "").toInt() *
            (if ("\u2212" in text(R.id.summary)) -1 else 1)
        for (chip in listOf(R.id.all, R.id.dispatched, R.id.received, R.id.returned, R.id.paid)) {
            tap(chip)
            assertEquals(total(), shown())
        }
        tap(R.id.all)
        assertEquals(4, list().size)
        assertEquals("a new choice starts from the newest parcel", 0, view<androidx.recyclerview.widget.RecyclerView>(R.id.list).computeVerticalScrollOffset())
        assertNothingDead()
        picture("orders")
    }

    @Test fun `changing filters quickly ends on the last one`() {
        aFew(); openOrders()
        listOf(R.id.dispatched, R.id.received, R.id.returned, R.id.paid).forEach { view<View>(it).performClick() }
        settle()
        assertEquals(listOf("TRK-4806"), column(R.id.tracking))
        // A change to a parcel outside the filter must not bring the old list back.
        now { repos.orders.save(ownOrder(me, "TRK-NEW")) }
        assertEquals(listOf("TRK-4806"), column(R.id.tracking))
    }

    @Test fun `search, and clearing it`() {
        aFew(); openOrders()
        tap(R.id.search)
        view<android.widget.EditText>(R.id.searchText).setText("4815"); settle()
        assertEquals(listOf("TRK-4815"), column(R.id.tracking))
        view<android.widget.EditText>(R.id.searchText).setText("nothing"); settle()
        assertTrue(shows(R.id.empty))
        picture("orders_no_match")
        tap(R.id.button)
        assertEquals(4, list().size)
        assertFalse(shows(R.id.searchBar))
    }

    @Test fun `filter by reseller, seen as a chip, and taken off again`() {
        aFew(); openOrders()
        tap(R.id.filter)
        picture("order_filter")
        tap(view<FieldView>(R.id.reseller).input)
        tap(list().single())
        tap(R.id.done)
        assertScreen("ordersFragment")
        assertEquals(listOf("TRK-4815"), column(R.id.tracking))
        assertEquals("Hina", text(R.id.reseller))
        picture("orders_filtered")
        turn()
        assertEquals("still filtered after turning", listOf("TRK-4815"), column(R.id.tracking))
        view<com.google.android.material.chip.Chip>(R.id.reseller).performCloseIconClick(); settle()
        assertEquals(4, list().size)
        assertFalse(shows(R.id.reseller))
    }

    @Test fun `days are named once, above their first parcel`() {
        parcel(ownOrder(me, "TRK-1", date = december(20, 9))); parcel(ownOrder(me, "TRK-2", date = december(20, 18)))
        parcel(ownOrder(me, "TRK-3", date = december(19)))
        openOrders()
        assertEquals(listOf("TRK-2", "TRK-1", "TRK-3"), column(R.id.tracking))
        assertEquals(listOf(true, false, true), list().map { it.findViewById<View>(R.id.day).isShown })
    }

    @Test fun `no parcels yet`() {
        openOrders()
        picture("orders_none")
        tap(R.id.button)
        assertScreen("orderFormFragment")
    }

    @Test fun `each parcel says its courier and who sent it`() {
        val hina = reseller("Hina")
        parcel(ownOrder(me, "TRK-1", date = december(27))); parcel(ownOrder(me, "TRK-2", date = december(26), courier = null))
        parcel(com.balencio.app.data.db.resellerOrder(me, hina, "TRK-3", date = december(25)))
        openOrders()
        assertEquals(listOf("TCS, sent by you", "Sent by you", "Leopards, sent by Hina"), column(R.id.by))
    }

    @Test fun `real tracking numbers stay on one line`() = longNumbers("tall")

    @org.robolectric.annotation.Config(qualifiers = "w360dp-h740dp-xhdpi")
    @Test fun `real tracking numbers stay on one line on a smaller phone`() = longNumbers("small")

    /** As long as each courier makes them: Leopards 11, TCS 12, PostEx 14, M&P 15. */
    private fun longNumbers(name: String) {
        val numbers = listOf("LE123456789" to "Leopards", "779412345678" to "TCS", "21040010001234" to "PostEx", "546912345678901" to "M&P")
        numbers.forEachIndexed { i, (number, courier) -> parcel(ownOrder(me, number, price = 16000.0, date = december(27 - i), courier = courier)) }
        openOrders()
        picture("orders_real_$name")
        fun lines(view: View) = view.findViewById<android.widget.TextView>(R.id.tracking).lineCount
        list().forEach { assertEquals(it.words(R.id.tracking), 1, lines(it)) }
        tap(list().last().findViewById<View>(R.id.slip))
        picture("order_real_$name")
        assertEquals("on its own page", 1, lines(top()))
    }

    // ── One parcel ──

    @Test fun `a reseller's parcel shows how the money splits`() {
        aFew(); openOrder("TRK-4815")
        assertEquals("Hina", text(R.id.sender))
        assertEquals("1 kg", text(R.id.weight))
        assertEquals("Leopards", text(R.id.courier))
        val lines = view<android.view.ViewGroup>(R.id.lines)
        assertEquals(
            listOf("Customer pays 6,000", "Tax, 4% \u2212240", "Delivery \u2212280", "Hina's profit \u2212980"),
            (0 until lines.childCount).map { lines.getChildAt(it) }.map { it.words(R.id.label) + " " + it.words(R.id.value) }
        )
        assertEquals("Rs 4,500", text(R.id.total))
        assertNothingDead()
        picture("order")
    }

    @Test fun `the main button is always the next step`() {
        val id = parcel(ownOrder(me, "TRK-4821")); openOrder("TRK-4821")
        assertEquals(word(R.string.mark_received), text(R.id.main))
        tap(R.id.main)
        assertEquals(OrderStatus.RECEIVED, order(id)!!.status)
        assertEquals("Received", text(R.id.stamp))
        assertEquals(word(R.string.mark_paid), text(R.id.main))
        tap(R.id.main)
        assertEquals(OrderStatus.PAID, order(id)!!.status)
        assertFalse(shows(R.id.main))
        picture("order_paid")
        tapWords(word(R.string.undo))
        assertEquals(OrderStatus.RECEIVED, order(id)!!.status)
    }

    @Test fun `Undo is not lost when the phone clears its memory at a bad moment`() {
        val id = parcel(ownOrder(me, "TRK-4821")); openOrder("TRK-4821")
        tap(R.id.main)
        // The second message waits a quarter of a second for the first to leave, with nothing on screen holding it.
        Handler(Looper.getMainLooper()).postDelayed({ repeat(3) { System.gc(); System.runFinalization() } }, 100)
        view<View>(R.id.main).performClick()
        settle()
        tapWords(word(R.string.undo))
        assertEquals(OrderStatus.RECEIVED, order(id)!!.status)
    }

    // ── Returns ──

    @Test fun `when a reseller's parcel comes back, they are charged unless changed`() {
        aFew(); openOrder("TRK-4815")
        val id = order4815()
        tap(R.id.other)
        assertScreen("returnSheet")
        assertTrue(view<android.widget.RadioButton>(R.id.theyPay).isChecked)
        assertTrue(view<android.widget.RadioButton>(R.id.theyPay).text.startsWith("Hina pays"))
        assertEquals("280", view<FieldView>(R.id.amount).text)
        assertEquals(word(R.string.return_result_them, "Rs 280", "Hina"), text(R.id.result))
        picture("return")

        tap(R.id.iPay); type(R.id.amount, "1500")
        assertEquals(word(R.string.return_result_you, "Rs 1,500", "Hina"), text(R.id.result))
        turn()
        assertTrue("the choice stays when the phone turns", view<android.widget.RadioButton>(R.id.iPay).isChecked)
        assertEquals("1500", view<FieldView>(R.id.amount).text)
        tap(R.id.save)
        assertScreen("orderFragment")
        assertEquals(-1500.0, order(id)!!.netAmount, 0.0)
        assertEquals(ReturnPayer.SELF, order(id)!!.returnPaidBy)
        assertEquals("Rs 1,500", text(R.id.total))
        assertEquals(word(R.string.you_lose), text(R.id.totalLabel))
        picture("order_returned")

        tap(R.id.main) // Change who pays
        assertTrue(view<android.widget.RadioButton>(R.id.iPay).isChecked)
        tap(R.id.theyPay); type(R.id.amount, "280"); tap(R.id.save)
        assertEquals(0.0, order(id)!!.netAmount, 0.0)
        assertEquals(ReturnPayer.RESELLER, order(id)!!.returnPaidBy)

        tap(R.id.other) // Undo return
        assertEquals(OrderStatus.DISPATCHED, order(id)!!.status)
        assertNull(order(id)!!.returnPaidBy)
    }

    private fun order4815(): Long = kotlinx.coroutines.runBlocking { db.orderDao().findSameTracking(me, "TRK-4815", 0)!! }

    @Test fun `your own parcel only asks how much`() {
        val id = parcel(ownOrder(me, "TRK-4821")); openOrder("TRK-4821")
        tap(R.id.other)
        assertFalse(shows(R.id.who))
        assertEquals("380", view<FieldView>(R.id.amount).text)
        type(R.id.amount, ""); tap(R.id.save)
        assertEquals(word(R.string.type_amount_or_zero), mistake(R.id.amount))
        picture("return_own")
        type(R.id.amount, "0"); tap(R.id.save)
        assertEquals(OrderStatus.RETURN, order(id)!!.status)
        assertEquals(0.0, order(id)!!.netAmount, 0.0)
    }

    // ── The menu ──

    @Test fun `delete asks first and can be undone`() {
        val id = parcel(ownOrder(me, "TRK-4821")); openOrder("TRK-4821")
        menu(R.string.delete); tapWords(word(R.string.keep))
        assertTrue(order(id) != null)
        menu(R.string.delete)
        picture("delete_parcel")
        tapWords(word(R.string.delete))
        assertNull(order(id))
        assertScreen("ordersFragment")
        tapWords(word(R.string.undo))
        assertEquals("TRK-4821", order(id)!!.trackingId)
    }

    @Test fun `any status can be chosen from the menu`() {
        val id = parcel(ownOrder(me, "TRK-4821", status = OrderStatus.PAID)); openOrder("TRK-4821")
        menu(R.string.change_status)
        val list = (org.robolectric.shadows.ShadowDialog.getLatestDialog() as androidx.appcompat.app.AlertDialog).listView
        list.performItemClick(list.getChildAt(0), 0, 0); settle()
        assertEquals(OrderStatus.DISPATCHED, order(id)!!.status)
    }
}
