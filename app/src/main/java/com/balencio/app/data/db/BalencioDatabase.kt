package com.balencio.app.data.db

import android.content.Context
import androidx.annotation.VisibleForTesting
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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
    version = 3,
    exportSchema = true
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

        /** Lets a test use its own empty database. */
        @VisibleForTesting fun use(database: BalencioDatabase?) { INSTANCE = database }

        fun getDatabase(context: Context): BalencioDatabase {
            return INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(
                    context.applicationContext,
                    BalencioDatabase::class.java,
                    "balencio_database"
                ).addMigrations(*MIGRATIONS).build().also { INSTANCE = it }
            }
        }
    }
}

/** Every step from the first version to this one. */
val MIGRATIONS get() = arrayOf(MIGRATION_1_2, MIGRATION_2_3)

/**
 * Adds who pays for a returned parcel, and how much. Returns saved before this
 * are given the usual rule: whoever sent the parcel pays its delivery charge.
 */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE orders ADD COLUMN returnPaidBy TEXT")
        db.execSQL("ALTER TABLE orders ADD COLUMN returnCharge REAL")
        db.execSQL(
            """
            UPDATE orders SET
                returnPaidBy = dispatchedByType,
                returnCharge = deliveryCharge,
                taxAmount = 0,
                netAmount = CASE WHEN dispatchedByType = 'SELF' THEN -deliveryCharge ELSE 0 END
            WHERE status = 'RETURN'
            """.trimIndent()
        )
    }
}

/** Adds which courier carries a parcel. Parcels saved before this have none. */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) = db.execSQL("ALTER TABLE orders ADD COLUMN courier TEXT")
}
