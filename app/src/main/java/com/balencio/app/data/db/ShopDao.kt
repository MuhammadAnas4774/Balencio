package com.balencio.app.data.db

import androidx.lifecycle.LiveData
import androidx.room.*
import com.balencio.app.data.model.Purchase
import com.balencio.app.data.model.Shop
import com.balencio.app.data.model.ShopBalance

@Dao
interface ShopDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(shop: Shop): Long

    @Update
    suspend fun update(shop: Shop)

    @Delete
    suspend fun delete(shop: Shop)

    // Purchases and payments are added up apart. Joining both tables at once
    // repeats every purchase once per payment.
    @Query("""
        SELECT s.*,
            (SELECT COALESCE(SUM(totalAmount), 0) FROM purchases WHERE shopId = s.id) AS bought,
            (SELECT COALESCE(SUM(amountPaid), 0) FROM shop_payments WHERE shopId = s.id) AS paid
        FROM shops s WHERE s.userId = :userId
        ORDER BY bought - paid DESC, s.shopName COLLATE NOCASE
    """)
    fun observeBalances(userId: Long): LiveData<List<ShopBalance>>

    @Query("""
        SELECT s.*,
            (SELECT COALESCE(SUM(totalAmount), 0) FROM purchases WHERE shopId = s.id) AS bought,
            (SELECT COALESCE(SUM(amountPaid), 0) FROM shop_payments WHERE shopId = s.id) AS paid
        FROM shops s WHERE s.id = :shopId
    """)
    fun observeBalance(shopId: Long): LiveData<ShopBalance?>

    @Query("SELECT * FROM shops WHERE id = :shopId")
    suspend fun findById(shopId: Long): Shop?

    @Query("""
        SELECT id FROM shops
        WHERE userId = :userId AND id != :exceptId AND lower(trim(shopName)) = lower(trim(:name))
        LIMIT 1
    """)
    suspend fun findSameName(userId: Long, name: String, exceptId: Long): Long?

    @Insert
    suspend fun insertPurchase(purchase: Purchase): Long

    /** Both are saved or neither is. */
    @Transaction
    suspend fun insertWithOpeningBalance(shop: Shop, openingBalance: Double, label: String): Long {
        val id = insert(shop)
        if (openingBalance > 0) {
            insertPurchase(Purchase(shopId = id, productName = label, quantity = 1, totalAmount = openingBalance))
        }
        return id
    }
}
