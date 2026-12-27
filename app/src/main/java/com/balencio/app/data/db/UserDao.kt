package com.balencio.app.data.db

import androidx.lifecycle.LiveData
import androidx.room.*
import com.balencio.app.data.model.User

@Dao
interface UserDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(user: User): Long

    @Query("SELECT * FROM users WHERE lower(email) = :email LIMIT 1")
    suspend fun findByEmail(email: String): User?

    @Query("SELECT * FROM users WHERE phoneNumber IN (:phone, :international) LIMIT 1")
    suspend fun findByPhone(phone: String, international: String): User?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): User?

    @Query("SELECT * FROM users WHERE id = :id")
    fun observe(id: Long): LiveData<User?>

    @Query("UPDATE users SET passwordHash = :hash WHERE id = :id")
    suspend fun setPasswordHash(id: Long, hash: String)
}
