package com.balencio.app.data.db

import androidx.lifecycle.LiveData
import androidx.room.*
import com.balencio.app.data.model.ShopPayment

@Dao
interface ShopPaymentDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(payment: ShopPayment): Long

    @Query("SELECT * FROM shop_payments WHERE shopId = :shopId ORDER BY datePaid DESC")
    fun getPaymentsForShop(shopId: Long): LiveData<List<ShopPayment>>

    @Update
    suspend fun update(payment: ShopPayment)

    @Delete
    suspend fun delete(payment: ShopPayment)

    @Query("SELECT * FROM shop_payments WHERE id = :id")
    suspend fun findById(id: Long): ShopPayment?
}
