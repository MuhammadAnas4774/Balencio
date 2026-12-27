package com.balencio.app.data.engine

import com.balencio.app.data.model.DispatchedByType
import com.balencio.app.data.model.Order
import com.balencio.app.data.model.OrderStatus
import com.balencio.app.data.model.ReturnPayer
import org.junit.Assert.assertEquals
import org.junit.Test

class CalcEngineTest {

    private fun own(price: Double, kg: Double, status: OrderStatus = OrderStatus.RECEIVED) = Order(
        userId = 1, trackingId = "TRK-1", weightKg = kg, parcelAmount = price, status = status
    )

    private fun hinas(status: OrderStatus = OrderStatus.RECEIVED) = Order(
        userId = 1, trackingId = "TRK-4815", weightKg = 1.0, parcelAmount = 6000.0,
        dispatchedByType = DispatchedByType.RESELLER, resellerId = 7, realAmount = 4500.0, status = status
    )

    private fun Order.returned(payer: ReturnPayer, amount: Double) =
        copy(status = OrderStatus.RETURN, returnPaidBy = payer, returnCharge = amount)

    private fun same(expected: Double, actual: Double) = assertEquals(expected, actual, 0.001)

    @Test fun `delivery steps up just above one and three kilos`() {
        same(280.0, CalcEngine.deliveryCharge(0.5))
        same(280.0, CalcEngine.deliveryCharge(1.0))
        same(380.0, CalcEngine.deliveryCharge(1.01))
        same(380.0, CalcEngine.deliveryCharge(3.0))
        same(480.0, CalcEngine.deliveryCharge(3.01))
    }

    @Test fun `your own parcel keeps the price less tax and delivery`() {
        same(2500.0, CalcEngine.yourNetAmount(own(3000.0, 2.5)))
        same(5480.0, CalcEngine.yourNetAmount(own(6000.0, 1.0)))
        same(0.0, CalcEngine.resellerNetProfitOnOrder(own(6000.0, 1.0)))
    }

    @Test fun `a reseller's parcel keeps your price in full and they get the rest`() {
        same(4500.0, CalcEngine.yourNetAmount(hinas()))
        same(980.0, CalcEngine.resellerNetProfitOnOrder(hinas()))
    }

    @Test fun `a return the reseller pays costs you nothing`() {
        val order = hinas().returned(ReturnPayer.RESELLER, 280.0)
        same(0.0, CalcEngine.yourNetAmount(order))
        same(-280.0, CalcEngine.resellerNetProfitOnOrder(order))
    }

    @Test fun `a return you pay costs the reseller nothing`() {
        val order = hinas().returned(ReturnPayer.SELF, 280.0)
        same(-280.0, CalcEngine.yourNetAmount(order))
        same(0.0, CalcEngine.resellerNetProfitOnOrder(order))
    }

    @Test fun `you can set the return amount yourself`() {
        val order = hinas().returned(ReturnPayer.SELF, 1500.0)
        same(-1500.0, CalcEngine.yourNetAmount(order))
        same(0.0, CalcEngine.resellerNetProfitOnOrder(order))
    }

    @Test fun `your own return never counts the parcel's price`() {
        same(-280.0, CalcEngine.yourNetAmount(own(6000.0, 1.0).returned(ReturnPayer.SELF, 280.0)))
        same(-280.0, CalcEngine.yourNetAmount(own(90000.0, 1.0).returned(ReturnPayer.SELF, 280.0)))
        same(0.0, CalcEngine.yourNetAmount(own(6000.0, 1.0).returned(ReturnPayer.SELF, 0.0)))
    }

    @Test fun `a return with nothing chosen yet uses the usual rule`() {
        same(-280.0, CalcEngine.yourNetAmount(own(6000.0, 1.0, OrderStatus.RETURN)))
        same(0.0, CalcEngine.yourNetAmount(hinas(OrderStatus.RETURN)))
        same(-280.0, CalcEngine.resellerNetProfitOnOrder(hinas(OrderStatus.RETURN)))
        assertEquals(ReturnPayer.SELF, CalcEngine.defaultReturnPayer(DispatchedByType.SELF))
        assertEquals(ReturnPayer.RESELLER, CalcEngine.defaultReturnPayer(DispatchedByType.RESELLER))
    }

    @Test fun `a returned parcel has no tax`() {
        same(240.0, CalcEngine.taxAmount(6000.0, OrderStatus.DISPATCHED))
        same(0.0, CalcEngine.taxAmount(6000.0, OrderStatus.RETURN))
    }

    @Test fun `a reseller has earned what was delivered, less returns they pay`() {
        val orders = listOf(
            hinas(OrderStatus.RECEIVED),
            hinas(OrderStatus.DISPATCHED),
            hinas().returned(ReturnPayer.RESELLER, 280.0),
            hinas().returned(ReturnPayer.SELF, 280.0)
        )
        same(700.0, CalcEngine.resellerEarned(orders))
        same(980.0, CalcEngine.resellerOnTheWay(orders))
        same(980.0, CalcEngine.resellerEarned(listOf(hinas(OrderStatus.PAID))))
    }

    @Test fun `ahead is what you keep less everything you bought`() {
        same(5000.0, CalcEngine.aheadBy(keptFromParcels = 15000.0, boughtFromShops = 10000.0))
        same(-4000.0, CalcEngine.aheadBy(keptFromParcels = 5000.0, boughtFromShops = 9000.0))
    }
}
