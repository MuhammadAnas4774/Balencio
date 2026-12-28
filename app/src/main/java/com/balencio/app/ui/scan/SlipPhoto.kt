package com.balencio.app.ui.scan

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import com.balencio.app.data.slip.SlipDetails
import com.balencio.app.data.slip.SlipReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

/** Reads a slip from a photo already on the phone. */
object SlipPhoto {
    /** Big enough for small print. The largest photos would not fit in memory at full size. */
    private const val LONGEST = 3600

    /** Empty when the photo cannot be opened or nothing on it can be read. */
    suspend fun read(context: Context, photo: Uri): SlipDetails = withContext(Dispatchers.Default) {
        val (bitmap, turn) = open(context, photo) ?: return@withContext SlipDetails()
        SlipEyes.open().use { eyes ->
            var best = SlipDetails()
            // A photo can be sideways without saying so. Codes are read either way, but words are not.
            for (more in listOf(0, 90, 270, 180)) {
                val page = eyes.look(SlipPicture.Photo(bitmap, (turn + more) % 360))
                val details = SlipReader.read(page)
                if (details.found > best.found || (details.several && best.found == 0)) best = details
                if (SlipReader.isUpright(page)) break
            }
            best
        }
    }

    private suspend fun open(context: Context, photo: Uri): Pair<Bitmap, Int>? = withContext(Dispatchers.IO) {
        val files = context.contentResolver
        try {
            val size = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            files.openInputStream(photo)?.use { BitmapFactory.decodeStream(it, null, size) }
            val smaller = BitmapFactory.Options().apply { inSampleSize = shrink(maxOf(size.outWidth, size.outHeight)) }
            val bitmap = files.openInputStream(photo)?.use { BitmapFactory.decodeStream(it, null, smaller) }
            val turn = files.openInputStream(photo)?.use { ExifInterface(it).rotationDegrees }
            bitmap?.let { it to (turn ?: 0) }
        } catch (e: IOException) {
            null
        } catch (e: SecurityException) {
            null // The photo was taken away again, for example by an app that has since closed.
        } catch (e: OutOfMemoryError) {
            null
        }
    }

    /** How many times smaller to open a photo whose long side is [longest]. */
    fun shrink(longest: Int): Int {
        var times = 1
        while (longest / times > LONGEST) times *= 2
        return times
    }
}
