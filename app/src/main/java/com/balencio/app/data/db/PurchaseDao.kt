package com.balencio.app.data.db

import androidx.lifecycle.LiveData
import androidx.room.*
import com.balencio.app.data.model.Purchase

@Dao
interface PurchaseDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(purchase: Purchase): Long

    @Delete
    suspend fun delete(purchase: Purchase)

    @Query("SELECT * FROM purchases WHERE shopId = :shopId ORDER BY dateCreated DESC")
    fun getPurchasesForShop(shopId: Long): LiveData<List<Purchase>>

    @Update
    suspend fun update(purchase: Purchase)

    @Query("SELECT * FROM purchases WHERE id = :id")
    suspend fun findById(id: Long): Purchase?

    /** Everything ever bought, paid for or not. */
    @Query("""
        SELECT COALESCE(SUM(p.totalAmount), 0)
        FROM purchases p JOIN shops s ON s.id = p.shopId
        WHERE s.userId = :userId
    """)
    fun observeTotalBought(userId: Long): LiveData<Double>

    @Query("SELECT p.* FROM purchases p JOIN shops s ON s.id = p.shopId WHERE s.userId = :userId")
    fun observeForUser(userId: Long): LiveData<List<Purchase>>
}
