package com.balencio.app.ui.kit

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class Code128Test {
    private fun bars(text: String) = Code128.modules(text)!!.joinToString("") { if (it) "1" else "0" }

    /**
     * Worked out by hand. T R K - 4 8 1 5 have the values 52 50 43 13 20 24 17 21.
     * 104 + 52x1 + 50x2 + 43x3 + 13x4 + 20x5 + 24x6 + 17x7 + 21x8 = 968, and 968 mod 103 = 41.
     */
    @Test fun `start, check digit and stop are right`() {
        val code = bars("TRK-4815")
        assertEquals(123, code.length)
        assertEquals("11010010000", code.take(11))
        assertEquals("11000100010", code.substring(99, 110)) // 41 is 2 3 1 3 1 1 wide
        assertEquals("1100011101011", code.takeLast(13))
    }

    @Test fun `every letter on a keyboard has its own even-width pattern`() {
        val patterns = (' '..'~').map { bars(it.toString()).substring(11, 22) }
        assertEquals(95, patterns.toSet().size)
        for (pattern in patterns) {
            assertEquals('1', pattern.first())
            assertEquals('0', pattern.last())
            assertEquals("dark modules are even in $pattern", 0, pattern.count { it == '1' } % 2)
        }
    }

    @Test fun `nothing to draw for empty text or other alphabets`() {
        assertNull(Code128.modules(""))
        assertNull(Code128.modules("\u0679\u0631\u06CC\u06A9"))
    }
}
