package com.balencio.app.lab

import android.os.Bundle
import android.view.Gravity
import android.widget.FrameLayout
import androidx.core.content.ContextCompat
import com.balencio.app.R
import com.balencio.app.ui.art.BalanceScene
import com.balencio.app.ui.art.DeliveryScene
import com.balencio.app.ui.art.ShopScene
import com.balencio.app.ui.art.Sprite
import com.balencio.app.ui.auth.WelcomeFragment
import com.balencio.app.ui.kit.FullScreenActivity

/**
 * One drawing on an empty page, for measuring. From the computer:
 * adb shell am start -n com.balencio.app/.lab.LabActivity --es scene shop --ez keep false
 */
class LabActivity : FullScreenActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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

    override fun onDestroy() {
        super.onDestroy()
        Sprite.keepThem = true
    }
}
