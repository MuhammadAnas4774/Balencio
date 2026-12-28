package com.balencio.app.data.slip

import org.junit.Assert.assertEquals
import org.junit.Test

class SlipVotesTest {
    private val votes = SlipVotes()
    private fun see(tracking: String? = null, price: Double? = null, kg: Double? = null) = votes.add(SlipDetails(tracking, price, kg))

    @Test fun `one look is not enough, two are`() {
        assertEquals(SlipDetails(), see("A1234567", 2500.0, 0.5))
        assertEquals(SlipDetails("A1234567", 2500.0, 0.5), see("A1234567", 2500.0, 0.5))
    }

    @Test fun `each thing settles by itself, and a blurred look takes nothing away`() {
        see("A1234567"); see("A1234567", 2500.0)
        assertEquals(SlipDetails("A1234567", null, null), votes.settled)
        see(price = 2500.0); see()
        assertEquals(SlipDetails("A1234567", 2500.0, null), votes.settled)
    }

    @Test fun `a misread is outvoted`() {
        see(price = 2800.0); see(price = 2500.0); see(price = 2500.0)
        assertEquals(2500.0, votes.settled.price)
        see(price = 2800.0)
        assertEquals("a tie does not flicker", 2500.0, votes.settled.price)
        see(price = 2500.0); see(price = 2500.0)
        assertEquals(2500.0, votes.settled.price)
    }

    @Test fun `another slip starts from nothing`() {
        repeat(5) { see("A1234567", 2500.0, 0.5) }
        see("B7654321", 900.0)
        assertEquals("one odd look changes nothing", SlipDetails("A1234567", 2500.0, 0.5), votes.settled)
        see("B7654321", 900.0)
        assertEquals("the first slip's amounts are gone", SlipDetails("B7654321", null, null), votes.settled)
        see("B7654321", 900.0)
        assertEquals(SlipDetails("B7654321", 900.0, null), votes.settled)
    }
}
