package com.balencio.app.data.slip

import com.balencio.app.data.model.Courier
import kotlin.math.abs

/**
 * Finds the tracking number, the amount, the weight and the courier on a slip.
 *
 * Codes come first, because they are read exactly or not at all. Couriers put the tracking number in
 * theirs, and Leopards and TCS the amount too. The rest comes from the print: the words people put beside
 * each number, then the number beside, under, or to the lower right of those words. Nothing depends on a
 * fixed place, since slips change. When two readings are equally good it gives neither.
 */
object SlipReader {

    fun read(page: SlipPage): SlipDetails {
        val print = Print(page)
        val codes = page.codes.map(::said)
        val likely = courier(print, codes, null)
        val numbers = tracking(print, codes, likely)
        if (numbers.size > 1) return SlipDetails(several = true)
        val tracking = numbers.firstOrNull()
        val courier = courier(print, codes, tracking)
        val price = price(print, codes)
        // PostEx prints no weight. The amount shows that the words were read and it is not just a blurred look.
        val noWeight = courier == Courier.POSTEX && price != null && print.labels.none { it.name.kind == Kind.WEIGHT }
        return SlipDetails(tracking, price, weight(print) ?: if (noWeight) 0.0 else null, courier)
    }

    /** True once the words beside the numbers can be read, so the picture is not sideways or upside down. */
    fun isUpright(page: SlipPage) = Print(page).labels.any { it.name.kind != Kind.OTHER }

    // ── Codes ──

    /** What one code says. [sure] is a form only one courier uses. */
    private class Said(val tracking: String? = null, val price: Double? = null, val courier: Courier? = null) {
        val sure get() = tracking != null && courier != null
    }

    private val leopardsCode = Regex("""([A-Z]{2}\d{8,11}),\d*,(\d{1,7}(?:\.\d{1,2})?)""")
    private val tcsCode = Regex("""(\d{11,12})-[A-Z][\s\S]*""")
    private val mnpCode = Regex("""HTTPS?://(?:WWW\.)?MULPHILOG\.COM/\S*?(\d{10,16})/?""")
    private val moneyCode = Regex("""(?:RS|PKR)\.?\s?(\d{1,7}(?:\.\d{1,2})?)""")

    private fun said(code: SlipCode): Said {
        val text = code.text.trim().trim('*').uppercase()
        leopardsCode.matchEntire(text)?.destructured?.let { (number, amount) -> return Said(number, amount.toDouble(), Courier.LEOPARDS) }
        tcsCode.matchEntire(text)?.destructured?.let { (number) -> return Said(number, courier = Courier.TCS) }
        mnpCode.matchEntire(text)?.destructured?.let { (number) -> return Said(number, courier = Courier.MNP) }
        moneyCode.matchEntire(text)?.destructured?.let { (amount) -> return Said(price = amount.toDouble()) }
        return Said(tracking = text.takeIf(::isTracking))
    }

    // ── Words printed beside numbers ──

    private enum class Kind { PRICE, WEIGHT, TRACKING, OTHER }

    /** [rank] says how sure the words are. Words that only sometimes mean it are never looked under. */
    private class Name(val kind: Kind, val rank: Int, words: String, val lookUnder: Boolean = true) {
        val pattern = Regex("""(?<![a-z0-9])(?:$words)(?![a-z0-9])""")
    }

    // A camera often sees O for 0, l for i, and n or rn for m, so those are allowed inside the words.
    private const val AMOUNT = "a[mnr]{1,3}[o0]u?[nm]?t|amt"
    /** A blurred COD often reads as COO. */
    private const val COO = """c\.?\s?[o0]\.?\s?[do0]\.?"""
    private const val COD = """c\.?\s?[o0]\.?\s?d\.?"""
    private const val NO = """(?:\s?(?:n[o0]s?|num(?:ber)?|id|#))?[.:#]*"""

