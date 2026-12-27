package com.balencio.app.ui.kit

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** The date picker works in UTC and the app works in local time. These keep a day the same day. */
object Dates {

    private val utc: TimeZone get() = TimeZone.getTimeZone("UTC")

    /** Midday local time on the picked day. */
    fun fromPicker(utcMillis: Long): Long =
        copyDay(from = calendar(utcMillis, utc), to = Calendar.getInstance(), hour = 12)

    fun toPicker(localMillis: Long): Long =
        copyDay(from = calendar(localMillis), to = Calendar.getInstance(utc), hour = 0)

    fun startOfDay(ms: Long): Long = calendar(ms).let { copyDay(it, Calendar.getInstance(), 0) }

    fun endOfDay(ms: Long): Long =
        calendar(startOfDay(ms)).apply { add(Calendar.DAY_OF_MONTH, 1) }.timeInMillis - 1

    /** Today, Yesterday, 24 December, or 24 December 2025 for another year. */
    fun dayLabel(ms: Long, now: Long = System.currentTimeMillis()): String {
        val yesterday = calendar(startOfDay(now)).apply { add(Calendar.DAY_OF_MONTH, -1) }.timeInMillis
        return when {
            startOfDay(ms) == startOfDay(now) -> "Today"
            startOfDay(ms) == yesterday -> "Yesterday"
            calendar(ms).get(Calendar.YEAR) == calendar(now).get(Calendar.YEAR) -> format("d MMMM", ms)
            else -> format("d MMMM yyyy", ms)
        }
    }

    /** 26 Dec, for tight places. */
    fun short(ms: Long): String = format("d MMM", ms)

    /** The whole month, [ago] months before this one. */
    fun month(ago: Int, now: Long = System.currentTimeMillis()): DateRange {
        val first = calendar(startOfDay(now)).apply { set(Calendar.DAY_OF_MONTH, 1); add(Calendar.MONTH, -ago) }
        val from = first.timeInMillis
        first.add(Calendar.MONTH, 1)
        return DateRange(from, first.timeInMillis - 1)
    }

    fun monthLabel(ago: Int, now: Long = System.currentTimeMillis()): String = format("MMMM yyyy", month(ago, now).from)

    private fun format(pattern: String, ms: Long) = SimpleDateFormat(pattern, Locale.ENGLISH).format(Date(ms))

    private fun calendar(ms: Long, zone: TimeZone = TimeZone.getDefault()) =
        Calendar.getInstance(zone).apply { timeInMillis = ms }

    private fun copyDay(from: Calendar, to: Calendar, hour: Int): Long = to.apply {
        clear()
        set(from.get(Calendar.YEAR), from.get(Calendar.MONTH), from.get(Calendar.DAY_OF_MONTH), hour, 0, 0)
    }.timeInMillis
}
