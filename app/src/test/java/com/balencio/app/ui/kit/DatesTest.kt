package com.balencio.app.ui.kit

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.TimeZone

class DatesTest {
    private val original = TimeZone.getDefault()

    @After fun restoreZone() = TimeZone.setDefault(original)

    private fun local(year: Int, month: Int, day: Int, hour: Int = 0, minute: Int = 0) =
        GregorianCalendar(year, month - 1, day, hour, minute).timeInMillis

    private fun utcMidnight(year: Int, month: Int, day: Int) =
        GregorianCalendar(TimeZone.getTimeZone("UTC")).apply { clear(); set(year, month - 1, day) }.timeInMillis

    private fun inZones(block: () -> Unit) =
        listOf("Asia/Karachi", "America/New_York", "Pacific/Auckland").forEach {
            TimeZone.setDefault(TimeZone.getTimeZone(it)); block()
        }

    @Test fun `a picked day stays that day everywhere`() = inZones {
        val picked = utcMidnight(2026, 12, 26)
        val saved = Calendar.getInstance().apply { timeInMillis = Dates.fromPicker(picked) }
        assertEquals(26, saved.get(Calendar.DAY_OF_MONTH))
        assertEquals(Calendar.DECEMBER, saved.get(Calendar.MONTH))
        assertEquals(picked, Dates.toPicker(saved.timeInMillis))
    }

    @Test fun `late evening still opens the picker on the same day`() = inZones {
        assertEquals(utcMidnight(2026, 12, 26), Dates.toPicker(local(2026, 12, 26, 23, 30)))
        assertEquals(utcMidnight(2026, 12, 26), Dates.toPicker(local(2026, 12, 26, 0, 5)))
    }

    @Test fun `a day runs from midnight to just before the next`() = inZones {
        val evening = local(2026, 12, 26, 23, 30)
        assertEquals(local(2026, 12, 26), Dates.startOfDay(evening))
        assertEquals(local(2026, 12, 27) - 1, Dates.endOfDay(evening))
    }

    @Test fun `days are named the way people say them`() {
        val now = local(2026, 12, 27, 9, 0)
        assertEquals("Today", Dates.dayLabel(local(2026, 12, 27, 0, 1), now))
        assertEquals("Yesterday", Dates.dayLabel(local(2026, 12, 26, 23, 59), now))
        assertEquals("24 December", Dates.dayLabel(local(2026, 12, 24), now))
        assertEquals("24 December 2025", Dates.dayLabel(local(2025, 12, 24), now))
        assertEquals("28 December", Dates.dayLabel(local(2026, 12, 28), now))
    }

    @Test fun `yesterday works across new year`() {
        assertEquals("Yesterday", Dates.dayLabel(local(2026, 12, 31, 12, 0), local(2027, 1, 1, 9, 0)))
    }
}
