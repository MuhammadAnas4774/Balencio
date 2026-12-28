package com.balencio.app.data.slip

import com.balencio.app.data.model.Courier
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

    @Test fun `the short number and the whole one are the same parcel`() {
        repeat(3) { see("123456789", 1450.0) }
        see("LE123456789", 1450.0)
        assertEquals("one look at the whole one is not enough", "123456789", votes.settled.tracking)
        see("LE123456789", 1450.0)
        assertEquals(SlipDetails("LE123456789", 1450.0, null), votes.settled)
        repeat(5) { see("123456789", 1450.0) }
        assertEquals("and it is not lost again", "LE123456789", votes.settled.tracking)
    }

    @Test fun `the courier settles like the rest, and two slips at once change nothing`() {
        val look = SlipDetails("21040010001234", 900.0, 0.0, Courier.POSTEX)
        votes.add(look)
        votes.add(SlipDetails(several = true))
        assertEquals(SlipDetails(), votes.settled)
        votes.add(look)
        assertEquals(look, votes.settled)
    }
}
