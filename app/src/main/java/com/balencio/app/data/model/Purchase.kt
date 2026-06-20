package com.balencio.app.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "purchases",
    foreignKeys = [ForeignKey(
        entity = Shop::class,
        parentColumns = ["id"],
        childColumns = ["shopId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("shopId")]
)
data class Purchase(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val shopId: Long,
    val productName: String,
    val quantity: Int,
    val totalAmount: Double,
    val dateCreated: Long = System.currentTimeMillis()
)
