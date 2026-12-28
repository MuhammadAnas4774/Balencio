package com.balencio.app.data.slip

import kotlin.math.cos
import kotlin.math.sin

private const val WIDE = 10f
private const val TALL = 20f
private const val ROW = 30f

/**
 * A made-up slip, typed the way it looks. Three spaces or more is a new column, which a phone reads as a
 * separate line. Never paste a real slip here: this repository is public.
 */
fun slip(text: String, vararg codes: SlipCode): SlipPage {
    val lines = ArrayList<List<SlipWord>>()
    text.trimIndent().lines().forEachIndexed { row, line ->
        Regex("""\S+(?: {1,2}\S+)*""").findAll(line).forEach { column ->
            lines += Regex("""\S+""").findAll(column.value).map { word ->
                val left = (column.range.first + word.range.first) * WIDE
                SlipWord(word.value, SlipBox(left, row * ROW, left + word.value.length * WIDE, row * ROW + TALL))
            }.toList()
        }
    }
    return SlipPage(lines, codes.toList())
}

fun bars(text: String, width: Float = 300f) = SlipCode(text, true, SlipBox(0f, 0f, width, 50f))
fun square(text: String) = SlipCode(text, false, SlipBox(0f, 0f, 80f, 80f))

/** The same slip, seen by a camera held at an angle, then set straight again. */
fun SlipPage.seen(degrees: Int = 0, area: SlipBox? = null): SlipPage {
    val c = cos(Math.toRadians(degrees.toDouble()))
    val s = sin(Math.toRadians(degrees.toDouble()))
    fun corners(b: SlipBox) = listOf(b.left to b.top, b.right to b.top, b.right to b.bottom, b.left to b.bottom)
        .map { (x, y) -> SlipPoint((x * c - y * s).toFloat(), (x * s + y * c).toFloat()) }
    return straight(
        lines.map { line -> line.map { SlipSeen(it.text, corners(it.box)) } },
        codes.map { SlipSeen(it.text, corners(it.box), it.bars) }, area
    )
}

/**
 * A made-up slip that was drawn, spoiled like a hurried photo, and read by a real text reader, mistakes
 * and all. Each line of the file is one word: left, top, width, height, word. Two dashes start a new line.
 */
fun readSlip(name: String, vararg codes: SlipCode): SlipPage {
    val text = SlipPage::class.java.getResource("/slips/$name.txt")!!.readText()
    val lines = text.split("--\n").map { line ->
        line.lines().filter { it.isNotEmpty() }.map { row ->
            val (left, top, width, height, word) = row.split("\t")
            SlipWord(word, SlipBox(left.toFloat(), top.toFloat(), left.toFloat() + width.toFloat(), top.toFloat() + height.toFloat()))
        }
    }
    return SlipPage(lines.filter { it.isNotEmpty() }, codes.toList())
}
