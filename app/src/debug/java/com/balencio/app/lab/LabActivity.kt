package com.balencio.app.lab

import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.Gravity
import android.widget.FrameLayout
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.balencio.app.R
import com.balencio.app.data.slip.SlipDetails
import com.balencio.app.ui.art.BalanceScene
import com.balencio.app.ui.art.DeliveryScene
import com.balencio.app.ui.art.ShopScene
import com.balencio.app.ui.art.Sprite
import com.balencio.app.ui.auth.WelcomeFragment
import com.balencio.app.ui.kit.FullScreenActivity
import com.balencio.app.ui.scan.SlipEyes
import com.balencio.app.ui.scan.SlipPhoto
import com.balencio.app.ui.scan.SlipPicture
import kotlinx.coroutines.launch
import java.io.File
import kotlin.system.measureTimeMillis

/**
 * One drawing on an empty page, for measuring. From the computer:
 * adb shell am start -n com.balencio.app/.lab.LabActivity --es scene shop --ez keep false
 *
 * Or reads every picture in a folder of the app's own files, the way Choose photo does. Look for "SlipLab" in
 * logcat. "words" also lists all that was read, so use it on made-up slips only:
 * adb shell am start -n com.balencio.app/.lab.LabActivity --es slips folder --ez words true
 */
class LabActivity : FullScreenActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        intent.getStringExtra("slips")?.let { return readSlips(File(filesDir, it), intent.getBooleanExtra("words", false)) }
        if (intent.getStringExtra("scene") == "welcome") {
            supportFragmentManager.beginTransaction().replace(android.R.id.content, WelcomeFragment()).commit()
            return
        }
        Sprite.keepThem = intent.getBooleanExtra("keep", true)
        val scene = when (intent.getStringExtra("scene")) {
            "shop" -> ShopScene(this)
            "balance" -> BalanceScene(this)
            else -> DeliveryScene(this)
        }
        setContentView(FrameLayout(this).apply {
            setBackgroundColor(ContextCompat.getColor(context, R.color.surface_50))
            addView(scene, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER))
        })
    }

    private fun readSlips(folder: File, words: Boolean) {
        lifecycleScope.launch {
            for (file in folder.listFiles().orEmpty().sortedBy { it.name }) {
                var read: SlipDetails
                val ms = measureTimeMillis { read = SlipPhoto.read(this@LabActivity, Uri.fromFile(file)) }
                Log.i("SlipLab", "${file.name} in $ms ms: $read")
                if (words) SlipEyes.open().use { eyes ->
                    val (picture, turn) = SlipPhoto.open(this@LabActivity, Uri.fromFile(file)) ?: return@use
                    val page = eyes.look(SlipPicture.Photo(picture, turn))
                    for (line in page.lines) Log.i("SlipLab", "   " + line[0].box.run { "${left.toInt()},${top.toInt()} high ${height.toInt()}: " } + line.joinToString(" ") { it.text })
                    for (code in page.codes) Log.i("SlipLab", "   code ${code.text}")
                }
            }
            Log.i("SlipLab", "done")
            finish()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        Sprite.keepThem = true
    }
}
