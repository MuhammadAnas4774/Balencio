package com.balencio.app.data.repository

import androidx.lifecycle.LiveData
import com.balencio.app.data.db.*
import com.balencio.app.data.model.*

class ShopRepository(
    private val shopDao: ShopDao,
    private val purchaseDao: PurchaseDao,
    private val shopPaymentDao: ShopPaymentDao
) {
    fun observeBalances(userId: Long): LiveData<List<ShopBalance>> = shopDao.observeBalances(userId)
    fun observeBalance(shopId: Long): LiveData<ShopBalance?> = shopDao.observeBalance(shopId)
    fun observeTotalBought(userId: Long): LiveData<Double> = purchaseDao.observeTotalBought(userId)
    fun observePurchases(userId: Long): LiveData<List<Purchase>> = purchaseDao.observeForUser(userId)
    fun getPurchases(shopId: Long): LiveData<List<Purchase>> = purchaseDao.getPurchasesForShop(shopId)
    fun getPayments(shopId: Long): LiveData<List<ShopPayment>> = shopPaymentDao.getPaymentsForShop(shopId)

    suspend fun find(shopId: Long): Shop? = shopDao.findById(shopId)

    /** [openingBalance] is what you already owed a new shop. It is ignored when changing a shop. */
    suspend fun save(shop: Shop, openingBalance: Double = 0.0): SaveResult {
        shopDao.findSameName(shop.userId, shop.shopName, shop.id)?.let { return SaveResult.Duplicate(it) }
        val clean = shop.copy(
            shopName = shop.shopName.trim(),
            phoneNumber = shop.phoneNumber.trim(),
            accountNumber = shop.accountNumber.trim()
        )
        if (shop.id == 0L) {
            return SaveResult.Saved(shopDao.insertWithOpeningBalance(clean, openingBalance, OPENING_BALANCE))
        }
        shopDao.update(clean)
        return SaveResult.Saved(shop.id)
    }

    suspend fun deleteShop(shop: Shop) = shopDao.delete(shop)

    suspend fun findPurchase(id: Long): Purchase? = purchaseDao.findById(id)

    suspend fun savePurchase(purchase: Purchase): SaveResult {
        if (purchase.id == 0L) return SaveResult.Saved(purchaseDao.insert(purchase))
        purchaseDao.update(purchase)
        return SaveResult.Saved(purchase.id)
    }

    suspend fun deletePurchase(purchase: Purchase) = purchaseDao.delete(purchase)
    suspend fun restorePurchase(purchase: Purchase) { purchaseDao.insert(purchase) }

    suspend fun recordPayment(shopId: Long, amount: Double, datePaid: Long = System.currentTimeMillis()): Long =
        shopPaymentDao.insert(ShopPayment(shopId = shopId, amountPaid = amount, datePaid = datePaid))

    suspend fun findPayment(id: Long): ShopPayment? = shopPaymentDao.findById(id)
    suspend fun updatePayment(payment: ShopPayment) = shopPaymentDao.update(payment)
    suspend fun deletePayment(payment: ShopPayment) = shopPaymentDao.delete(payment)
    suspend fun restorePayment(payment: ShopPayment) { shopPaymentDao.insert(payment) }

    companion object {
        const val OPENING_BALANCE = "Opening balance"
    }
}
