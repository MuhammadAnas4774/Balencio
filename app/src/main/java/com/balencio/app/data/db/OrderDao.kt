package com.balencio.app.data.db

import androidx.lifecycle.LiveData
import androidx.room.*
import com.balencio.app.data.model.Order
import com.balencio.app.data.model.OrderRow
import com.balencio.app.data.model.OrderTotals

@Dao
interface OrderDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(order: Order): Long

    @Update
    suspend fun update(order: Order)

    @Delete
    suspend fun delete(order: Order)

    @Query("SELECT * FROM orders WHERE id = :id LIMIT 1")
    suspend fun getOrderByIdSync(id: Long): Order?

    @Query("""
        SELECT o.*, r.name AS resellerName
        FROM orders o LEFT JOIN resellers r ON r.id = o.resellerId
        WHERE o.userId = :userId
        AND (:status IS NULL OR o.status = :status)
        AND (:from IS NULL OR o.orderDate >= :from)
        AND (:to IS NULL OR o.orderDate <= :to)
        AND (:resellerId IS NULL OR o.resellerId = :resellerId)
        AND (:search = '' OR instr(lower(o.trackingId), lower(:search)) > 0)
        ORDER BY o.orderDate DESC, o.id DESC
    """)
    fun observeRows(
        userId: Long, status: String?, from: Long?, to: Long?, resellerId: Long?, search: String
    ): LiveData<List<OrderRow>>

    @Query("""
        SELECT o.*, r.name AS resellerName
        FROM orders o LEFT JOIN resellers r ON r.id = o.resellerId
        WHERE o.id = :id
    """)
    fun observeRow(id: Long): LiveData<OrderRow?>

    /** netAmount is already a minus on a return you paid for, and 0 on one you did not. */
    @Query("""
        SELECT
            COALESCE(SUM(CASE WHEN status = 'PAID' THEN netAmount END), 0) AS collected,
            COALESCE(SUM(CASE WHEN status IN ('DISPATCHED', 'RECEIVED') THEN netAmount END), 0) AS toCome,
            COALESCE(SUM(CASE WHEN status = 'RETURN' THEN netAmount END), 0) AS returns,
            COALESCE(SUM(status = 'DISPATCHED'), 0) AS dispatched,
            COALESCE(SUM(status = 'RECEIVED'), 0) AS received,
            COALESCE(SUM(status = 'RETURN'), 0) AS returned,
            COALESCE(SUM(status = 'PAID'), 0) AS paid
        FROM orders WHERE userId = :userId
    """)
    fun observeTotals(userId: Long): LiveData<OrderTotals>

    @Query("SELECT * FROM orders WHERE userId = :userId AND dispatchedByType = 'RESELLER'")
    fun observeResellerOrders(userId: Long): LiveData<List<Order>>

    /** Another parcel with the same tracking number, whatever its capital letters. */
    @Query("""
        SELECT id FROM orders
        WHERE userId = :userId AND id != :exceptId AND lower(trim(trackingId)) = lower(trim(:trackingId))
        LIMIT 1
    """)
    suspend fun findSameTracking(userId: Long, trackingId: String, exceptId: Long): Long?

    // Reseller orders (for profit calc)
    @Query("""
        SELECT * FROM orders
        WHERE resellerId = :resellerId AND dispatchedByType = 'RESELLER'
        ORDER BY orderDate DESC
    """)
    fun getOrdersForReseller(resellerId: Long): LiveData<List<Order>>

}
