package com.balencio.app.data.db

import androidx.lifecycle.LiveData
import androidx.room.*
import com.balencio.app.data.model.Reseller

@Dao
interface ResellerDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(reseller: Reseller): Long

    @Update
    suspend fun update(reseller: Reseller)

    @Delete
    suspend fun delete(reseller: Reseller)

    @Query("SELECT * FROM resellers WHERE userId = :userId ORDER BY name ASC")
    fun getResellersForUser(userId: Long): LiveData<List<Reseller>>

    @Query("SELECT * FROM resellers WHERE id = :id LIMIT 1")
    fun getResellerById(id: Long): LiveData<Reseller>

    @Query("SELECT * FROM resellers WHERE userId = :userId ORDER BY name ASC")
    suspend fun getResellersForUserSync(userId: Long): List<Reseller>

    @Query("SELECT * FROM resellers WHERE id = :id LIMIT 1")
    suspend fun getResellerByIdSync(id: Long): Reseller?
}
