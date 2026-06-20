package com.balencio.app.data.db

import androidx.lifecycle.LiveData
import androidx.room.*
import com.balencio.app.data.model.Order
import com.balencio.app.data.model.OrderStatus

@Dao
interface OrderDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(order: Order): Long

    @Update
    suspend fun update(order: Order)

    @Delete
    suspend fun delete(order: Order)

    @Query("SELECT * FROM orders WHERE userId = :userId ORDER BY orderDate DESC")
    fun getOrdersForUser(userId: Long): LiveData<List<Order>>

    @Query("SELECT * FROM orders WHERE id = :id LIMIT 1")
    fun getOrderById(id: Long): LiveData<Order>

    @Query("SELECT * FROM orders WHERE id = :id LIMIT 1")
    suspend fun getOrderByIdSync(id: Long): Order?

    // Filtered queries
    @Query("""
        SELECT * FROM orders WHERE userId = :userId
        AND (:status IS NULL OR status = :status)
        AND (:fromDate IS NULL OR orderDate >= :fromDate)
        AND (:toDate IS NULL OR orderDate <= :toDate)
        AND (:resellerId IS NULL OR resellerId = :resellerId)
        ORDER BY orderDate DESC
    """)
    fun getFilteredOrders(
        userId: Long,
        status: String? = null,
        fromDate: Long? = null,
        toDate: Long? = null,
        resellerId: Long? = null
    ): LiveData<List<Order>>

    // Dashboard aggregations
    @Query("SELECT COALESCE(SUM(netAmount), 0) FROM orders WHERE userId = :userId AND status IN ('DISPATCHED','RECEIVED')")
    fun getExpectedReceivable(userId: Long): LiveData<Double>

    @Query("SELECT COALESCE(SUM(netAmount), 0) FROM orders WHERE userId = :userId AND status = 'PAID'")
    fun getAlreadyCollected(userId: Long): LiveData<Double>

    @Query("SELECT COUNT(*) FROM orders WHERE userId = :userId")
    fun getTotalParcels(userId: Long): LiveData<Int>

    @Query("SELECT COUNT(*) FROM orders WHERE userId = :userId AND status = :status")
    fun getParcelsByStatus(userId: Long, status: String): LiveData<Int>

    // Reseller orders (for profit calc)
    @Query("""
        SELECT * FROM orders
        WHERE resellerId = :resellerId AND dispatchedByType = 'RESELLER'
        ORDER BY orderDate DESC
    """)
    fun getOrdersForReseller(resellerId: Long): LiveData<List<Order>>

    @Query("""
        SELECT * FROM orders
        WHERE resellerId = :resellerId AND dispatchedByType = 'RESELLER'
        ORDER BY orderDate DESC
    """)
    suspend fun getOrdersForResellerSync(resellerId: Long): List<Order>
}
