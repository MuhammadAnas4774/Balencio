package com.balencio.app.data.db

import androidx.lifecycle.LiveData
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.balencio.app.data.model.DispatchedByType
import com.balencio.app.data.model.Order
import com.balencio.app.data.model.OrderStatus
import com.balencio.app.data.model.User
import java.util.concurrent.Executors

/** Queries run at once, so a LiveData holds its new value as soon as a write returns. */
fun testDb(): BalencioDatabase = Room
    .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), BalencioDatabase::class.java)
    .allowMainThreadQueries()
    .setQueryExecutor { it.run() }
    .setTransactionExecutor(Executors.newSingleThreadExecutor())
    .build()

/** Keeps watching, so the list shows every value that arrived. */
fun <T> LiveData<T>.watch(): List<T> = mutableListOf<T>().also { seen -> observeForever { seen.add(it) } }

fun user(phone: String = "03001234567", email: String = "sana@mail.com") =
    User(fullName = "Sana", phoneNumber = phone, email = email, passwordHash = "x")

fun ownOrder(
    userId: Long, tracking: String = "TRK-4821", price: Double = 3000.0, kg: Double = 2.5,
    status: OrderStatus = OrderStatus.DISPATCHED, date: Long = System.currentTimeMillis(), courier: String? = "TCS"
) = Order(userId = userId, trackingId = tracking, weightKg = kg, parcelAmount = price, status = status, orderDate = date, courier = courier)

fun resellerOrder(
    userId: Long, resellerId: Long, tracking: String = "TRK-4815",
    status: OrderStatus = OrderStatus.RECEIVED, date: Long = System.currentTimeMillis(), courier: String? = "Leopards"
) = Order(
    userId = userId, trackingId = tracking, weightKg = 1.0, parcelAmount = 6000.0, status = status, orderDate = date,
    dispatchedByType = DispatchedByType.RESELLER, resellerId = resellerId, realAmount = 4500.0, courier = courier
)
