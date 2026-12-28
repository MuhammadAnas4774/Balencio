package com.balencio.app.data.slip

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SlipReaderTest {

    private fun price(text: String) = SlipReader.read(slip(text)).price
    private fun kg(text: String) = SlipReader.read(slip(text)).kg
    private fun tracking(text: String, vararg codes: SlipCode) = SlipReader.read(slip(text, *codes)).tracking

    // ── Whole slips, one for each way of laying them out ──

    @Test fun `a slip with every label beside its number, weight in grams`() {
        val page = slip("""
            LEOPARDS COURIER SERVICES          Date: 27/12/2026
            CN # KI7501234567                  Origin: KARACHI
            Shipper: Sana Store                Destination: LAHORE
            Phone: 0300-1112222                Pieces: 1
            Consignee: Test Person             Weight: 500 (Grams)
            Phone: 03211234567                 COD Amount: Rs. 2,500
            Order ID: 100234                   Declared Value: 9000
        """, bars("KI7501234567"), bars("100234567", 120f))
        assertEquals(SlipDetails("KI7501234567", 2500.0, 0.5), SlipReader.read(page))
    }

    @Test fun `a slip laid out as a table, numbers under their names`() {
        val page = slip("""
            TCS                      Consignment No
                                     779412345678
            Service     Pieces     Weight     COD Amount     Fragile
            Overnight   1          0.5        3150.00        No
            Cust. Ref 88112233
            Insured value: 0
        """, bars("779412345678"))
        assertEquals(SlipDetails("779412345678", 3150.0, 0.5), SlipReader.read(page))
    }

    @Test fun `a slip that writes amounts with a stroke, and a square code`() {
        val page = slip("""
            PostEx
            CONSIGNEE INFORMATION        SHIPMENT INFORMATION
            Name: Test Person            Pieces: 1
            Contact: 03001234567         Order Ref: #1009
            Address: Street 4, Block 7   Tracking No: 21040010001234
            Destination: LHE             Origin: KHI
            Weight: 1.5 KG
            Amount: 1549.00/-
        """, square("https://example.com/track?id=99887766"), bars("21040010001234"))
        assertEquals(SlipDetails("21040010001234", 1549.0, 1.5), SlipReader.read(page))
    }

    @Test fun `a slip with the name in one column and the number in another`() {
        val page = slip("""
            M&P Express Logistics
            Consignment Number          502912345678901
            Booking Date                27-12-2026
            Weight (KG)                 2
            Pieces                      3
            Cash on Delivery Amount     PKR 12,999
            Delivery Charges            PKR 250
        """, bars("502912345678901"))
        assertEquals(SlipDetails("502912345678901", 12999.0, 2.0), SlipReader.read(page))
    }

    @Test fun `slips read by a real text reader, mistakes and all`() {
        // It saw KI7501234567 as 1<17501234567, so only the barcode can be trusted.
        assertEquals(SlipDetails(null, 2500.0, 0.5), SlipReader.read(readSlip("boxes")))
        assertEquals(SlipDetails("KI7501234567", 2500.0, 0.5), SlipReader.read(readSlip("boxes", bars("KI7501234567"))))
        assertEquals(SlipDetails("779412345678", 3150.0, 0.5), SlipReader.read(readSlip("table")))
        assertEquals(SlipDetails("21040010001234", 1549.0, 1.5), SlipReader.read(readSlip("columns")))
        // It missed the weight here altogether, so the weight stays empty.
        assertEquals(SlipDetails("502912345678901", 12999.0, null), SlipReader.read(readSlip("rows")))
    }

    @Test fun `an empty picture gives nothing`() {
        assertEquals(SlipDetails(), SlipReader.read(slip("")))
        assertEquals(SlipDetails(), SlipReader.read(slip("Happy birthday   to you 2026")))
    }

    // ── Amount ──

    @Test fun `every way of writing an amount`() {
        val same = listOf(
            "COD Amount: 2500", "COD Amount Rs 2500", "COD Amount: Rs. 2,500", "COD Amount (PKR): 2500", "C.O.D Amount: 2500/-",
            "COD Amt: PKR 2,500.00", "Cash on Delivery: Rs.2500/-", "Collect Amount: 2500.0", "Amount to collect 2500", "Total Amount: 2500",
            "Amount: 2500", "COD: 2500", "COD Amount:2500", "COD AMOUNT RS:2500", "Invoice Amount 2,500", "C0D Am0unt: 25OO", "COD Amount: 2, 500",
            "Order Amount: 2.500"
        )
        for (text in same) assertEquals(text, 2500.0, price(text))
        assertEquals(125000.0, price("COD Amount: 1,25,000"))
        assertEquals(1549.5, price("COD Amount: 1549.50"))
    }

    @Test fun `other money is never taken for the amount`() {
        assertEquals(2500.0, price("Declared Value: 9000\nCOD Amount: 2500\nInsurance: 40\nDelivery Charges: 280\nGST 16"))
        assertNull(price("Declared Value: Rs 9000"))
        assertNull(price("COD Charges: 150"))
        assertNull(price("Shipping charges Rs 280"))
        assertNull(price("Shipping charges    Rs 280"))
        assertNull(price("Declared value\nRs 9000"))
        assertNull("the weight next to it is not money", price("COD Amount:   Weight: 500 g"))
        assertNull("nor is a weight under it", price("COD Amount\n0.5 KG"))
        assertNull("nor a phone number", price("Amount\n03001234567"))
    }

    @Test fun `a surer name beats a vaguer one`() {
        assertEquals(2500.0, price("Total: 2780\nCOD Amount: 2500"))
        assertEquals(2500.0, price("Amount: 9000\nCOD Amount: 2500"))
    }

    @Test fun `an amount that could mean two things stays empty`() {
        assertNull(price("COD Amount: 2500\nCOD Amount: 2800"))
        assertEquals("three copies, one misread", 2500.0, price("COD Amount: 2500\nCOD Amount: 2500\nCOD Amount: 2800"))
        assertNull("a lost comma must not make it Rs 2", price("COD Amount: 2 500"))
        assertNull("already paid", price("COD Amount: 0\nTotal: 900"))
        assertNull(price("Rs 2500   Rs 2800"))
    }

    @Test fun `an amount standing alone counts when it is the only one`() {
        assertEquals(2500.0, price("Rs 2,500"))
        assertEquals(1549.0, price("PostEx\n1549.00/-"))
        assertNull("a bare number means nothing", price("2500"))
    }

    // ── Weight ──

    @Test fun `every way of writing a weight`() {
        val half = listOf(
            "Weight: 0.5", "Weight: 0.5 KG", "Weight 0.50 Kgs", "Wt: 500 g", "Wt. 500gm", "Weight (Grams): 500", "Weight: 500 Grams",
            "Weight(KG) 0.5", "Weight: 500", "Weight:0.5KG", "Actual Weight .5 kg", "We1ght: O.5 KG", "Booked Weight: 0,5 kg", "0.5 KG", "500 gms"
        )
        for (text in half) assertEquals(text, 0.5, kg(text)!!, 1e-9)
        assertEquals(1.0, kg("Weight: 1,000 g")!!, 1e-9)
        assertEquals(1.004, kg("Weight: 1004 g")!!, 1e-9)
        assertEquals(12.0, kg("Weight: 12")!!, 1e-9)
        assertEquals("the unit is in the name, the number a column away", 0.04, kg("Weight (Grams)     40")!!, 1e-9)
    }

    @Test fun `a weight that could be wrong stays empty`() {
        assertNull("the dot is lost, so 5 kg would be ten times too heavy", kg("Weight: 05 KG"))
        assertNull(kg("Weight: 0"))
        assertNull(kg("Weight: 900 KG"))
        assertNull(kg("Volumetric Weight: 3 KG"))
        assertNull(kg("Weight:\nPieces: 2"))
        assertNull("the label is there and unreadable, so a size in the description is not it", kg("Weight: ~~\nShirt 2 kg"))
    }

    // ── Tracking number ──

    @Test fun `the barcode printed as the tracking number wins`() {
        val order = bars("8811223344", 500f)
        assertEquals("KI7501234567", tracking("Order No: 8811223344\nCN: KI7501234567", order, bars("KI7501234567", 200f)))
        assertEquals("779412345678", tracking("Order No: 8811223344", order, bars("779412345678", 200f)))
    }

    @Test fun `phone numbers and web addresses are never the tracking number`() {
        assertNull(tracking("", bars("03001234567")))
        assertNull(tracking("", bars("923001234567")))
        assertNull(tracking("", square("https://example.com/12345678901")))
        assertNull(tracking("CN: 0300 1234567"))
        assertNull("a price is too short to be one", tracking("", bars("2500")))
    }

    @Test fun `with no barcode the printed number is used`() {
        assertEquals("KI7501234567", tracking("CN # KI75O1234567"))
        assertEquals("KI7501234567", tracking("Tracking Number\nKI7501234567"))
        assertEquals("123456789012", tracking("Consignment No: 1234 5678 9012"))
        assertEquals("TRK-4815162", tracking("Tracking: trk-4815162"))
        assertNull("nothing says what it is", tracking("KI7501234567"))
        assertNull(tracking("Tracking: pending"))
    }

    // ── A slip lying beside another ──

    @Test fun `only what is inside the frame is read`() {
        val both = slip("""
            COD Amount: 2500          COD Amount: 900
            Weight: 1 KG              Weight: 3 KG
        """)
        assertEquals(SlipDetails(null, 2500.0, 1.0), SlipReader.read(both.seen(area = SlipBox(0f, 0f, 200f, 100f))))
        assertNull(SlipReader.read(both).price)
    }

    @Test fun `a tilted, sideways or upside down slip reads the same`() {
        val page = slip("""
            Consignment Number          502912345678901
            Weight (KG)                 2
            Cash on Delivery Amount     PKR 12,999
            Delivery Charges            PKR 250
        """)
        for (degrees in listOf(0, 7, -12, 90, 180, 270)) {
            assertEquals("$degrees degrees", SlipDetails("502912345678901", 12999.0, 2.0), SlipReader.read(page.seen(degrees)))
        }
    }

    @Test fun `the part of the picture on screen is followed when the picture is turned`() {
        val part = SlipBox(100f, 50f, 300f, 150f) // of a picture 400 wide and 200 high
        assertEquals(part, part.turned(0, 400, 200))
        assertEquals(SlipBox(50f, 100f, 150f, 300f), part.turned(90, 400, 200))
        assertEquals(SlipBox(100f, 50f, 300f, 150f), part.turned(180, 400, 200))
        assertEquals(SlipBox(50f, 100f, 150f, 300f), part.turned(270, 400, 200))
        assertEquals("a corner", SlipBox(190f, 0f, 200f, 20f), SlipBox(0f, 0f, 20f, 10f).turned(90, 400, 200))
        assertEquals("a corner", SlipBox(0f, 380f, 10f, 400f), SlipBox(0f, 0f, 20f, 10f).turned(270, 400, 200))
    }
}
