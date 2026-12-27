package com.balencio.app.data.db

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.balencio.app.data.model.OrderStatus
import com.balencio.app.data.model.ReturnPayer
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

/** Opens a database made by the first version of the app. Room checks every table when it opens. */
@RunWith(RobolectricTestRunner::class)
class MigrationTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val name = "version1.db"

    private fun makeVersion1(fill: SQLiteDatabase.() -> Unit) {
        val schema = JSONObject(File("schemas/com.balencio.app.data.db.BalencioDatabase/1.json").readText()).getJSONObject("database")
        val file = context.getDatabasePath(name).apply { parentFile!!.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            val tables = schema.getJSONArray("entities")
            for (i in 0 until tables.length()) {
                val table = tables.getJSONObject(i)
                val tableName = table.getString("tableName")
                db.execSQL(table.getString("createSql").replace("\${TABLE_NAME}", tableName))
                val indices = table.optJSONArray("indices") ?: continue
                for (j in 0 until indices.length()) {
                    db.execSQL(indices.getJSONObject(j).getString("createSql").replace("\${TABLE_NAME}", tableName))
                }
            }
            val setup = schema.getJSONArray("setupQueries")
            for (i in 0 until setup.length()) db.execSQL(setup.getString(i))
            db.version = 1
            db.fill()
        }
    }

    @Test fun `saved parcels survive the update and old returns are put right`() = runBlocking {
        makeVersion1 {
            execSQL("INSERT INTO users VALUES (1, 'Sana', '03001234567', 'sana@mail.com', 'x')")
            execSQL("INSERT INTO resellers VALUES (7, 1, 'Hina', '', '', '')")
            fun order(id: Int, by: String, reseller: String, price: Int, real: String, delivery: Int, tax: Int, net: Int, status: String) = execSQL(
                "INSERT INTO orders (id, userId, trackingId, orderDate, weightKg, parcelAmount, dispatchedByType, resellerId, " +
                    "realAmount, deliveryCharge, taxAmount, netAmount, status, isSettled) VALUES " +
                    "($id, 1, 'TRK-$id', 1000, 1.0, $price, '$by', $reseller, $real, $delivery, $tax, $net, '$status', 0)"
            )
            order(1, "SELF", "NULL", 6000, "NULL", 280, 0, 5720, "RETURN")
            order(2, "RESELLER", "7", 6000, "4500", 380, 0, 4500, "RETURN")
            order(3, "SELF", "NULL", 6000, "NULL", 280, 240, 5480, "PAID")
        }

        val db = Room.databaseBuilder(context, BalencioDatabase::class.java, name)
            .addMigrations(MIGRATION_1_2).allowMainThreadQueries().build()
        val mine = db.orderDao().getOrderByIdSync(1)!!
        val hinas = db.orderDao().getOrderByIdSync(2)!!
        val paid = db.orderDao().getOrderByIdSync(3)!!

        assertEquals(ReturnPayer.SELF, mine.returnPaidBy)
        assertEquals(280.0, mine.returnCharge!!, 0.0)
        assertEquals(-280.0, mine.netAmount, 0.0)

        assertEquals(ReturnPayer.RESELLER, hinas.returnPaidBy)
        assertEquals(380.0, hinas.returnCharge!!, 0.0)
        assertEquals(0.0, hinas.netAmount, 0.0)
        assertEquals(4500.0, hinas.realAmount!!, 0.0)

        assertEquals(OrderStatus.PAID, paid.status)
        assertEquals(5480.0, paid.netAmount, 0.0)
        assertNull(paid.returnPaidBy)
        assertNull(paid.returnCharge)
        db.close()
    }
}
