package com.balencio.app.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class OrderStatus { DISPATCHED, RECEIVED, RETURN, PAID }
enum class DispatchedByType { SELF, RESELLER }
enum class ReturnPayer { SELF, RESELLER }

@Entity(
    tableName = "orders",
    foreignKeys = [
        ForeignKey(entity = User::class, parentColumns = ["id"], childColumns = ["userId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = Reseller::class, parentColumns = ["id"], childColumns = ["resellerId"], onDelete = ForeignKey.SET_NULL)
    ],
    indices = [Index("userId"), Index("resellerId")]
)
data class Order(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val trackingId: String,
    val orderDate: Long = System.currentTimeMillis(),
    val weightKg: Double,
    val parcelAmount: Double,
    val dispatchedByType: DispatchedByType = DispatchedByType.SELF,
    val resellerId: Long? = null,
    // Only set when dispatchedByType == RESELLER
    val realAmount: Double? = null,
    // Derived & stored for fast queries
    val deliveryCharge: Double = 0.0,
    val taxAmount: Double = 0.0,
    val netAmount: Double = 0.0,
    val status: OrderStatus = OrderStatus.DISPATCHED,
    val isSettled: Boolean = false,
    // Only set while status == RETURN
    val returnPaidBy: ReturnPayer? = null,
    val returnCharge: Double? = null,
    // One of Courier's names, or one typed in. Null on parcels saved before couriers were asked for.
    val courier: String? = null
)
