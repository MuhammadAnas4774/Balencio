package com.balencio.app

import android.app.Application
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.ViewGroup
import android.widget.Checkable
import android.widget.TextView
import androidx.annotation.IdRes
import androidx.annotation.StringRes
import androidx.navigation.fragment.NavHostFragment
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.balencio.app.data.Repos
import com.balencio.app.data.db.BalencioDatabase
import com.balencio.app.data.db.resellerOrder
import com.balencio.app.data.db.testDb
import com.balencio.app.data.db.user
import com.balencio.app.data.model.Order
import com.balencio.app.data.model.Reseller
import com.balencio.app.data.model.Shop
import com.balencio.app.data.repository.SaveResult
import com.balencio.app.data.repository.SessionManager
import com.balencio.app.ui.MainActivity
import com.balencio.app.ui.kit.FieldView
import com.balencio.app.ui.scan.FakeEyes
import com.balencio.app.ui.scan.SlipEyes
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import java.io.File
import java.util.GregorianCalendar

/** Opens the real app, logged in as Sana with an empty database, and uses it like a person would. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-xhdpi")
abstract class ScreenTest {
    protected val app: Application = ApplicationProvider.getApplicationContext()
    protected val db = testDb()
    protected var me = 0L
    protected val repos: Repos by lazy { Repos(app) }
    protected lateinit var scenario: ActivityScenario<MainActivity>

    @Before fun logIn() {
        newApp()
        BalencioDatabase.use(db)
        me = runBlocking { db.userDao().insert(user()) }
        SessionManager(app).saveSession(me)
        shadowOf(app.packageManager).setSystemFeature(PackageManager.FEATURE_CAMERA_ANY, true)
        SlipEyes.open = { FakeEyes() }
    }

    @After fun closeApp() {
        if (::scenario.isInitialized) scenario.close()
        BalencioDatabase.use(null)
        db.close()
    }

    // ── What is saved ──

    protected fun shop(name: String, owed: Double = 0.0): Long =
        saved { repos.shops.save(Shop(userId = me, shopName = name, phoneNumber = "03001112222", accountNumber = ""), owed) }

    protected fun reseller(name: String): Long =
        saved { repos.resellers.save(Reseller(userId = me, name = name, phoneNumber = "", accountNumber = "", address = "")) }

    protected fun parcel(order: Order): Long = saved { repos.orders.save(order) }
    protected fun hinas(reseller: Long, tracking: String = "TRK-4815") = parcel(resellerOrder(me, reseller, tracking))
    protected fun order(id: Long): Order? = runBlocking { repos.orders.find(id) }
    protected fun now(block: suspend () -> Unit) { runBlocking { block() }; settle() }
    private fun saved(block: suspend () -> SaveResult) = runBlocking { (block() as SaveResult.Saved).id }

    protected fun december(day: Int, hour: Int = 12) = GregorianCalendar(2026, 11, day, hour, 0).timeInMillis

    // ── The app ──

    protected fun start() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        settle()
        assertEquals("the app is logged in as Sana", me, on { Repos(it).userId })
    }

    protected fun <T> on(block: (MainActivity) -> T): T {
        var result: T? = null
        scenario.onActivity { result = block(it) }
        @Suppress("UNCHECKED_CAST") return result as T
    }

    /** The sheet or question on top, or else the screen. */
    protected fun top(): View =
        ShadowDialog.getShownDialogs().lastOrNull { it.isShowing }?.window?.decorView ?: on { it.window.decorView }

    protected fun screen(): String = on {
        val nav = (it.supportFragmentManager.findFragmentById(R.id.main_nav) as NavHostFragment).navController
        app.resources.getResourceEntryName(nav.currentDestination!!.id)
    }

    protected fun <V : View> view(@IdRes id: Int): V =
        top().findViewById<V>(id) ?: throw AssertionError("Nothing called ${app.resources.getResourceEntryName(id)} on ${screen()}")

    protected fun shows(@IdRes id: Int): Boolean = top().findViewById<View>(id)?.isShown == true
    protected fun text(@IdRes id: Int): String = view<TextView>(id).text.plain()
    protected fun word(@StringRes id: Int, vararg args: Any): String = app.getString(id, *args)

    protected fun tap(@IdRes id: Int) = tap(view<View>(id))
    protected fun tap(view: View) {
        assert(view.isShown) { "${view.javaClass.simpleName} is hidden" }
        assert(view.isEnabled) { "${view.javaClass.simpleName} is switched off" }
        assert(view.performClick() || view is Checkable) { "Tapping ${view.javaClass.simpleName} ${(view as? TextView)?.text ?: ""} does nothing" }
        settle()
    }

    /** Taps whatever shows these words, or the thing around it. */
    protected fun tapWords(words: String) {
        var view: View? = top().all().filterIsInstance<TextView>().firstOrNull { it.isShown && it.text.plain() == words }
            ?: throw AssertionError("'$words' is not on screen. There is: ${words()}")
        while (view != null && !view.hasOnClickListeners()) view = view.parent as? View
        tap(view ?: throw AssertionError("'$words' cannot be tapped"))
    }

    /** Amounts use a space that keeps "Rs" beside its number. Here it reads as a normal one. */
    private fun CharSequence.plain() = toString().replace('\u00A0', ' ')

    protected fun words(): List<String> =
        top().all().filterIsInstance<TextView>().filter { it.isShown && it.text.isNotEmpty() }.map { it.text.plain() }.toList()

    protected fun type(@IdRes id: Int, text: String) { view<FieldView>(id).text = text; settle(50) }
    protected fun mistake(@IdRes id: Int): String? = view<FieldView>(id).error?.toString()

    /** Picks from the menu behind the three dots. */
    protected fun menu(@StringRes item: Int) {
        tap(R.id.action)
        tapWords(word(item))
    }

    /** The rows of a list. Its layout knows which ones are only still fading out. */
    protected fun list(@IdRes id: Int = R.id.list): List<View> {
        val rows = view<RecyclerView>(id).layoutManager!!
        return (0 until rows.childCount).map { rows.getChildAt(it)!! }
    }
    protected fun column(@IdRes cell: Int): List<String> = list().map { it.findViewById<TextView>(cell).text.plain() }
    protected fun View.words(@IdRes id: Int): String = findViewById<TextView>(id).text.plain()

    protected fun back() { on { it.onBackPressedDispatcher.onBackPressed() }; settle() }
    protected fun turn() { scenario.recreate(); settle() }

    protected fun assertScreen(name: String) = assertEquals(name, screen())

    /** Checks nothing is cut off, then saves what a person would see, sheets included. */
    protected fun picture(name: String) {
        settle()
        assertNothingCutOff(top())
        on { activity ->
            val screen = activity.window.decorView
            val bitmap = Bitmap.createBitmap(screen.width, screen.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            screen.draw(canvas)
            for (dialog in ShadowDialog.getShownDialogs().filter { it.isShowing }) {
                val decor = dialog.window!!.decorView
                canvas.drawColor(0x99000000.toInt())
                canvas.save()
                canvas.translate((screen.width - decor.width) / 2f, (screen.height - decor.height) / 2f)
                decor.draw(canvas)
                canvas.restore()
            }
            File("build/screens").apply { mkdirs() }.resolve("$name.png").outputStream().use {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
        }
    }

    /** Every button and tappable thing on this screen must have something attached to it. */
    protected fun assertNothingDead() {
        val dead = top().all().filter { it.isShown && it.isClickable && !it.hasOnClickListeners() }
            .filter { it !is ViewGroup && it !is android.widget.EditText }
            .filter { it !is Checkable && (it as? TextView)?.isTextSelectable != true }
            .map { app.resources.runCatching { getResourceEntryName(it.id) }.getOrDefault(it.javaClass.simpleName) }.toList()
        assertEquals("These do nothing when tapped", emptyList<String>(), dead)
    }
}