    // The first name that fits a place wins, so the more exact ones come first.
    private val names = listOf(
        // Money that is not what the customer pays, and other weights.
        Name(Kind.OTHER, 0, """(?:val\.?\s?)?(?:declared?|insured|insurance|product|goods)\s?(?:value|$AMOUNT|price)?"""),
        Name(Kind.OTHER, 0, """(?:$COD|shipping|delivery|service|courier|handling|fuel|other|total|cash handling)\s?(?:charges?|fees?|surcharge)"""),
        Name(Kind.OTHER, 0, """net\s?(?:$AMOUNT)|charges?|fees?|sales tax|tax|[gps]st|discount|advance|insurance"""),
        Name(Kind.OTHER, 0, """(?:v[o0]l(?:umetric|ume)?\.?|dim(?:ensional)?\.?)\s?(?:we[il1]?[gq]ht|wt\.?)|up\s?to"""),

        Name(Kind.PRICE, 3, """$COO\s?(?:$AMOUNT|value)|cash [o0]n delivery(?:\s?(?:$AMOUNT))?"""),
        Name(Kind.PRICE, 3, """(?:$AMOUNT)\s?(?:to\s?(?:be\s?)?)?c[o0]llect(?:ed|able|ion)?|c[o0]llect(?:able|ion)?\s?(?:$AMOUNT)"""),
        Name(Kind.PRICE, 2, """(?:inv[o0]ice|[o0]rder|t[o0]tal|payable|grand)\s?(?:$AMOUNT|payment|value|t[o0]tal|payable)|(?:$AMOUNT)\s?payable"""),
        Name(Kind.PRICE, 1, """$AMOUNT|t[o0]tal|price|payable"""),
        Name(Kind.PRICE, 1, COD, lookUnder = false),

        Name(Kind.WEIGHT, 1, """(?:(?:actual|b[o0][o0]ked|gr[o0]ss|net|charge[ad]*(?:able)?|t[o0]tal|parcel|shipment)\s?)?(?:we[il1]?[gq]ht|wt\.?|wgt\.?)"""),

        Name(Kind.OTHER, 0, """(?:[o0]rder|ref(?:erence)?|customer ref(?:erence)?|cust\.? ref|inv[o0]ice|l[o0]adsheet|manifest|r[o0]ute|b[o0]x|flyer)\s?(?:ref(?:erence)?)?$NO"""),
        Name(Kind.TRACKING, 2, """tracking\s?/?\s?c\.?n\.?$NO|tracking$NO|track$NO|c[o0]nsignment\s?(?:n[o0]te)?$NO|a\.?w\.?b\.?$NO|(?:air\s?)?way\s?bill$NO"""),
        Name(Kind.TRACKING, 1, """c\.?n\.?$NO|(?:shipment|parcel|b[o0][o0]king)\s?(?:n[o0]|num(?:ber)?|id|#)[.:#]*""", lookUnder = false),

        Name(Kind.OTHER, 0, """pieces?|pcs|qty|quantity|items?|date|time|phone|ph|contact|mobile|cell|tel|cnic|[ps]?ntn|strn|a/c|ac|acc(?:ount)?|address|service|[o0]rigin|dest(?:ination)?|orgn|dstn|city|branch|remarks?|instructions?|description|details?|contents?|dimensions?|products?|zip|p[o0]stal|vendor|shipper|consignee|sender|receiver|fragile|user|uan|code|signature|print [o0]n|name""")
    )

    private class Label(val name: Name, val line: Int, val words: IntRange, val box: SlipBox, val inside: String)

    /** The slip's words, with every label found and every word that belongs to one. */
    private class Print(page: SlipPage) {
        val lines = page.lines.map(::unspaced)
        val labels: List<Label> = lines.flatMapIndexed(::labelsOn)
        /** All the words run together, for finding a courier's name however it was split up. */
        val everything = lines.joinToString("\n") { line -> line.joinToString("") { it.text.lowercase() } }
        /** A courier's own tax invoice. Its "Amount" is what the courier charges, not what the customer pays. */
        val isTaxInvoice = Regex("""salestax|(?<![a-z])[gps]st(?![a-z])|netamount""").containsMatchIn(everything)
        /** Which label each word follows on its own line. Such a word never belongs to another label. */
        private val ownerOf = HashMap<Pair<Int, Int>, Label>()

