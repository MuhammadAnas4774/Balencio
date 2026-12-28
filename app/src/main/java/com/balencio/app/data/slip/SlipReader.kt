package com.balencio.app.data.slip

/**
 * Finds the tracking number, the amount and the weight on a courier slip.
 *
 * Every courier lays its slip out differently and changes it now and then, so nothing here depends on a
 * fixed place. It looks for the words people print beside each number, then for the number beside,
 * to the right of, or under those words. When two readings are equally good it gives neither.
 */
object SlipReader {

    fun read(page: SlipPage): SlipDetails {
        val print = Print(page)
        val price = price(print)
        return SlipDetails(tracking(print, page.codes), price, weight(print))
    }

    // ── Words printed beside numbers ──

    private enum class Kind { PRICE, WEIGHT, TRACKING, OTHER }

    /** [rank] says how sure the words are. Words that only sometimes mean it are never looked under. */
    private class Name(val kind: Kind, val rank: Int, words: String, val lookUnder: Boolean = true) {
        val pattern = Regex("""(?<![a-z0-9])(?:$words)(?![a-z0-9])""")
    }

    // A camera often sees O for 0 and l for i, so those are allowed inside the words.
    private const val AMOUNT = "am[o0]unt|amt"
    private const val COD = """c\.?\s?[o0]\.?\s?d\.?"""
    private const val NO = """(?:\s?(?:n[o0]s?|num(?:ber)?|id|#))?[.:#]*"""

    // The first name that fits a place wins, so the more exact ones come first.
    private val names = listOf(
        // Money that is not what the customer pays, and other weights.
        Name(Kind.OTHER, 0, """(?:declared|insured|insurance|product|goods)\s?(?:value|$AMOUNT|price)?"""),
        Name(Kind.OTHER, 0, """(?:$COD|shipping|delivery|service|courier|handling|fuel|other|total|cash handling)\s?(?:charges?|fees?|surcharge)"""),
        Name(Kind.OTHER, 0, """charges?|fees?|gst|sales tax|tax|discount|advance|insurance"""),
        Name(Kind.OTHER, 0, """(?:v[o0]l(?:umetric|ume)?\.?|dim(?:ensional)?\.?)\s?(?:we[il1]ght|wt\.?)"""),

        Name(Kind.PRICE, 3, """$COD\s?(?:$AMOUNT|value)|cash [o0]n delivery(?:\s?(?:$AMOUNT))?"""),
        Name(Kind.PRICE, 3, """(?:$AMOUNT)\s?(?:to\s?(?:be\s?)?)?c[o0]llect(?:ed|able|ion)?|c[o0]llect(?:able|ion)?\s?(?:$AMOUNT)"""),
        Name(Kind.PRICE, 2, """(?:inv[o0]ice|[o0]rder|net|t[o0]tal|payable|grand)\s?(?:$AMOUNT|payment|value|t[o0]tal|payable)|(?:$AMOUNT)\s?payable"""),
        Name(Kind.PRICE, 1, """$AMOUNT|t[o0]tal|price|payable"""),
        Name(Kind.PRICE, 1, COD, lookUnder = false),

        Name(Kind.WEIGHT, 1, """(?:(?:actual|b[o0][o0]ked|gr[o0]ss|net|charge[ad]*(?:able)?|t[o0]tal|parcel|shipment)\s?)?(?:we[il1]ght|wt\.?|wgt\.?)"""),

        Name(Kind.OTHER, 0, """(?:[o0]rder|ref(?:erence)?|customer ref(?:erence)?|cust\.? ref|inv[o0]ice|l[o0]adsheet|manifest|r[o0]ute|b[o0]x|flyer)\s?(?:ref(?:erence)?)?$NO"""),
        Name(Kind.TRACKING, 2, """tracking$NO|track$NO|c[o0]nsignment\s?(?:n[o0]te)?$NO|a\.?w\.?b\.?$NO|(?:air\s?)?way\s?bill$NO"""),
        Name(Kind.TRACKING, 1, """c\.?n\.?$NO|(?:shipment|parcel|b[o0][o0]king)\s?(?:n[o0]|num(?:ber)?|id|#)[.:#]*""", lookUnder = false),

        Name(Kind.OTHER, 0, """pieces?|pcs|qty|quantity|items?|date|time|phone|ph|contact|mobile|cell|tel|cnic|ntn|strn|a/c|acc(?:ount)?|address|service|[o0]rigin|destination|city|remarks?|instructions?|description|details?|products?|zip|p[o0]stal|vendor|shipper|consignee|sender|receiver""")
    )

