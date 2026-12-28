package com.balencio.app.ui.scan

import android.graphics.Bitmap
import android.graphics.Point
import android.graphics.Rect
import android.media.Image
import com.balencio.app.data.slip.SlipBox
import com.balencio.app.data.slip.SlipPage
import com.balencio.app.data.slip.SlipPoint
import com.balencio.app.data.slip.SlipSeen
import com.balencio.app.data.slip.straight
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.Closeable
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

/** A picture, and how far it has to be turned clockwise to be upright. */
sealed class SlipPicture(val turn: Int) {
    class Photo(val bitmap: Bitmap, turn: Int) : SlipPicture(turn)
    class Frame(val image: Image, turn: Int) : SlipPicture(turn)
}

/** Sees the words and barcodes in a picture. */
interface SlipEyes : Closeable {
    /** [area] is the part of the upright picture to look at, or all of it. */
    suspend fun look(picture: SlipPicture, area: SlipBox? = null): SlipPage

    companion object {
        /** Tests put their own here, because reading a picture only works on a phone. */
        var open: () -> SlipEyes = ::PhoneEyes
    }
}

/** Google's reader, packed inside the app, so nothing leaves the phone. */
private class PhoneEyes : SlipEyes {
    private val words = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    private val bars = BarcodeScanning.getClient(
        BarcodeScannerOptions.Builder().setBarcodeFormats(
            Barcode.FORMAT_CODE_128, Barcode.FORMAT_CODE_39, Barcode.FORMAT_CODE_93, Barcode.FORMAT_CODABAR,
            Barcode.FORMAT_ITF, Barcode.FORMAT_QR_CODE, Barcode.FORMAT_DATA_MATRIX, Barcode.FORMAT_PDF417
        ).build()
    )
    private val square = setOf(Barcode.FORMAT_QR_CODE, Barcode.FORMAT_DATA_MATRIX)

    override suspend fun look(picture: SlipPicture, area: SlipBox?): SlipPage {
        val image = when (picture) {
            is SlipPicture.Photo -> InputImage.fromBitmap(picture.bitmap, picture.turn)
            is SlipPicture.Frame -> InputImage.fromMediaImage(picture.image, picture.turn)
        }
        // Both start now and run side by side. If one fails, the other still counts.
        val seeingWords = words.process(image)
        val seeingBars = bars.process(image)
        val lines = seeingWords.done()?.textBlocks.orEmpty().flatMap { it.lines }.map { line ->
            line.elements.mapNotNull { word -> corners(word.cornerPoints, word.boundingBox)?.let { SlipSeen(word.text, it) } }
        }
        val codes = seeingBars.done().orEmpty().mapNotNull { code ->
            val text = code.rawValue ?: return@mapNotNull null
            corners(code.cornerPoints, code.boundingBox)?.let { SlipSeen(text, it, code.format !in square) }
        }
        return straight(lines, codes, area)
    }

    override fun close() {
        words.close()
        bars.close()
    }

    private fun corners(points: Array<Point>?, box: Rect?): List<SlipPoint>? = when {
        points?.size == 4 -> points.map { SlipPoint(it.x.toFloat(), it.y.toFloat()) }
        box != null -> listOf(box.left to box.top, box.right to box.top, box.right to box.bottom, box.left to box.bottom)
            .map { (x, y) -> SlipPoint(x.toFloat(), y.toFloat()) }
        else -> null
    }

    /** Cannot be cut short on purpose: the picture must stay open until the reader has let go of it. */
    private suspend fun <T> Task<T>.done(): T? = suspendCoroutine { next ->
        addOnCompleteListener({ it.run() }) { next.resume(if (it.isSuccessful) it.result else null) }
    }
}
