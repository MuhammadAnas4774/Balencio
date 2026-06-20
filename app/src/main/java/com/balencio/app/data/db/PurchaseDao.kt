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

    @Query("SELECT COALESCE(SUM(totalAmount), 0) FROM purchases WHERE shopId = :shopId")
    suspend fun getTotalAmountSync(shopId: Long): Double
}