    private class Label(val name: Name, val line: Int, val words: IntRange, val box: SlipBox, val inside: String)

    /** The slip's words, with every label found and every word that belongs to one. */
    private class Print(page: SlipPage) {
        val lines = page.lines
        val labels: List<Label> = lines.flatMapIndexed(::labelsOn)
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

        fun ownerOf(line: Int, word: Int): Label? = ownerOf[line to word]

        /** The texts that may hold this label's number, the likeliest first. */
        fun valuesOf(label: Label): Sequence<String> = sequence {
            val line = lines[label.line]
            val rest = after(label).map { line[it] }
            // What follows on the same line may be only the unit, as in "Weight (Grams)", so it stays in front.
            val here = label.inside + " " + rest.joinToString(" ") { it.text } + " "
            yield(here)
            val tall = label.box.height
            val beside = free { box -> kotlin.math.abs(box.middle - label.box.middle) < tall * 0.6f && box.left > label.box.right - tall * 0.3f }
            yield(here + beside.sortedBy { it.box.left }.takeWhile { it.box.left - label.box.right < tall * 14 }.joinToString(" ") { it.text })
            if (!label.name.lookUnder) return@sequence
            val under = free { box ->
                box.middle > label.box.bottom && box.top < label.box.bottom + tall * 1.8f &&
                    box.right > label.box.left - tall * 0.5f && box.left < label.box.right + tall * 0.5f
            }
            val nearest = under.minByOrNull { it.box.top } ?: return@sequence
            yield(here + under.filter { kotlin.math.abs(it.box.middle - nearest.box.middle) < tall * 0.6f }.sortedBy { it.box.left }.joinToString(" ") { it.text })
        }

        private fun free(where: (SlipBox) -> Boolean): List<SlipWord> = lines.flatMapIndexed { l, line ->
            line.filterIndexed { i, word -> ownerOf[l to i] == null && where(word.box) }
        }

        /** Lines with every word that belongs to a label left out. */
        fun loose(): List<String> = lines.mapIndexed { l, line ->
            line.filterIndexed { i, _ -> ownerOf[l to i] == null }.joinToString(" ") { it.text }
        }
    }

