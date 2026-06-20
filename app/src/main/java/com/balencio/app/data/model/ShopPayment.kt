package com.balencio.app.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "shop_payments",
    foreignKeys = [ForeignKey(
        entity = Shop::class,
        parentColumns = ["id"],
        childColumns = ["shopId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("shopId")]
)
data class ShopPayment(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val shopId: Long,
    val amountPaid: Double,
    val datePaid: Long = System.currentTimeMillis()
)
