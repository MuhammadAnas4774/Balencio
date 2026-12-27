package com.balencio.app.ui.shops

import android.view.View
import com.balencio.app.R
import com.balencio.app.ScreenTest
import com.balencio.app.data.db.watch
import com.balencio.app.data.model.Purchase
import com.balencio.app.settle
import com.balencio.app.ui.kit.FieldView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShopsTest : ScreenTest() {

    /** The example from the app's own notes: 25,000 and 12,500 bought, 20,000 paid. */
    private fun rehman(): Long = shop("Rehman Shoes").also { id ->
        now {
            repos.shops.savePurchase(Purchase(shopId = id, productName = "Sneakers", quantity = 10, totalAmount = 25000.0, dateCreated = december(12)))
            repos.shops.savePurchase(Purchase(shopId = id, productName = "Sandals", quantity = 1, totalAmount = 12500.0, dateCreated = december(18)))
            repos.shops.recordPayment(id, 20000.0, december(20))
        }
    }
    private fun shops() = repos.shops.observeBalances(me).watch().also { settle() }.last()
    private fun openRehman() {
        start(); tap(R.id.tabShops)
        tap(list().first { it.words(R.id.name) == "Rehman Shoes" }.findViewById<View>(R.id.slip))
        assertScreen("shopFragment")
    }

    @Test fun `the same amount is owed everywhere`() {
        rehman(); shop("City Fabrics", 8200.0)
        start()
        assertEquals("25,700", text(R.id.shopsAmount))
        tap(R.id.tabShops)
        assertEquals("You owe Rs 25,700", text(R.id.summary))
        assertEquals(listOf("17,500", "8,200"), column(R.id.amount))
        assertNothingDead()
        picture("shops")
        tap(list().first().findViewById<View>(R.id.slip))
        assertEquals("17,500", text(R.id.owed))
        assertEquals("37,500", text(R.id.first))
        assertEquals("20,000", text(R.id.second))
        assertEquals(listOf(word(R.string.you_paid), "Sandals", "Sneakers, 10"), column(R.id.title))
        assertEquals(listOf("\u221220,000", "12,500", "25,000"), column(R.id.amount))
        assertNothingDead()
        picture("shop")
    }

    @Test fun `a new shop with what is already owed`() {
        start(); tap(R.id.tabShops)
        picture("shops_none")
        tap(R.id.button)
        tap(R.id.save)
        assertEquals(word(R.string.type_shop_name), mistake(R.id.name))
        type(R.id.name, "City Fabrics"); type(R.id.owed, "8,200")
        picture("shop_form")
        tap(R.id.save)
        assertScreen("shopsFragment")
        assertEquals(8200.0, shops().single().owed, 0.0)
    }

    @Test fun `two shops cannot share a name`() {
        shop("City Fabrics")
        start(); tap(R.id.tabShops); tap(on { it.findViewById<View>(R.id.main_nav).findViewById<View>(R.id.add) })
        type(R.id.name, "city fabrics"); tap(R.id.save)
        assertEquals(word(R.string.shop_name_used), mistake(R.id.name))
        assertEquals(1, shops().size)
    }

    @Test fun `edit a shop`() {
        rehman(); openRehman(); menu(R.string.edit)
        assertEquals("Rehman Shoes", view<FieldView>(R.id.name).text)
        assertFalse(shows(R.id.owed))
        type(R.id.name, "Rehman and Sons"); tap(R.id.save)
        assertEquals("Rehman and Sons", view<com.balencio.app.ui.kit.HeaderView>(R.id.header).title)
        assertEquals(17500.0, shops().single().owed, 0.0)
    }

    @Test fun `deleting a shop says what is lost and what is owed`() {
        rehman(); openRehman(); menu(R.string.delete)
        val question = words().first { "purchases" in it }
        assertTrue(question, "2 purchases" in question && "1 payment." in question && "Rs 17,500" in question)
        picture("delete_shop")
        tapWords(word(R.string.delete))
        assertScreen("shopsFragment")
        assertTrue(shops().isEmpty())
    }

    @Test fun `add, change and delete a purchase`() {
        rehman(); openRehman(); tap(R.id.other)
        assertEquals("Rehman Shoes", view<FieldView>(R.id.shop).text)
        tap(R.id.save)
        assertEquals(word(R.string.type_product), mistake(R.id.product))
        assertEquals(word(R.string.type_quantity), mistake(R.id.quantity))
        assertEquals(word(R.string.type_total), mistake(R.id.total))
        type(R.id.product, "Boots"); type(R.id.quantity, "2"); type(R.id.total, "4000")
        picture("purchase_form")
        tap(R.id.save)
        assertScreen("shopFragment")
        assertEquals("21,500", text(R.id.owed))

        tap(list().first { it.words(R.id.title) == "Boots, 2" })
        type(R.id.total, "5000"); tap(R.id.save)
        assertEquals("22,500", text(R.id.owed))

        tap(list().first { it.words(R.id.title) == "Boots, 2" })
        tap(R.id.delete); tapWords(word(R.string.delete))
        assertEquals("17,500", text(R.id.owed))
        assertTrue("the message leaves the bottom bar free", messageBottom() <= topOf(R.id.bottomBar))
        tapWords(word(R.string.undo))
        assertEquals("22,500", text(R.id.owed))
    }

    @Test fun `change and delete a payment`() {
        rehman(); openRehman()
        tap(list().first { it.words(R.id.title) == word(R.string.you_paid) })
        assertEquals("20000", view<FieldView>(R.id.amount).text)
        type(R.id.amount, "25000"); tap(R.id.save)
        assertEquals("12,500", text(R.id.owed))
        tap(list().first { it.words(R.id.title) == word(R.string.you_paid) })
        tap(R.id.delete)
        assertEquals("37,500", text(R.id.owed))
        tapWords(word(R.string.undo))
        assertEquals("12,500", text(R.id.owed))
    }

    @Test fun `leaving the list while it loads is safe`() {
        repeat(30) { shop("Shop $it", 100.0 * it) }
        start()
        view<View>(R.id.tabShops).performClick(); view<View>(R.id.tabOrders).performClick()
        view<View>(R.id.tabShops).performClick(); back()
        assertScreen("homeFragment")
    }

    private fun topOf(id: Int) = IntArray(2).also { at -> view<View>(id).getLocationInWindow(at) }[1]
    private fun messageBottom(): Int {
        val message = top().findViewById<View>(com.google.android.material.R.id.snackbar_text)
        return IntArray(2).also { message.getLocationInWindow(it) }[1] + message.height
    }
}