    /** The surest labels that gave something decide. If they do not agree, nothing does. */
    private fun <T : Any> best(print: Print, kind: Kind, read: (String, Label) -> T?): T? {
        val found = print.labels.filter { it.name.kind == kind }.mapNotNull { label ->
            print.valuesOf(label).firstNotNullOfOrNull { read(it, label) }?.let { label.name.rank to it }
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
    private const val DIGITS = """(\d{1,3}(?:[,.]\s?\d{3})+|\d{1,2}(?:,\d{2})+,\d{3}|\d{1,7})(?:\.(\d{1,2}))?"""
    private val amountFirst = Regex("""^[\s:;.\-=(]*$RUPEES?[\s):;.\-=(]*$RUPEES?\s*$DIGITS(?![\d,.]*\d)(?:\s?/?[-=])?(?!\s?(?:k?gs?|kilo|gms?|grams?)\b)(?!\s\d{3}\b)""")
    private val amountAnywhere = Regex("""$RUPEES\s*$DIGITS(?![\d,.]*\d)|(?<![\d,.])$DIGITS\s?/[-=]""")
    private const val MOST = 5_000_000.0

    private fun price(print: Print): Double? {
        val named = best(print, Kind.PRICE) { text, _ -> amount(amountFirst.find(clean(text))) }
        if (named != null) return named.takeIf { it > 0 }
        // No label was readable. "Rs 2,500" standing alone still counts, if there is only one.
        val alone = print.loose().flatMap { line -> amountAnywhere.findAll(clean(line)).mapNotNull(::amount) }
        val elses = print.labels.filter { it.name.kind == Kind.OTHER }
            .flatMap { print.valuesOf(it) }.mapNotNull { amount(amountFirst.find(clean(it))) }.toSet()
        return alone.filter { it > 0 && it !in elses }.distinct().singleOrNull()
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
    private const val HEAVY = """(\d{1,3}(?:,\d{3})+|\d+(?:[.,]\d+)?|[.]\d+)"""
    private val weightFirst = Regex("""^[\s:;\-=(]*(?:$UNIT\b)?[\s):;.\-=]*?$HEAVY(?![\d.,]*\d)\s*(?:\(?$UNIT\b)?""")
    private val weightAnywhere = Regex("""(?<![\d.,a-z])()$HEAVY\s*$UNIT\b""")

    private fun weight(print: Print): Double? {
        best(print, Kind.WEIGHT) { text, _ -> kilos(weightFirst.find(clean(text))) }?.let { return it }
        if (print.labels.any { it.name.kind == Kind.WEIGHT }) return null // It is there, but not readable.
        return print.loose().flatMap { line -> weightAnywhere.findAll(clean(line)).mapNotNull(::kilos) }.distinct().singleOrNull()
    }

    private fun kilos(match: MatchResult?): Double? {
        val (before, number, after) = match?.destructured ?: return null
        val unit = after.ifEmpty { before }
        // "05" is 0.5 with its dot lost. Taking it as 5 would be ten times too heavy.
        if (number.length > 1 && number[0] == '0' && number[1].isDigit()) return null
        val value = if (Regex("""\d{1,3}(,\d{3})+""").matches(number)) number.replace(",", "").toDouble()
        else number.replace(',', '.').toDouble()
        val grams = if (unit.isEmpty()) value >= 50 && '.' !in number else unit.startsWith("g")
        return (if (grams) value / 1000 else value).takeIf { it > 0 && it <= 100 }
    }

    // ── Tracking number ──

    private val trackingShape = Regex("""[A-Z]{0,4}-?\d{7,18}|[A-Z]{1,4}\d{0,3}-\d{5,16}""")
    private val phone = Regex("""(?:0|92|0092)?3\d{9}""")
    private val typical = Regex("""[A-Z]{2}\d{8,12}|\d{10,16}""")

    private fun tracking(print: Print, codes: List<SlipCode>): String? {
        val named = print.labels.filter { it.name.kind == Kind.TRACKING }.flatMap { label ->
            print.valuesOf(label).mapNotNull(::trackingFirst).take(1).map { label.name.rank to it }.toList()
        }
        val others = print.labels.filter { it.name.kind == Kind.OTHER }
            .mapNotNull { print.valuesOf(it).first().let(::trackingFirst) }.toSet()
        val inPrint = print.lines.joinToString("\n") { line -> line.joinToString("") { it.text.uppercase() } }

        val fromCodes = codes.map { it to it.text.trim().uppercase() }
            .filter { (_, text) -> trackingShape.matches(text) && !phone.matches(text) }
            .map { (code, text) ->
                var points = if (code.bars) 20 else 0
                if (named.any { it.second == text }) points += 100
                if (text in others) points -= 60
                if (typical.matches(text)) points += 15
                if (text in inPrint) points += 10
                Triple(points, code.box.width, text)
            }
            .sortedWith(compareByDescending<Triple<Int, Float, String>> { it.first }.thenByDescending { it.second })
        fromCodes.firstOrNull()?.let { return it.third }

        val top = named.maxOfOrNull { it.first } ?: return null
        return agreed(named.filter { it.first == top }.map { it.second })
    }

    /** The number a text starts with. Digits are often printed in groups, "1234 5678 9012". */
    private fun trackingFirst(text: String): String? {
        val words = text.uppercase().trim(' ', ':', ';', '.', '#', '-', '=').split(Regex("""\s+"""))
        val groups = words.takeWhile { word -> word.length >= 2 && word.all { it.isDigit() } }
        val together = groups.joinToString("")
        val candidates = listOf(words.first(), together, words.take(2).joinToString("")).map(::digitsFixed)
        return candidates.firstOrNull { trackingShape.matches(it) && !phone.matches(it) }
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
