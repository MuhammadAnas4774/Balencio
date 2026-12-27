package com.balencio.app.data.engine

import com.balencio.app.data.db.ownOrder
import com.balencio.app.data.db.resellerOrder
import com.balencio.app.data.model.Order
import com.balencio.app.data.model.OrderRow
import com.balencio.app.data.model.OrderStatus
import com.balencio.app.data.model.Purchase
import com.balencio.app.data.model.ReturnPayer
import com.balencio.app.ui.kit.Dates
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.GregorianCalendar

class MonthReportTest {
    private fun at(month: Int, day: Int, hour: Int = 12, minute: Int = 0) =
        GregorianCalendar(2026, month - 1, day, hour, minute).timeInMillis

    private fun report(vararg orders: Order, purchases: List<Purchase> = emptyList(), ago: Int = 0) =
        Dates.month(ago, now = at(12, 27)).let { m ->
            CalcEngine.monthReport(orders.map { OrderRow(it, it.resellerId?.let { id -> "R$id" }) }, purchases, m.from, m.to)
        }

    @Test fun `the last evening belongs to its month`() {
        val late = ownOrder(1, date = at(11, 30, 23, 59)); val early = ownOrder(1, date = at(12, 1, 0, 0))
        assertEquals(1, report(late, early).parcels)
        assertEquals(1, report(late, early, ago = 1).parcels)
        assertEquals(0, report(late, early, ago = 2).parcels)
    }

    @Test fun `a return is a loss only when you paid for it`() {
        val day = at(12, 5)
        val mine = ownOrder(1, date = day).copy(status = OrderStatus.RETURN, returnPaidBy = ReturnPayer.SELF, returnCharge = 380.0)
        val theirs = resellerOrder(1, 7, date = day).copy(status = OrderStatus.RETURN, returnPaidBy = ReturnPayer.RESELLER, returnCharge = 280.0)
        val r = report(mine, theirs)
        assertEquals(380.0, r.lostOnReturns, 0.0)
        assertEquals(-380.0, r.kept, 0.0)
        assertEquals(2, r.returned)
        assertEquals(0.0, r.tax + r.delivery, 0.0)
        assertEquals(listOf("R7" to -280.0), r.byReseller)
    }

    @Test fun `resellers are listed by what they earned`() {
        val day = at(12, 5)
        val r = report(resellerOrder(1, 7, date = day), resellerOrder(1, 8, date = day), resellerOrder(1, 8, date = day))
        assertEquals(listOf("R8", "R7"), r.byReseller.map { it.first })
        assertEquals(2940.0, r.byReseller.sumOf { it.second }, 0.001)
        assertEquals(13500.0, r.kept, 0.0)
    }

    @Test fun `an empty month is all zeros`() {
        val r = report(purchases = listOf(Purchase(shopId = 1, productName = "x", quantity = 1, totalAmount = 5.0, dateCreated = at(11, 1))))
        assertEquals(0, r.parcels); assertEquals(0.0, r.kept + r.bought + r.lostOnReturns, 0.0)
    }

    @Test fun `months are named, across new year`() {
        assertEquals("December 2026", Dates.monthLabel(0, at(12, 27)))
        assertEquals("December 2025", Dates.monthLabel(12, at(12, 27)))
        assertEquals("February 2026", Dates.monthLabel(1, at(3, 31)))
    }
}
