package com.balencio.app.ui.home

import com.balencio.app.R
import com.balencio.app.ScreenTest
import com.balencio.app.data.db.watch
import com.balencio.app.data.model.ReturnPayer
import com.balencio.app.settle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ToPayTest : ScreenTest() {

    private fun shopOwed(id: Long): Double {
        val seen = repos.shops.observeBalance(id).watch(); settle()
        return seen.last()!!.owed
    }

    @Test fun `biggest first, and whoever owes you is kept apart`() {
        shop("City Fabrics", 8200.0); shop("Rehman Shoes", 17500.0); shop("Noor Cosmetics")
        hinas(reseller("Hina"))
        val bilal = reseller("Bilal"); val back = hinas(bilal, "TRK-2")
        now { repos.orders.markReturned(back, ReturnPayer.RESELLER, 280.0) }
        start(); tap(R.id.shops)
        assertScreen("toPayFragment")
        assertEquals("Rs 26,680", text(R.id.total))
        assertEquals(listOf("Rehman Shoes", "City Fabrics", "Hina", "Bilal"), column(R.id.name))
        assertEquals(listOf("17,500", "8,200", "980", "280"), column(R.id.amount))
        val bilals = list().last()
        assertEquals(word(R.string.they_owe_you), bilals.words(R.id.heading))
        assertFalse(bilals.findViewById<android.view.View>(R.id.pay).isShown)
        assertNothingDead()
        picture("to_pay")
    }

    @Test fun `paying takes it off what is owed, and can be undone`() {
        val rehman = shop("Rehman Shoes", 17500.0)
        start(); tap(R.id.shops); tap(list().first().findViewById(R.id.pay))
        assertScreen("paySheet")
        assertEquals("Pay Rehman Shoes", text(R.id.title))
        tap(R.id.save)
        assertEquals(word(R.string.type_paid), mistake(R.id.amount))
        type(R.id.amount, "5,000")
        picture("pay_sheet")
        tap(R.id.save)
        assertScreen("toPayFragment")
        assertEquals(12500.0, shopOwed(rehman), 0.0)
        assertEquals("Rs 12,500", text(R.id.total))
        tapWords(word(R.string.undo))
        assertEquals(17500.0, shopOwed(rehman), 0.0)
    }

    @Test fun `pay all fills in the whole amount`() {
        val rehman = shop("Rehman Shoes", 17500.0)
        start(); tap(R.id.shops); tap(list().first().findViewById(R.id.pay))
        tap(R.id.all); tap(R.id.save)
        assertEquals(0.0, shopOwed(rehman), 0.0)
        assertTrue(shows(R.id.empty))
        picture("to_pay_none")
    }

    @Test fun `paying too much asks first, and going back saves nothing`() {
        val rehman = shop("Rehman Shoes", 17500.0)
        start(); tap(R.id.shops); tap(list().first().findViewById(R.id.pay))
        type(R.id.amount, "18000"); tap(R.id.save)
        assertTrue(words().any { "Rs 500" in it })
        picture("pay_too_much")
        tapWords(word(R.string.go_back))
        assertEquals(17500.0, shopOwed(rehman), 0.0)
        tap(R.id.save); tapWords(word(R.string.save_advance))
        assertEquals(-500.0, shopOwed(rehman), 0.0)
    }

    @Test fun `from plus, it asks who first`() {
        val rehman = shop("Rehman Shoes", 17500.0); shop("City Fabrics", 8200.0)
        start(); tap(R.id.add); tap(R.id.payShop)
        type(R.id.amount, "500"); tap(R.id.save)
        assertEquals(word(R.string.choose_first), mistake(R.id.who))
        tap(view<com.balencio.app.ui.kit.FieldView>(R.id.who).input)
        assertEquals(listOf("City Fabrics", "Rehman Shoes"), column(R.id.name))
        picture("choose_shop")
        tap(list().last())
        assertScreen("paySheet")
        assertEquals("Pay Rehman Shoes", text(R.id.title))
        assertEquals("500", view<com.balencio.app.ui.kit.FieldView>(R.id.amount).text)
        tap(R.id.save)
        assertEquals(17000.0, shopOwed(rehman), 0.0)
    }
}
