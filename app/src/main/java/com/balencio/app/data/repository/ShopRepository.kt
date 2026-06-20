package com.balencio.app.data.repository

import androidx.lifecycle.LiveData
import com.balencio.app.data.db.*
import com.balencio.app.data.engine.CalcEngine
import com.balencio.app.data.model.*

class ShopRepository(
    private val shopDao: ShopDao,
    private val purchaseDao: PurchaseDao,
    private val shopPaymentDao: ShopPaymentDao
) {
    fun getShops(userId: Long): LiveData<List<Shop>> = shopDao.getShopsForUser(userId)
    fun getShop(shopId: Long): LiveData<Shop> = shopDao.getShopById(shopId)
    fun getPurchases(shopId: Long): LiveData<List<Purchase>> = purchaseDao.getPurchasesForShop(shopId)
    fun getPayments(shopId: Long): LiveData<List<ShopPayment>> = shopPaymentDao.getPaymentsForShop(shopId)
    fun getTotalPurchases(shopId: Long): LiveData<Double> = shopDao.getTotalPurchases(shopId)
    fun getTotalPayments(shopId: Long): LiveData<Double> = shopDao.getTotalPayments(shopId)
    fun getTotalPayableToShops(userId: Long): LiveData<Double> = shopDao.getTotalPayableToShops(userId)

    suspend fun addShop(shop: Shop): Long = shopDao.insert(shop)
    suspend fun deleteShop(shop: Shop) = shopDao.delete(shop)

    suspend fun addPurchase(purchase: Purchase) = purchaseDao.insert(purchase)
    suspend fun deletePurchase(purchase: Purchase) = purchaseDao.delete(purchase)

    suspend fun recordPayment(shopId: Long, amount: Double, datePaid: Long = System.currentTimeMillis()) {
        shopPaymentDao.insert(ShopPayment(shopId = shopId, amountPaid = amount, datePaid = datePaid))
    }

    suspend fun getShopBalance(shopId: Long): Double {
        val purchases = purchaseDao.getTotalAmountSync(shopId)
        val payments = shopPaymentDao.getTotalPaidSync(shopId)
        return CalcEngine.shopBalance(purchases, payments)
    }
}
