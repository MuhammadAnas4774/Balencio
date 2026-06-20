package com.balencio.app.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "reseller_payouts",
    foreignKeys = [ForeignKey(
        entity = Reseller::class,
        parentColumns = ["id"],
        childColumns = ["resellerId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("resellerId")]
)
data class ResellerPayout(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val resellerId: Long,
    val amountPaid: Double,
    val datePaid: Long = System.currentTimeMillis()
)