        init {
            for (label in labels) for (i in label.words) ownerOf[label.line to i] = label
            for (label in labels) for (i in after(label)) ownerOf[label.line to i] = label
        }

        private fun labelsOn(index: Int, line: List<SlipWord>): List<Label> {
            val starts = IntArray(line.size)
            val text = buildString {
                line.forEachIndexed { i, word -> if (i > 0) append(' '); starts[i] = length; append(word.text.lowercase()) }
            }
            val taken = BooleanArray(line.size)
            val found = ArrayList<Label>()
            for (name in names) for (match in name.pattern.findAll(text)) {
                val first = starts.indexOfLast { it <= match.range.first }
                val last = starts.indexOfLast { it <= match.range.last }
                if ((first..last).any { taken[it] }) continue
                for (i in first..last) taken[i] = true
                // "Amount:2500" is one word, so whatever is stuck on after the label is kept.
                val end = if (last + 1 < line.size) starts[last + 1] - 1 else text.length
                found += Label(name, index, first..last, line.slice(first..last).box(), text.substring(match.range.last + 1, end))
            }
            return found.sortedBy { it.words.first }
        }

        private fun after(label: Label): IntRange {
            val next = labels.filter { it.line == label.line && it.words.first > label.words.last }.minOfOrNull { it.words.first }
            return label.words.last + 1 until (next ?: lines[label.line].size)
        }

        /** The texts that may hold this label's number, the likeliest first. */
        fun valuesOf(label: Label): Sequence<String> = sequence {
            val line = lines[label.line]
            // What follows on the same line may be only the unit, as in "Weight (Grams)", so it stays in front.
            val here = label.inside + " " + after(label).joinToString(" ") { line[it].text } + " "
            yield(here)
            val tall = label.box.height
            val right = free { it.left > label.box.right - tall * 0.3f && it.left - label.box.right < tall * 20 }
            yield(here + right.filter { abs(it.box.middle - label.box.middle) < tall * 0.6f }.inOrder())
            if (label.name.lookUnder) {
                val under = free { box ->
                    box.middle > label.box.bottom && box.top < label.box.bottom + tall * 2.3f &&
                        box.right > label.box.left - tall * 0.5f && box.left < label.box.right + tall * 0.5f
                }
                val nearest = under.minByOrNull { it.box.top }
                if (nearest != null) yield(here + under.filter { abs(it.box.middle - nearest.box.middle) < tall * 0.6f }.inOrder())
            }
            if (label.name.kind == Kind.PRICE) {
                // Leopards and TCS print the amount as a barcode, with "PKR 1,450.00" in small print below it.
                val lower = right.filter { it.box.middle - label.box.middle in tall * 0.6f..tall * 3.6f }
                val money = lower.filter { rupees.containsMatchIn(it.text.lowercase()) }.minByOrNull { it.box.top }
                if (money != null) yield(lower.filter { it.box.left >= money.box.left && abs(it.box.middle - money.box.middle) < tall * 0.6f }.inOrder())
            }
        }

        private fun List<SlipWord>.inOrder() = sortedBy { it.box.left }.joinToString(" ") { it.text }

        private fun free(where: (SlipBox) -> Boolean): List<SlipWord> = lines.flatMapIndexed { l, line ->
            line.filterIndexed { i, word -> ownerOf[l to i] == null && where(word.box) }
        }

        /** Lines with every word that belongs to a label left out. */
        val loose: List<String> = lines.mapIndexed { l, line ->
            line.filterIndexed { i, _ -> ownerOf[l to i] == null }.joinToString(" ") { it.text }
        }
    }

