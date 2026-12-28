package com.balencio.app.ui.kit

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Locale

class MoneyTest {
    private val original = Locale.getDefault()

    @After fun restoreLocale() = Locale.setDefault(original)

    @Test fun `whole rupees with commas`() {
        assertEquals("Rs\u00A06,660", Money.rs(6660.0))
        assertEquals("Rs\u00A012,345,678", Money.rs(12345678.0))
        assertEquals("6,660", Money.plain(6660.0))
        assertEquals("Rs\u00A0133", Money.rs(133.32))
    }

    @Test fun `minus sits in front, and never on zero`() {
        assertEquals("\u2212Rs\u00A0280", Money.rs(-280.0))
        assertEquals("\u2212280", Money.plain(-280.0))
        assertEquals("Rs\u00A00", Money.rs(-0.4))
        assertEquals("Rs\u00A00", Money.rs(0.0))
    }

    @Test fun `digits stay the same when the phone is in Urdu or Arabic`() {
        for (locale in listOf(Locale("ur", "PK"), Locale("ar", "EG"), Locale("hi", "IN"))) {
            Locale.setDefault(locale)
            assertEquals("Rs\u00A01,234,567", Money.rs(1234567.0))
        }
    }

    @Test fun `reads what people type`() {
        assertEquals(12500.0, Money.parse("12,500")!!, 0.0)
        assertEquals(2.5, Money.parse(" 2.5 ")!!, 0.0)
        assertEquals(4815.0, Money.parse("\u06F4\u06F8\u06F1\u06F5")!!, 0.0)
        assertEquals(0.0, Money.parse("0")!!, 0.0)
    }

    @Test fun `fills a box without commas or extra zeros`() {
        assertEquals("12500", Money.forTyping(12500.0))
        assertEquals("2.5", Money.forTyping(2.5))
        assertEquals("133.32", Money.forTyping(133.32))
    }

    @Test fun `a weight keeps its grams`() {
        assertEquals("1.004", Money.weight(1.004))
        assertEquals("0.5", Money.weight(0.5))
        assertEquals("2", Money.weight(2.0))
        assertEquals("100", Money.weight(100.0))
    }

    @Test fun `refuses what is not an amount`() {
        for (text in listOf("", " ", "abc", "-5", "1.2.3", "NaN", "Infinity", "1e9", ".", ",")) {
            assertNull("'$text'", Money.parse(text))
        }
    }
}
