package com.balencio.app.lab

import android.graphics.BitmapFactory
import android.os.Bundle
import android.util.Log
import android.view.Gravity
import android.widget.FrameLayout
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.balencio.app.R
import com.balencio.app.data.slip.SlipReader
import com.balencio.app.ui.art.BalanceScene
import com.balencio.app.ui.art.DeliveryScene
import com.balencio.app.ui.art.ShopScene
import com.balencio.app.ui.art.Sprite
import com.balencio.app.ui.auth.WelcomeFragment
import com.balencio.app.ui.kit.FullScreenActivity
import com.balencio.app.ui.scan.SlipEyes
import com.balencio.app.ui.scan.SlipPicture
import kotlinx.coroutines.launch
import java.io.File
import kotlin.system.measureTimeMillis

/**
 * One drawing on an empty page, for measuring. From the computer:
 * adb shell am start -n com.balencio.app/.lab.LabActivity --es scene shop --ez keep false
 *
 * Or reads a slip from the app's own files, to see what the phone makes of it. Look for "SlipLab" in logcat:
 * adb shell am start -n com.balencio.app/.lab.LabActivity --es slip made_up.png
 */
class LabActivity : FullScreenActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        intent.getStringExtra("slip")?.let { return readSlip(File(filesDir, it)) }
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

    private fun readSlip(file: File) {
        lifecycleScope.launch {
            val picture = SlipPicture.Photo(BitmapFactory.decodeFile(file.path), 0)
            SlipEyes.open().use { eyes ->
                val page = eyes.look(picture)
                for (line in page.lines) Log.i("SlipLab", line.joinToString(" ") { it.text })
                for (code in page.codes) Log.i("SlipLab", "code ${code.text} bars=${code.bars}")
                Log.i("SlipLab", "${file.name}: ${SlipReader.read(page)}")
                val times = List(5) { measureTimeMillis { eyes.look(picture) } }
                Log.i("SlipLab", "${file.name}: $times ms")
            }
            finish()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        Sprite.keepThem = true
    }
}
