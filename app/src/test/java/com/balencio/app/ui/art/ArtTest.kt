package com.balencio.app.ui.art

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.ContextThemeWrapper
import android.view.View
import android.view.View.MeasureSpec
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.core.content.ContextCompat
import androidx.test.core.app.ApplicationProvider
import com.balencio.app.R
import com.balencio.app.animationScale
import com.balencio.app.settle
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-xhdpi")
class ArtTest {
    private val context = ContextThemeWrapper(ApplicationProvider.getApplicationContext(), R.style.Theme_Balencio)


    @Before fun noLoops() { SceneView.loops = false }
    @After fun backToNormal() { animationScale(1f); SceneView.loops = false }

    private fun show(scene: SceneView) {
        Robolectric.buildActivity(Activity::class.java).setup().get()
            .setContentView(FrameLayout(context).apply { addView(scene, 400, 400) })
        settle(30)
    }

    private fun SceneView.sized(width: Int) = apply {
        measure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED))
        layout(0, 0, measuredWidth, measuredHeight)
    }

    private fun SceneView.frame(): Bitmap =
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also { draw(Canvas(it)) }

    /** Lays moments side by side, like film, so the movement can be checked by eye. */
    private fun film(name: String, scene: SceneView, width: Int, ground: Int, moments: List<Pair<Int, Float>>) {
        scene.sized(width)
        val strip = Bitmap.createBitmap(width * moments.size, scene.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(strip).apply { drawColor(ContextCompat.getColor(context, ground)) }
        moments.forEachIndexed { i, (ms, turn) ->
            scene.hold(ms, turn)
            canvas.drawBitmap(scene.frame(), (i * width).toFloat(), 0f, null)
        }
        File("build/screens").apply { mkdirs() }.resolve("$name.png").outputStream().use { strip.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun `film of every drawing`() {
        film("film_logo", LogoView(context), 300, R.color.purple_900, listOf(120, 280, 420, 600, 760, 1050).map { it to 0f })
        val page = R.color.surface_50
        film("film_delivery", DeliveryScene(context), 320, page, listOf(250 to 0f, 600 to 0f, 1300 to 0f, 1300 to 0.2f, 1300 to 0.5f, 1300 to 0.88f))
        film("film_shop", ShopScene(context), 320, page, listOf(200 to 0f, 520 to 0f, 850 to 0f, 1080 to 0f, 1250 to 0f, 1450 to 0f))
        film("film_balance", BalanceScene(context), 320, page, listOf(240 to 0f, 450 to 0f, 740 to 0f, 1050 to 0f, 1250 to 0f, 1700 to 0f))
        film("film_parcel", ParcelScene(context), 260, page, listOf(200 to 0f, 330 to 0f, 390 to 0f, 460 to 0f, 900 to 0f, 900 to 0.85f))
    }

    /** Saves every picture of an animation at 25 a second: the entrance, then one turn of the loop. */
    private fun reel(name: String, scene: SceneView, width: Int, ground: Int, entrance: Int, loop: Int, hold: Int) {
        scene.sized(width)
        val folder = File("build/reels/$name").apply { deleteRecursively(); mkdirs() }
        val moments = (0..entrance step 40).map { it to 0f } +
            (if (loop > 0) (0 until loop step 40).map { entrance to it / loop.toFloat() } else (0 until hold step 40).map { entrance to 0f })
        val frame = Bitmap.createBitmap(width, scene.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(frame)
        moments.forEachIndexed { i, (ms, turn) ->
            canvas.drawColor(ContextCompat.getColor(context, ground))
            scene.hold(ms, turn)
            scene.draw(canvas)
            folder.resolve("%03d.png".format(i)).outputStream().use { frame.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    @Test fun `reel of every drawing`() {
        reel("logo", LogoView(context), 400, R.color.purple_900, 1050, 0, 1400)
        reel("delivery", DeliveryScene(context), 480, R.color.surface_50, 1300, 6000, 0)
        reel("shop", ShopScene(context), 480, R.color.surface_50, 1450, 5000, 0)
        reel("balance", BalanceScene(context), 480, R.color.surface_50, 1700, 5200, 0)
        reel("parcel", ParcelScene(context), 400, R.color.surface_50, 900, 4200, 0)
    }

    @Test fun `with animations off the finished picture is there at once and stays still`() {
        animationScale(0f)
        SceneView.loops = true
        for (scene in listOf(LogoView(context), DeliveryScene(context), ShopScene(context), BalanceScene(context), ParcelScene(context))) {
            show(scene)
            assertFalse("${scene.javaClass.simpleName} is moving", scene.isPlaying)
            val picture = scene.frame()
            assertFalse("${scene.javaClass.simpleName} is empty", picture.sameAs(Bitmap.createBitmap(picture.width, picture.height, picture.config)))
        }
    }

    @Test fun `the entrance plays once`() {
        for (scene in listOf(LogoView(context), DeliveryScene(context), ShopScene(context), BalanceScene(context), ParcelScene(context))) {
            show(scene)
            val finished = scene.frame()
            settle(3000)
            assertTrue("${scene.javaClass.simpleName} played again", finished.sameAs(scene.frame()))
            assertFalse(scene.isPlaying)
        }
    }

    @Test fun `the loop runs only while it can be seen`() {
        val scene = BalanceScene(context)
        show(scene)
        assertFalse("the entrance is over", scene.isPlaying)
        SceneView.loops = true
        scene.finish()
        assertTrue(scene.isPlaying)
        scene.visibility = View.INVISIBLE
        assertFalse("hidden", scene.isPlaying)
        scene.visibility = View.VISIBLE
        assertTrue("seen again", scene.isPlaying)
        (scene.parent as ViewGroup).removeView(scene)
        assertFalse("gone", scene.isPlaying)
    }

    @Test fun `there are no picture files in the app`() {
        val pictures = File("src/main").walk().filter { it.extension.lowercase() in setOf("png", "jpg", "jpeg", "webp", "gif") }.map { it.name }.toList()
        assertEquals(emptyList<String>(), pictures)
    }
}
