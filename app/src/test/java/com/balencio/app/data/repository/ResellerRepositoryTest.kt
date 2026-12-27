package com.balencio.app.data.repository

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.balencio.app.data.db.resellerOrder
import com.balencio.app.data.db.testDb
import com.balencio.app.data.db.user
import com.balencio.app.data.db.watch
import com.balencio.app.data.model.OrderStatus
import com.balencio.app.data.model.Reseller
import com.balencio.app.data.model.ReturnPayer
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ResellerRepositoryTest {
    @get:Rule val instant = InstantTaskExecutorRule()
    private val db = testDb()
    private val orders = OrderRepository(db.orderDao())
    private val repo = ResellerRepository(db.resellerDao(), db.orderDao(), db.resellerPayoutDao())
    private val me = runBlocking { db.userDao().insert(user()) }

    @After fun close() = db.close()

    private fun add(name: String): Long = runBlocking {
        (repo.save(Reseller(userId = me, name = name, phoneNumber = "", accountNumber = "", address = "")) as SaveResult.Saved).id
    }
    private fun parcel(reseller: Long, tracking: String, status: OrderStatus) = runBlocking {
        (orders.save(resellerOrder(me, reseller, tracking, status)) as SaveResult.Saved).id
    }

    @Test fun `what you owe follows every change by itself`() = runBlocking {
        val hina = add("Hina")
        val seen = repo.observeBalances(me).watch()
        fun owed() = seen.last().single().owed

        val first = parcel(hina, "TRK-1", OrderStatus.DISPATCHED)
        assertEquals(0.0, owed(), 0.0)
        assertEquals(980.0, seen.last().single().onTheWay, 0.001)

        orders.setStatus(first, OrderStatus.RECEIVED)
        assertEquals(980.0, owed(), 0.001)

        repo.recordPayout(hina, 500.0)
        assertEquals(480.0, owed(), 0.001)

        val second = parcel(hina, "TRK-2", OrderStatus.RECEIVED)
        assertEquals(1460.0, owed(), 0.001)

        orders.markReturned(second, ReturnPayer.RESELLER, 280.0)
        assertEquals(200.0, owed(), 0.001)

        orders.markReturned(second, ReturnPayer.SELF, 280.0)
        assertEquals(480.0, owed(), 0.001)
        assertEquals(2, seen.last().single().parcels)
    }

    @Test fun `a reseller can end up owing you`() = runBlocking {
        val bilal = add("Bilal")
        orders.markReturned(parcel(bilal, "TRK-1", OrderStatus.DISPATCHED), ReturnPayer.RESELLER, 280.0)
        assertEquals(-280.0, repo.observeBalances(me).watch().last().single().owed, 0.0)
    }

    @Test fun `most owed comes first, then by name`() {
        add("zara"); add("Ali"); val hina = add("Hina")
        parcel(hina, "TRK-1", OrderStatus.PAID)
        assertEquals(listOf("Hina", "Ali", "zara"), repo.observeBalances(me).watch().last().map { it.reseller.name })
    }

    @Test fun `deleting a reseller keeps their parcels`() = runBlocking {
        val hina = add("Hina")
        val order = parcel(hina, "TRK-1", OrderStatus.RECEIVED)
        repo.deleteReseller(repo.find(hina)!!)
        assertNull(orders.find(order)!!.resellerId)
        assertEquals(4500.0, orders.find(order)!!.netAmount, 0.0)
        assertEquals(emptyList<Any>(), repo.observeBalances(me).watch().last())
    }
}
