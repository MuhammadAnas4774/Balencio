package com.balencio.app.data.db

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.balencio.app.data.model.Purchase
import com.balencio.app.data.model.Shop
import com.balencio.app.data.model.ShopPayment
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ShopDaoTest {
    @get:Rule val instant = InstantTaskExecutorRule()
    private val db = testDb()
    private val me = runBlocking { db.userDao().insert(user()) }

    @After fun close() = db.close()

    private fun shop(name: String, userId: Long = me) = runBlocking {
        db.shopDao().insert(Shop(userId = userId, shopName = name, phoneNumber = "", accountNumber = ""))
    }
    private fun buy(shop: Long, amount: Double) = runBlocking {
        db.purchaseDao().insert(Purchase(shopId = shop, productName = "Sneakers", quantity = 5, totalAmount = amount))
    }
    private fun pay(shop: Long, amount: Double) = runBlocking {
        db.shopPaymentDao().insert(ShopPayment(shopId = shop, amountPaid = amount))
    }

    @Test fun `several purchases and payments are each counted once`() {
        val rehman = shop("Rehman Shoes")
        val seen = db.shopDao().observeBalance(rehman).watch()
        buy(rehman, 25000.0); buy(rehman, 12500.0); pay(rehman, 20000.0)
        assertEquals(17500.0, seen.last()!!.owed, 0.0)
        pay(rehman, 5000.0)
        assertEquals(12500.0, seen.last()!!.owed, 0.0)
        assertEquals(37500.0, seen.last()!!.bought, 0.0)
        assertEquals(25000.0, seen.last()!!.paid, 0.0)
    }

    @Test fun `most owed comes first, and a new shop owes nothing`() {
        shop("Noor Cosmetics")
        val city = shop("City Fabrics"); buy(city, 8200.0)
        val rehman = shop("Rehman Shoes"); buy(rehman, 17500.0)
        val list = db.shopDao().observeBalances(me).watch().last()
        assertEquals(listOf("Rehman Shoes", "City Fabrics", "Noor Cosmetics"), list.map { it.shop.shopName })
        assertEquals(0.0, list.last().owed, 0.0)
    }

    @Test fun `stock bought counts only your own shops`() {
        val other = runBlocking { db.userDao().insert(user("03110000000", "other@mail.com")) }
        buy(shop("Mine"), 54700.0); buy(shop("Theirs", other), 999.0)
        assertEquals(54700.0, db.purchaseDao().observeTotalBought(me).watch().last(), 0.0)
        assertEquals(1, db.shopDao().observeBalances(me).watch().last().size)
    }
}
