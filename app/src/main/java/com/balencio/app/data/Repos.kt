package com.balencio.app.data

import android.content.Context
import com.balencio.app.data.db.BalencioDatabase
import com.balencio.app.data.repository.AuthRepository
import com.balencio.app.data.repository.OrderRepository
import com.balencio.app.data.repository.ResellerRepository
import com.balencio.app.data.repository.SessionManager
import com.balencio.app.data.repository.ShopRepository

/** Everything a screen needs to reach the saved data, for whoever is logged in. */
class Repos(context: Context) {
    private val db = BalencioDatabase.getDatabase(context)
    val session = SessionManager(context)
    val userId: Long = session.getUserId()
    val users = db.userDao()
    val auth = AuthRepository(db.userDao())
    val orders = OrderRepository(db.orderDao())
    val shops = ShopRepository(db.shopDao(), db.purchaseDao(), db.shopPaymentDao())
    val resellers = ResellerRepository(db.resellerDao(), db.orderDao(), db.resellerPayoutDao())
}
