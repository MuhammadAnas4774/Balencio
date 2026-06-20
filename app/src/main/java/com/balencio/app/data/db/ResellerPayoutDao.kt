package com.balencio.app.data.db

import androidx.lifecycle.LiveData
import androidx.room.*
import com.balencio.app.data.model.ResellerPayout

@Dao
interface ResellerPayoutDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(payout: ResellerPayout): Long

    @Query("SELECT * FROM reseller_payouts WHERE resellerId = :resellerId ORDER BY datePaid DESC")
    fun getPayoutsForReseller(resellerId: Long): LiveData<List<ResellerPayout>>

    @Query("SELECT COALESCE(SUM(amountPaid), 0) FROM reseller_payouts WHERE resellerId = :resellerId")
    suspend fun getTotalPayoutsSync(resellerId: Long): Double

    @Query("SELECT COALESCE(SUM(amountPaid), 0) FROM reseller_payouts WHERE resellerId = :resellerId")
    fun getTotalPayouts(resellerId: Long): LiveData<Double>
}
