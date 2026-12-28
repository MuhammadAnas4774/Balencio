package com.balencio.app.ui.orders

import android.view.View
import com.balencio.app.R
import com.balencio.app.ScreenTest
import com.balencio.app.data.db.ownOrder
import com.balencio.app.data.model.OrderFilter
import com.balencio.app.data.db.watch
import com.balencio.app.settle
import com.balencio.app.ui.kit.DateFieldView
import com.balencio.app.ui.kit.Dates
import com.balencio.app.ui.kit.FieldView
import com.google.android.material.datepicker.MaterialDatePicker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ParcelFormTest : ScreenTest() {

    private fun openForm() { start(); tap(R.id.add); tap(R.id.parcel); assertScreen("orderFormFragment") }
    private fun fill(tracking: String = "TRK-4822", price: String = "3000", kg: String = "2.5") {
        type(R.id.tracking, tracking); type(R.id.price, price); type(R.id.weight, kg); tap(R.id.leopards)
    }
    private fun all() = repos.orders.observeRows(me, OrderFilter()).watch().also { settle() }.last().map { it.order }

    @Test fun `what you keep is worked out while typing`() {
        openForm()
        assertFalse(shows(R.id.resellerPart))
        fill()
        assertEquals("2,500", text(R.id.total))
        assertEquals("After Rs 120 tax and Rs 380 delivery", text(R.id.note))
        assertNothingDead()
        picture("parcel_form")
        tap(R.id.save)
        assertScreen("homeFragment")
        assertEquals(2500.0, all().single().netAmount, 0.0)
        assertEquals("Leopards", all().single().courier)
    }

    @Test fun `a reseller's parcel asks for your price and shows their profit`() {
        val hina = reseller("Hina")
        openForm(); tap(R.id.reseller)
        fill("TRK-4815", "6000", "1")
        tap(view<FieldView>(R.id.who).input); tap(list().single())
        type(R.id.yours, "4500")
        assertEquals("4,500", text(R.id.total))
        assertEquals("Hina gets Rs 980 after tax and delivery", text(R.id.note))
        picture("parcel_form_reseller")
        type(R.id.yours, "5900")
        assertEquals("Hina loses Rs 420 on this parcel", text(R.id.note))
        tap(R.id.save)
        assertEquals("a loss is shown, not blocked", hina, all().single().resellerId)
        assertEquals(5900.0, all().single().netAmount, 0.0)
    }

    @Test fun `each thing missing is named`() {
        openForm(); tap(R.id.reseller); tap(R.id.save)
        assertEquals(word(R.string.type_tracking), mistake(R.id.tracking))
        assertEquals(word(R.string.type_price), mistake(R.id.price))
        assertEquals(word(R.string.type_weight), mistake(R.id.weight))
        assertTrue(shows(R.id.courierError))
        assertEquals(word(R.string.choose_reseller), mistake(R.id.who))
        assertEquals(word(R.string.type_your_price), mistake(R.id.yours))
        picture("parcel_form_mistakes")
        assertTrue(all().isEmpty())
        tap(R.id.tcs)
        assertFalse("it goes once one is chosen", shows(R.id.courierError))
    }

    // ── Courier ──

    @Test fun `nothing is saved without a courier`() {
        openForm()
        type(R.id.tracking, "TRK-1"); type(R.id.price, "3000"); type(R.id.weight, "1"); tap(R.id.save)
        assertTrue(shows(R.id.courierError))
        assertScreen("orderFormFragment")
        tap(R.id.postex); tap(R.id.save)
        assertEquals("PostEx", all().single().courier)
    }

    @Test fun `any other courier can be typed in`() {
        openForm(); fill()
        assertFalse(shows(R.id.courierName))
        tap(R.id.otherCourier)
        assertTrue(shows(R.id.courierName))
        type(R.id.courierName, " BlueEx ")
        picture("parcel_form_other_courier")
        turn()
        assertEquals("BlueEx", view<FieldView>(R.id.courierName).text.trim())
        tap(R.id.save)
        assertEquals("BlueEx", all().single().courier)
    }

    @Test fun `other without a name, or with a name the app knows`() {
        openForm(); fill("TRK-1"); tap(R.id.otherCourier); tap(R.id.save)
        tap(R.id.add); tap(R.id.parcel); fill("TRK-2"); tap(R.id.otherCourier); type(R.id.courierName, "tcs"); tap(R.id.save)
        assertEquals(setOf("TRK-1" to "Other", "TRK-2" to "TCS"), all().map { it.trackingId to it.courier }.toSet())
    }

    @Test fun `editing shows the saved courier, and an old parcel needs none`() {
        parcel(ownOrder(me, "TRK-1", courier = "BlueEx")); parcel(ownOrder(me, "TRK-2", courier = null))
        fun edit(tracking: String) {
            tap(list().single { it.words(R.id.tracking) == tracking }.findViewById<View>(R.id.slip)); menu(R.string.edit)
        }
        start(); tap(R.id.tabOrders); edit("TRK-1")
        assertEquals("BlueEx", view<FieldView>(R.id.courierName).text)
        tap(R.id.mnp); tap(R.id.save)
        assertEquals("M&P", text(R.id.courier))
        back(); edit("TRK-2"); type(R.id.price, "6000"); tap(R.id.save)
        assertScreen("orderFragment")
        assertFalse("nothing is said about a courier nobody knows", shows(R.id.courierPart))
        assertEquals(mapOf("TRK-1" to "M&P", "TRK-2" to null), all().associate { it.trackingId to it.courier })
    }

    @Test fun `a used tracking number is refused, with a way to see that parcel`() {
        parcel(ownOrder(me, "TRK-4815"))
        openForm(); fill("trk-4815"); tap(R.id.save)
        assertScreen("orderFormFragment")
        assertEquals(word(R.string.tracking_used), mistake(R.id.tracking))
        assertEquals(1, all().size)
        tap(R.id.openDuplicate)
        assertScreen("orderFragment")
        back()
        assertEquals("what was typed is still there", "trk-4815", view<FieldView>(R.id.tracking).text)
        type(R.id.tracking, "TRK-4822"); tap(R.id.save)
        assertEquals(2, all().size)
    }

    @Test fun `tapping save twice saves one parcel`() {
        openForm(); fill()
        val save = view<View>(R.id.save)
        save.performClick(); save.performClick(); settle(); save.performClick(); settle()
        assertEquals(1, all().size)
    }

    @Test fun `turning the phone keeps everything typed`() {
        reseller("Hina")
        openForm(); tap(R.id.reseller); fill()
        tap(view<FieldView>(R.id.who).input); tap(list().single())
        type(R.id.yours, "2000"); tap(R.id.mnp)
        on { it.findViewById<DateFieldView>(R.id.date).date = december(20) }
        turn()
        assertEquals("TRK-4822", view<FieldView>(R.id.tracking).text)
        assertEquals("Hina", view<FieldView>(R.id.who).text)
        assertEquals("2000", view<FieldView>(R.id.yours).text)
        assertEquals(december(20), view<DateFieldView>(R.id.date).date)
        assertEquals("2,000", text(R.id.total))
        tap(R.id.save)
        assertEquals("M&P", all().single().courier)
        assertEquals("Hina", repos.orders.observeRows(me, OrderFilter()).watch().also { settle() }.last().single().resellerName)
    }

    @Test fun `the calendar opens on the chosen day`() {
        openForm()
        on { it.findViewById<DateFieldView>(R.id.date).date = december(20) }
        tap(view<FieldView>(R.id.date).input)
        val picker = on { it.supportFragmentManager.fragments.filterIsInstance<MaterialDatePicker<Long>>().single() }
        assertEquals(Dates.toPicker(december(20)), picker.selection)
        picture("calendar")
    }

    @Test fun `editing changes the same parcel`() {
        val id = parcel(ownOrder(me, "TRK-4821", date = december(20)))
        start(); tap(R.id.tabOrders); tap(list().single().findViewById<View>(R.id.slip))
        menu(R.string.edit)
        assertEquals("TRK-4821", view<FieldView>(R.id.tracking).text)
        assertEquals("2.5", view<FieldView>(R.id.weight).text)
        assertEquals(december(20), view<DateFieldView>(R.id.date).date)
        type(R.id.price, "6000"); type(R.id.weight, "1"); tap(R.id.save)
        assertScreen("orderFragment")
        assertEquals("Rs 5,480", text(R.id.total))
        assertEquals(id, all().single().id)
    }

    @Test fun `leaving with something typed asks first`() {
        openForm(); back()
        assertScreen("homeFragment")
        tap(R.id.add); tap(R.id.parcel); type(R.id.tracking, "TRK-1"); back()
        assertEquals(word(R.string.leave_title), words().first())
        tapWords(word(R.string.leave_stay))
        assertScreen("orderFormFragment")
        back(); tapWords(word(R.string.leave_go))
        assertScreen("homeFragment")
        assertTrue(all().isEmpty())
    }
}
