package com.balencio.app.data.db

import androidx.lifecycle.LiveData
import androidx.room.*
import com.balencio.app.data.model.Shop

@Dao
interface ShopDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(shop: Shop): Long

    @Update
    suspend fun update(shop: Shop)

    @Delete
    suspend fun delete(shop: Shop)

    @Query("SELECT * FROM shops WHERE userId = :userId ORDER BY shopName ASC")
    fun getShopsForUser(userId: Long): LiveData<List<Shop>>

    @Query("SELECT * FROM shops WHERE id = :shopId LIMIT 1")
    fun getShopById(shopId: Long): LiveData<Shop>

    @Query("SELECT * FROM shops WHERE userId = :userId ORDER BY shopName ASC")
    suspend fun getShopsForUserSync(userId: Long): List<Shop>

    // Total purchases amount for a shop
    @Query("SELECT COALESCE(SUM(totalAmount), 0) FROM purchases WHERE shopId = :shopId")
    fun getTotalPurchases(shopId: Long): LiveData<Double>

    // Total payments amount for a shop
    @Query("SELECT COALESCE(SUM(amountPaid), 0) FROM shop_payments WHERE shopId = :shopId")
    fun getTotalPayments(shopId: Long): LiveData<Double>

    // Balance = purchases - payments (for sorting)
    @Query("""
        SELECT COALESCE(SUM(p.totalAmount), 0) - COALESCE(SUM(sp.amountPaid), 0)
        FROM shops s
        LEFT JOIN purchases p ON p.shopId = s.id
        LEFT JOIN shop_payments sp ON sp.shopId = s.id
        WHERE s.id = :shopId
    """)
    suspend fun getShopBalanceSync(shopId: Long): Double

    @Query("""
        SELECT COALESCE(SUM(p.totalAmount), 0) - COALESCE(SUM(sp.amountPaid), 0)
        FROM shops s
        LEFT JOIN purchases p ON p.shopId = s.id
        LEFT JOIN shop_payments sp ON sp.shopId = s.id
        WHERE s.userId = :userId
    """)
    fun getTotalPayableToShops(userId: Long): LiveData<Double>
}
