package com.balencio.app.data.db

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.balencio.app.data.model.OrderFilter
import com.balencio.app.data.model.OrderStatus
import com.balencio.app.data.model.Reseller
import com.balencio.app.data.repository.OrderRepository
import com.balencio.app.ui.kit.Dates
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.GregorianCalendar

@RunWith(RobolectricTestRunner::class)
class OrderDaoTest {
    @get:Rule val instant = InstantTaskExecutorRule()
    private val db = testDb()
    private val repo = OrderRepository(db.orderDao())
    private val me = runBlocking { db.userDao().insert(user()) }
    private val hina = runBlocking {
        db.resellerDao().insert(Reseller(userId = me, name = "Hina", phoneNumber = "", accountNumber = "", address = ""))
    }

    private fun december(day: Int, hour: Int = 12, minute: Int = 0) =
        GregorianCalendar(2026, 11, day, hour, minute).timeInMillis

    @Before fun fill() = runBlocking {
        repo.save(ownOrder(me, "TRK-4821", date = december(27)))
        repo.save(resellerOrder(me, hina, "TRK-4815", date = december(26, 23, 30)))
        repo.save(ownOrder(me, "TRK-4806", status = OrderStatus.PAID, date = december(20)))
        val other = db.userDao().insert(user("03110000000", "other@mail.com"))
        repo.save(ownOrder(other, "TRK-9999", date = december(26)))
        Unit
    }

    @After fun close() = db.close()

    private fun found(filter: OrderFilter) = repo.observeRows(me, filter).watch().last().map { it.order.trackingId }

    @Test fun `no filter shows your parcels, newest first`() =
        assertEquals(listOf("TRK-4821", "TRK-4815", "TRK-4806"), found(OrderFilter()))

    @Test fun `each filter works alone`() {
        assertEquals(listOf("TRK-4806"), found(OrderFilter(status = OrderStatus.PAID)))
        assertEquals(listOf("TRK-4815"), found(OrderFilter(resellerId = hina)))
        assertEquals(listOf("TRK-4821"), found(OrderFilter(from = Dates.startOfDay(december(27)))))
        assertEquals(listOf("TRK-4815"), found(OrderFilter(search = "4815")))
        assertEquals(listOf("TRK-4815"), found(OrderFilter(search = "trk-4815")))
    }

    @Test fun `the last day is included until midnight`() = assertEquals(
        listOf("TRK-4815"),
        found(OrderFilter(from = Dates.startOfDay(december(26)), to = Dates.endOfDay(december(26))))
    )

    @Test fun `all filters work together`() {
        val all = OrderFilter(OrderStatus.RECEIVED, Dates.startOfDay(december(26)), Dates.endOfDay(december(26)), hina, "48")
        assertEquals(listOf("TRK-4815"), found(all))
        assertEquals(emptyList<String>(), found(all.copy(status = OrderStatus.PAID)))
    }

    @Test fun `search treats a percent sign as plain text`() {
        assertEquals(emptyList<String>(), found(OrderFilter(search = "%")))
        assertEquals(emptyList<String>(), found(OrderFilter(search = "_")))
    }

    @Test fun `rows name the reseller`() {
        val rows = repo.observeRows(me, OrderFilter()).watch().last()
        assertEquals(listOf(null, "Hina", null), rows.map { it.resellerName })
    }

    @Test fun `totals split by where the money is`() {
        val totals = db.orderDao().observeTotals(me).watch().last()
        assertEquals(2500.0, totals.collected, 0.0)
        assertEquals(7000.0, totals.toCome, 0.0)
        assertEquals(0.0, totals.returns, 0.0)
        assertEquals(9500.0, totals.kept, 0.0)
        assertEquals(listOf(1, 1, 0, 1, 3), with(totals) { listOf(dispatched, received, returned, paid, parcels) })
    }

    @Test fun `totals are zero with no parcels`() {
        val totals = db.orderDao().observeTotals(12345).watch().last()
        assertEquals(0.0, totals.kept, 0.0)
        assertEquals(0, totals.parcels)
    }
}
