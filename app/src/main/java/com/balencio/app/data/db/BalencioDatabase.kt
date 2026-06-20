package com.balencio.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.balencio.app.data.model.*

@Database(
    entities = [
        User::class,
        Shop::class,
        Purchase::class,
        ShopPayment::class,
        Reseller::class,
        Order::class,
        ResellerPayout::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class BalencioDatabase : RoomDatabase() {

    abstract fun userDao(): UserDao
    abstract fun shopDao(): ShopDao
    abstract fun purchaseDao(): PurchaseDao
    abstract fun shopPaymentDao(): ShopPaymentDao
    abstract fun resellerDao(): ResellerDao
    abstract fun orderDao(): OrderDao
    abstract fun resellerPayoutDao(): ResellerPayoutDao

    companion object {
        @Volatile private var INSTANCE: BalencioDatabase? = null

        fun getDatabase(context: Context): BalencioDatabase {
            return INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(
                    context.applicationContext,
                    BalencioDatabase::class.java,
                    "balencio_database"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
