package com.balencio.app.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "shops",
    foreignKeys = [ForeignKey(
        entity = User::class,
        parentColumns = ["id"],
        childColumns = ["userId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("userId")]
)
data class Shop(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val shopName: String,
    val phoneNumber: String,
    val accountNumber: String
)
