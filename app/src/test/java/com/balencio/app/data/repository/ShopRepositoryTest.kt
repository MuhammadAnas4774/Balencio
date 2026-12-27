package com.balencio.app.data.repository

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.balencio.app.data.db.testDb
import com.balencio.app.data.db.user
import com.balencio.app.data.db.watch
import com.balencio.app.data.model.Shop
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ShopRepositoryTest {
    @get:Rule val instant = InstantTaskExecutorRule()
    private val db = testDb()
    private val repo = ShopRepository(db.shopDao(), db.purchaseDao(), db.shopPaymentDao())
    private val me = runBlocking { db.userDao().insert(user()) }

    @After fun close() = db.close()

    private fun shop(name: String) = Shop(userId = me, shopName = name, phoneNumber = "", accountNumber = "")

    @Test fun `what you already owed is saved with the shop`() = runBlocking {
        val id = (repo.save(shop(" City Fabrics "), openingBalance = 8200.0) as SaveResult.Saved).id
        val balance = repo.observeBalance(id).watch().last()!!
        assertEquals("City Fabrics", balance.shop.shopName)
        assertEquals(8200.0, balance.owed, 0.0)
    }

    @Test fun `a new shop can owe nothing`() = runBlocking {
        val id = (repo.save(shop("Noor")) as SaveResult.Saved).id
        assertEquals(0, db.purchaseDao().getPurchasesForShop(id).watch().last().size)
    }

    @Test fun `two shops cannot share a name`() = runBlocking {
        val id = (repo.save(shop("Rehman Shoes")) as SaveResult.Saved).id
        assertEquals(SaveResult.Duplicate(id), repo.save(shop("rehman shoes ")))
        assertTrue(repo.save(repo.find(id)!!.copy(phoneNumber = "0300")) is SaveResult.Saved)
        assertEquals("0300", repo.find(id)!!.phoneNumber)
    }

    @Test fun `editing a shop keeps its history`() = runBlocking {
        val id = (repo.save(shop("Rehman Shoes"), 17500.0) as SaveResult.Saved).id
        repo.save(repo.find(id)!!.copy(shopName = "Rehman and Sons"))
        assertEquals(17500.0, repo.observeBalance(id).watch().last()!!.owed, 0.0)
    }
}