    /** Print under a barcode is often spread out, "L E 1 2 3 4". It is put back together as one word. */
    private fun unspaced(line: List<SlipWord>): List<SlipWord> {
        val together = line.joinToString("") { it.text }.trim('*')
        val spread = line.size >= 5 && line.count { it.text.length == 1 } >= line.size * 0.7
        val number = line.size >= 2 && line[0].text.length == 1 && leopardsShape.matches(together.uppercase())
        return if (spread || number) listOf(SlipWord(together, line.box())) else line
    }

    /** The surest labels that gave something decide. If they do not agree, nothing does. */
    private fun <T : Any> best(print: Print, kind: Kind, least: Int = 0, read: (String) -> T?): T? {
        val found = print.labels.filter { it.name.kind == kind && it.name.rank >= least }.mapNotNull { label ->
            print.valuesOf(label).firstNotNullOfOrNull(read)?.let { label.name.rank to it }
        }
        val top = found.maxOfOrNull { it.first } ?: return null
        return agreed(found.filter { it.first == top }.map { it.second })
    }

    private fun <T : Any> agreed(values: List<T>): T? {
        val counts = values.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }
        if (counts.size > 1 && counts[0].value == counts[1].value) return null
        return counts.firstOrNull()?.key
    }

    // ── Amount ──

    private const val RUPEES = """(?:rs\.?|pkr\.?|₨)"""
    private val rupees = Regex("""(?<![a-z])$RUPEES""")
    private const val DIGITS = """(\d{1,3}(?:[,.]\s?\d{3})+|\d{1,2}(?:,\d{2})+,\d{3}|\d{1,7})(?:\.(\d{1,2}))?"""
    private val amountFirst = Regex("""^[\s:;.\-=(]*$RUPEES?[\s):;.\-=(]*$RUPEES?\s*$DIGITS(?![\d,.]*\d)(?:\s?/?[-=])?(?!\s?(?:k?gs?|kilo|gms?|grams?)\b)(?!\s\d{3}\b)""")
    private val amountAnywhere = Regex("""(?<![a-z])$RUPEES\s*$DIGITS(?![\d,.]*\d)|(?<![\d,.])$DIGITS\s?/[-=]""")
    private const val MOST = 5_000_000.0

    /** 0 when the slip says there is nothing to collect. */
    private fun price(print: Print, codes: List<Said>): Double? {
        val coded = codes.mapNotNull { it.price }.distinct()
        if (coded.isNotEmpty()) return coded.singleOrNull()
        best(print, Kind.PRICE, least = if (print.isTaxInvoice) 3 else 0) { amount(amountFirst.find(clean(it))) }?.let { return it }
        if (print.isTaxInvoice) return null
        // No label was readable. "Rs 2,500" standing alone still counts, if there is only one.
        val alone = print.loose.flatMap { line -> amountAnywhere.findAll(clean(line)).mapNotNull(::amount) }
        val elses = print.labels.filter { it.name.kind == Kind.OTHER }
            .flatMap { print.valuesOf(it) }.mapNotNull { amount(amountFirst.find(clean(it))) }.toSet()
        return alone.filter { it !in elses }.distinct().singleOrNull()
    }

    private fun amount(match: MatchResult?): Double? {
        val parts = match?.groupValues?.drop(1) ?: return null
        val at = parts.indices.first { it % 2 == 0 && parts[it].isNotEmpty() }
        val whole = parts[at].filter { it.isDigit() }
        val value = (whole + "." + parts[at + 1].ifEmpty { "0" }).toDouble()
        return value.takeIf { it <= MOST }
    }

    // ── Weight ──

    private const val UNIT = """(kgs?|kilos?|kilograms?|g|gms?|grams?|grm)"""
    private const val HEAVY = """(\d{1,3}(?:,\d{3})+(?:\.\d+)?|\d+(?:[.,]\d+)?|[.]\d+)"""
    private val weightFirst = Regex("""^[\s:;\-=(]*(?:$UNIT\b)?[\s):;.\-=]*?$HEAVY(?![\d.,]*\d)\s*(?:\(?$UNIT\b)?""")
    private val weightAnywhere = Regex("""(?<![\d.,a-z])()$HEAVY\s*$UNIT\b""")
    private val thousands = Regex("""\d{1,3}(,\d{3})+(\.\d+)?""")

    /** 0 when the slip has no weight worth using: many are booked as "0", or "1.00 (Grams)". */
    private fun weight(print: Print): Double? {
        best(print, Kind.WEIGHT) { kilos(weightFirst.find(clean(it))) }?.let { return it }
        if (print.labels.any { it.name.kind == Kind.WEIGHT }) return null // It is there, but not readable.
        return print.loose.flatMap { line -> weightAnywhere.findAll(clean(line)).mapNotNull(::kilos) }.distinct().singleOrNull()
    }

    private fun kilos(match: MatchResult?): Double? {
        val (before, number, after) = match?.destructured ?: return null
        val unit = after.ifEmpty { before }
        // "05" is 0.5 with its dot lost. Taking it as 5 would be ten times too heavy.
        if (number.length > 1 && number[0] == '0' && number[1].isDigit()) return null
        val value = if (thousands.matches(number)) number.replace(",", "").toDouble() else number.replace(',', '.').toDouble()
        val grams = if (unit.isEmpty()) value >= 50 && '.' !in number else unit.startsWith("g")
        val kg = if (grams) value / 1000 else value
        return when {
            kg < 0.01 -> 0.0
            kg <= 100 -> kg
            else -> null
        }
    }

    // ── Tracking number ──

    private val trackingShape = Regex("""[A-Z]{0,4}-?\d{7,18}|[A-Z]{1,4}\d{0,3}-\d{5,16}""")
    private val phone = Regex("""(?:0|92|0092)?3\d{9}""")
    private val leopardsShape = Regex("""[A-Z]{2}\d{8,11}""")

    /** What each courier's numbers look like on its slips. */
    private val shapes = mapOf(
        Courier.LEOPARDS to leopardsShape, Courier.TCS to Regex("""\d{11,12}"""),
        Courier.MNP to Regex("""\d{12}|\d{15}"""), Courier.POSTEX to Regex("""\d{14}""")
    )

    private fun isTracking(text: String) = trackingShape.matches(text) && !phone.matches(text)

    /** Usually one. More than one means there are several slips in the picture, and no telling which is meant. */
    private fun tracking(print: Print, codes: List<Said>, courier: Courier?): List<String> {
        val named = print.labels.filter { it.name.kind == Kind.TRACKING }.flatMap { label ->
            print.valuesOf(label).mapNotNull(::trackingFirst).take(1).map { label.name.rank to it }.toList()
        }
        val others = print.labels.filter { it.name.kind == Kind.OTHER }
            .mapNotNull { trackingFirst(print.valuesOf(it).first()) }.toSet()
        val printed = print.everything.uppercase()
        val fits = courier?.let { listOf(shapes.getValue(it)) } ?: shapes.values.toList()

        val coded = codes.filter { it.tracking != null && it.tracking !in others }
        var pool = coded.filter { it.sure }.map { it.tracking!! }
        if (pool.isEmpty()) pool = coded.map { it.tracking!! }.filter { number -> fits.any { it.matches(number) } }
        if (pool.isEmpty()) pool = coded.map { it.tracking!! }
        pool = oneOfEach(pool)
        // Leopards prints "123456789" beside its label and "LE123456789" in its codes.
        if (pool.size > 1) pool = pool.filter { number -> named.any { number.endsWith(it.second) } }.ifEmpty { pool }
        if (pool.size > 1) pool = pool.filter { it in printed }.ifEmpty { pool }
        if (pool.isNotEmpty()) {
            // Two numbers of the same courier are two slips. Two of different kinds are just unclear.
            return if (pool.size == 1 || fits.any { shape -> pool.all(shape::matches) }) pool else emptyList()
        }

        val top = named.maxOfOrNull { it.first }
        val best = agreed(named.filter { it.first == top }.map { it.second })
        val alone = print.loose.mapNotNull(::trackingFirst).filter { number -> courier != null && shapes.getValue(courier).matches(number) && number !in others }.distinct()
        if (best != null) return listOf(alone.singleOrNull { it.endsWith(best) } ?: best)
        return listOfNotNull(alone.singleOrNull().takeIf { named.isEmpty() })
    }

    private fun oneOfEach(numbers: List<String>): List<String> =
        numbers.distinct().filter { number -> numbers.none { it != number && it.endsWith(number) } }

    /** The number a text starts with. Digits are often printed in groups, "1234 5678 9012". */
    private fun trackingFirst(text: String): String? {
        val words = text.uppercase().trim(' ', ':', ';', '.', '#', '-', '=', '*').split(Regex("""\s+"""))
        val groups = words.takeWhile { word -> word.length >= 2 && word.all { it.isDigit() } }
        val together = groups.joinToString("")
        val candidates = listOf(words.first(), together, words.take(2).joinToString("")).map(::digitsFixed)
        return candidates.firstOrNull(::isTracking)
    }

    // ── Courier ──

    private fun courier(print: Print, codes: List<Said>, tracking: String?): Courier? {
        codes.firstNotNullOfOrNull { it.courier }?.let { return it }
        val text = print.everything
        val points = Courier.values().associateWith { 0 }.toMutableMap()
        fun add(courier: Courier, more: Int) { points[courier] = points.getValue(courier) + more }
        if ("leopardscourier" in text) add(Courier.LEOPARDS, 4) else if ("leopards" in text) add(Courier.LEOPARDS, 2)
        if ("mulphilog" in text) add(Courier.MNP, 4)
        if ("m&p" in text) add(Courier.MNP, 3)
        if ("postex" in text) add(Courier.POSTEX, 4)
        // An address can say "TCS office" on any courier's slip, so the bare name counts for little.
        if (Regex("""tcs\W?\(?p""").containsMatchIn(text)) add(Courier.TCS, 4)
        if (Regex("""(?m)^tcs(?![a-z])""").containsMatchIn(text)) add(Courier.TCS, 2)
        if (tracking != null) when {
            leopardsShape.matches(tracking) -> add(Courier.LEOPARDS, 3)
            tracking.length == 14 && shapes.getValue(Courier.POSTEX).matches(tracking) -> add(Courier.POSTEX, 2)
            tracking.length == 15 && shapes.getValue(Courier.MNP).matches(tracking) -> add(Courier.MNP, 2)
            tracking.length == 12 && tracking.startsWith("77") -> add(Courier.TCS, 2)
        }
        val (first, second) = points.entries.sortedByDescending { it.value }
        return first.key.takeIf { first.value >= 2 && first.value > second.value }
    }

    // ── What a camera mixes up ──

    /** In "LE75O1234", the letters in front stay and the O after them is a zero. */
    private fun digitsFixed(text: String): String {
        val front = text.takeWhile { it in 'A'..'Z' }
        if (front.length > 4) return text
        return front + text.drop(front.length).map(::asDigit).joinToString("")
    }

    /** An O or l touching a digit is a digit. Everything is made lower case. */
    private fun clean(text: String): String {
        val chars = text.lowercase().toCharArray()
        fun near(i: Int) = chars.getOrNull(i)?.let { it.isDigit() } == true ||
            (chars.getOrNull(i) in listOf('.', ',') && (chars.getOrNull(i - 1)?.isDigit() == true || chars.getOrNull(i + 1)?.isDigit() == true))
        for (i in chars.indices) if (chars[i] in "ol" && (near(i - 1) || near(i + 1))) chars[i] = asDigit(chars[i].uppercaseChar())
        return String(chars)
    }

    private fun asDigit(c: Char) = when (c) { 'O', 'Q' -> '0'; 'I', 'L' -> '1'; else -> c }

    private fun List<SlipWord>.box() = map { it.box }.reduce(SlipBox::with)
}
