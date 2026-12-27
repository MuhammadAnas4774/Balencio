package com.balencio.app.data.repository

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.balencio.app.data.db.ownOrder
import com.balencio.app.data.db.resellerOrder
import com.balencio.app.data.db.testDb
import com.balencio.app.data.db.user
import com.balencio.app.data.model.DispatchedByType
import com.balencio.app.data.model.Order
import com.balencio.app.data.model.OrderStatus
import com.balencio.app.data.model.Reseller
import com.balencio.app.data.model.ReturnPayer
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class OrderRepositoryTest {
    @get:Rule val instant = InstantTaskExecutorRule()
    private val db = testDb()
    private val repo = OrderRepository(db.orderDao())
    private val me = runBlocking { db.userDao().insert(user()) }
    private val hina = runBlocking {
        db.resellerDao().insert(Reseller(userId = me, name = "Hina", phoneNumber = "", accountNumber = "", address = ""))
    }

    @After fun close() = db.close()

    private fun save(order: Order): Long = runBlocking { (repo.save(order) as SaveResult.Saved).id }
    private fun read(id: Long): Order = runBlocking { repo.find(id)!! }

    @Test fun `saving works out the stored amounts`() {
        val order = read(save(ownOrder(me, " TRK-4822 ")))
        assertEquals("TRK-4822", order.trackingId)
        assertEquals(380.0, order.deliveryCharge, 0.0)
        assertEquals(120.0, order.taxAmount, 0.0)
        assertEquals(2500.0, order.netAmount, 0.0)
    }

    @Test fun `editing keeps the same parcel and works the money out again`() {
        val id = save(ownOrder(me))
        assertEquals(id, save(read(id).copy(parcelAmount = 6000.0, weightKg = 1.0)))
        assertEquals(5480.0, read(id).netAmount, 0.0)
    }

    @Test fun `switching a parcel to yourself forgets the reseller`() {
        val id = save(resellerOrder(me, hina))
        save(read(id).copy(dispatchedByType = DispatchedByType.SELF))
        assertNull(read(id).resellerId)
        assertNull(read(id).realAmount)
        assertEquals(5480.0, read(id).netAmount, 0.0)
    }

    @Test fun `a tracking number can be used once`() = runBlocking {
        val id = save(ownOrder(me, "TRK-4815"))
        assertEquals(SaveResult.Duplicate(id), repo.save(ownOrder(me, "trk-4815 ")))
        assertTrue("editing itself", repo.save(read(id)) is SaveResult.Saved)
        val other = db.userDao().insert(user("03110000000", "other@mail.com"))
        assertTrue("another user", repo.save(ownOrder(other, "TRK-4815")) is SaveResult.Saved)
    }

    @Test fun `the reseller pays a return unless you say otherwise`() = runBlocking {
        val id = save(resellerOrder(me, hina))
        repo.markReturned(id, ReturnPayer.RESELLER, 280.0)
        assertEquals(OrderStatus.RETURN, read(id).status)
        assertEquals(0.0, read(id).netAmount, 0.0)
        assertEquals(0.0, read(id).taxAmount, 0.0)

        repo.markReturned(id, ReturnPayer.SELF, 1500.0)
        assertEquals(ReturnPayer.SELF, read(id).returnPaidBy)
        assertEquals(-1500.0, read(id).netAmount, 0.0)
    }

    @Test fun `undoing a return puts the money back`() = runBlocking {
        val id = save(resellerOrder(me, hina))
        repo.markReturned(id, ReturnPayer.SELF, 280.0)
        repo.setStatus(id, OrderStatus.RECEIVED)
        assertEquals(4500.0, read(id).netAmount, 0.0)
        assertEquals(240.0, read(id).taxAmount, 0.0)
        assertNull(read(id).returnPaidBy)
        assertNull(read(id).returnCharge)
    }

    @Test fun `editing a returned parcel keeps your choice`() = runBlocking {
        val id = save(resellerOrder(me, hina))
        repo.markReturned(id, ReturnPayer.SELF, 1500.0)
        save(read(id).copy(weightKg = 5.0))
        assertEquals(1500.0, read(id).returnCharge!!, 0.0)
        assertEquals(-1500.0, read(id).netAmount, 0.0)
    }

    @Test fun `your own parcel can only be charged to you`() = runBlocking {
        val id = save(ownOrder(me))
        repo.markReturned(id, ReturnPayer.RESELLER, 380.0)
        assertEquals(ReturnPayer.SELF, read(id).returnPaidBy)
        assertEquals(-380.0, read(id).netAmount, 0.0)
    }

    @Test fun `a return cannot cost less than nothing`() {
        val id = save(ownOrder(me))
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repo.markReturned(id, ReturnPayer.SELF, -1.0) }
        }
        assertEquals(OrderStatus.DISPATCHED, read(id).status)
    }

    @Test fun `delete can be undone exactly`() = runBlocking {
        val id = save(resellerOrder(me, hina))
        repo.markReturned(id, ReturnPayer.SELF, 1500.0)
        val before = read(id)
        repo.delete(before)
        assertNull(repo.find(id))
        repo.restore(before)
        assertEquals(before, read(id))
    }
}
