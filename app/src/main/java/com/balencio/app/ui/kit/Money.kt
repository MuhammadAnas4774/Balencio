package com.balencio.app.ui.kit

import java.util.Locale
import kotlin.math.abs

/** Amounts are shown in whole rupees, always with the digits 0-9 whatever the phone's language. */
object Money {

    private const val MINUS = "\u2212"
    private val amount = Regex("""\d+(\.\d+)?|\.\d+""")

    fun rs(value: Double): String = sign(value) + "Rs " + digits(value)

    fun plain(value: Double): String = sign(value) + digits(value)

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
