package com.balencio.app.ui.kit

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale
import kotlin.math.abs

/** Amounts are shown in whole rupees, always with the digits 0-9 whatever the phone's language. */
object Money {

    private const val MINUS = "\u2212"

    /** A space that never splits "Rs" from its number at the end of a line. */
    private const val STAY = "\u00A0"
    private val amount = Regex("""\d+(\.\d+)?|\.\d+""")

    fun rs(value: Double): String = sign(value) + "Rs" + STAY + digits(value)

    fun plain(value: Double): String = sign(value) + digits(value)

    /** For filling a box the person can change: 12500, or 2.5. */
    fun forTyping(value: Double): String =
        if (value == Math.rint(value)) String.format(Locale.US, "%d", value.toLong())
        else String.format(Locale.US, "%s", Math.round(value * 100) / 100.0)

    /** Kilos to the gram. Rounding 1.004 down to 1 would charge a lighter parcel's delivery. */
    fun weight(kg: Double): String =
        BigDecimal(kg).setScale(3, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()

    /** Reads what was typed. Null when it is empty, negative or not a number. */
    fun parse(text: String): Double? {
        val clean = text.filterNot { it == ',' || it.isWhitespace() }
            .map { if (it.isDigit()) '0' + Character.digit(it, 10) else it }
            .joinToString("")
        return if (amount.matches(clean)) clean.toDouble() else null
    }

    private fun sign(value: Double) = if (Math.round(value) < 0) MINUS else ""

    private fun digits(value: Double) = String.format(Locale.US, "%,d", abs(Math.round(value)))
}

/** Less than half a rupee is nothing: it would show as 0. */
val Double.isOwed: Boolean get() = Math.round(this) > 0
