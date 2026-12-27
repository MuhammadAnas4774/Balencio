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

    @Update
    suspend fun update(payout: ResellerPayout)

    @Delete
    suspend fun delete(payout: ResellerPayout)

    @Query("SELECT * FROM reseller_payouts WHERE id = :id")
    suspend fun findById(id: Long): ResellerPayout?

    @Query("SELECT p.* FROM reseller_payouts p JOIN resellers r ON r.id = p.resellerId WHERE r.userId = :userId")
    fun observeForUser(userId: Long): LiveData<List<ResellerPayout>>
}
