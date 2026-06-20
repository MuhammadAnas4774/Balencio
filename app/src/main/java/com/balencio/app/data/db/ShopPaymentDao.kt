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

    @Query("SELECT COALESCE(SUM(amountPaid), 0) FROM shop_payments WHERE shopId = :shopId")
    suspend fun getTotalPaidSync(shopId: Long): Double
}
