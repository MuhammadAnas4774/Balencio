package com.balencio.app.data.slip

import com.balencio.app.data.model.Courier
import kotlin.math.hypot

/** A word, or a barcode, and where it is in the picture. */
data class SlipBox(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    val height get() = bottom - top
    val width get() = right - left
    val middle get() = (top + bottom) / 2
    val centre get() = (left + right) / 2

    fun with(other: SlipBox) = SlipBox(
        minOf(left, other.left), minOf(top, other.top), maxOf(right, other.right), maxOf(bottom, other.bottom)
    )
}

data class SlipWord(val text: String, val box: SlipBox)

/** [bars] is true for the long kind and false for the square kind, which often holds a web address. */
data class SlipCode(val text: String, val bars: Boolean, val box: SlipBox)

/** Everything seen in one picture, set straight: lines of words, and barcodes. */
data class SlipPage(val lines: List<List<SlipWord>>, val codes: List<SlipCode>)

data class SlipPoint(val x: Float, val y: Float)

/** Something as the camera sees it, perhaps tilted. [corners] go round from the top left of the words. */
class SlipSeen(val text: String, val corners: List<SlipPoint>, val bars: Boolean = false) {
    fun isIn(area: SlipBox): Boolean {
        val x = corners.map { it.x }.average()
        val y = corners.map { it.y }.average()
        return x >= area.left && x <= area.right && y >= area.top && y <= area.bottom
    }
}

/**
 * Turns what was seen so that the words run level, because "beside" and "under" mean nothing on a tilted
 * slip. Only what is inside [area] counts, so another slip lying next to this one is left alone.
 */
fun straight(lines: List<List<SlipSeen>>, codes: List<SlipSeen>, area: SlipBox? = null): SlipPage {
    val near = lines.map { line -> line.filter { area == null || it.isIn(area) } }.filter { it.isNotEmpty() }
    // The long words say most about the tilt, and adding them up gives them the most weight.
    var along = 0.0
    var down = 0.0
    for (word in near.flatten()) {
        along += word.corners[1].x - word.corners[0].x
        down += word.corners[1].y - word.corners[0].y
    }
    val length = hypot(along, down)
    val cos = if (length == 0.0) 1.0 else along / length
    val sin = if (length == 0.0) 0.0 else down / length
    fun box(seen: SlipSeen): SlipBox {
        val x = seen.corners.map { (it.x * cos + it.y * sin).toFloat() }
        val y = seen.corners.map { (it.y * cos - it.x * sin).toFloat() }
        return SlipBox(x.min(), y.min(), x.max(), y.max())
    }
    return SlipPage(
        near.map { line -> line.map { SlipWord(it.text, box(it)) } },
        codes.filter { area == null || it.isIn(area) }.map { SlipCode(it.text, it.bars, box(it)) }
    )
}

/** Where this part of a [wide] by [high] picture ends up when the picture is turned clockwise. */
fun SlipBox.turned(degrees: Int, wide: Int, high: Int): SlipBox = when (degrees) {
    90 -> SlipBox(high - bottom, left, high - top, right)
    180 -> SlipBox(wide - right, high - bottom, wide - left, high - top)
    270 -> SlipBox(top, wide - right, bottom, wide - left)
    else -> this
}

/**
 * What a parcel needs from its slip. Null is "could not tell". A price or weight of 0 is different: it was
 * read, and the slip has nothing useful there. PostEx, for one, never prints a weight. Both are left for the
 * person to fill in. [several] means more than one slip was seen, so nothing was taken from any of them.
 */
data class SlipDetails(
    val tracking: String? = null, val price: Double? = null, val kg: Double? = null,
    val courier: Courier? = null, val several: Boolean = false
) {
    val found get() = listOfNotNull(tracking, price, kg).size
    /** There is nothing more to look for. */
    val isWhole get() = found == 3
}
