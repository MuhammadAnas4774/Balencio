package com.balencio.app.ui.scan

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.provider.Settings
import android.view.View
import android.widget.TextView
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.NavHostFragment
import com.balencio.app.R
import com.balencio.app.ScreenTest
import com.balencio.app.data.db.ownOrder
import com.balencio.app.data.db.watch
import com.balencio.app.data.model.Courier
import com.balencio.app.data.model.OrderFilter
import com.balencio.app.data.slip.SlipDetails
import com.balencio.app.data.slip.SlipPage
import com.balencio.app.data.slip.bars
import com.balencio.app.data.slip.slip
import com.balencio.app.settle
import com.balencio.app.ui.kit.FieldView
import com.balencio.app.waitFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

/** Filling a new parcel from its courier slip, by camera and by photo. */
class ScanTest : ScreenTest() {

    private val whole = SlipDetails("KI7501234567", 2500.0, 0.5, Courier.LEOPARDS)
    private val slipNote get() = text(R.id.slipNote)
    private fun isChosen(chip: Int) = view<com.google.android.material.chip.Chip>(chip).isChecked

    private fun openForm() { start(); tap(R.id.add); tap(R.id.parcel); assertScreen("orderFormFragment") }
    private fun box(id: Int) = view<FieldView>(id)
    private fun boxes() = listOf(R.id.tracking, R.id.price, R.id.weight).map { box(it).text }
    private fun notes() = listOf(R.id.tracking, R.id.price, R.id.weight).map { box(it).note?.toString() }
    private fun allowCamera() = shadowOf(app).grantPermissions(Manifest.permission.CAMERA)
    private fun all() = repos.orders.observeRows(me, OrderFilter()).watch().also { settle() }.last().map { it.order }

    private fun scanPage() = on {
        (it.supportFragmentManager.findFragmentById(R.id.main_nav) as NavHostFragment)
            .childFragmentManager.fragments.filterIsInstance<ScanFragment>().single()
    }

    /** The camera sees this, and then sees it again. */
    private fun see(details: SlipDetails) {
        val fragment = scanPage()
        on { ViewModelProvider(fragment)[ScanViewModel::class.java].run { add(details); add(details) } }
        settle(150)
    }
    private fun row(id: Int) = view<View>(id).findViewById<TextView>(R.id.value).text.toString().replace('\u00A0', ' ')

    /** There is no camera here, so the page says so. This looks at the page as it is with one. */
    private fun withCamera() = on { it.findViewById<View>(R.id.blocked).visibility = View.GONE }

    // ── Camera ──

    @Test fun `scanning fills the three boxes and leaves the rest to the person`() {
        allowCamera(); openForm(); tap(R.id.scan); assertScreen("scanFragment")
        see(whole)
        assertScreen("scanFragment")
        settle(1500)
        assertScreen("orderFormFragment")
        assertEquals(listOf("KI7501234567", "2500", "0.5"), boxes())
        assertEquals(List(3) { word(R.string.from_slip) }, notes())
        assertEquals(word(R.string.slip_check), text(R.id.slipNote))
        assertEquals("2,120", text(R.id.total))
        picture("scan_form_filled")
        assertTrue("nothing is saved by itself", all().isEmpty())
        tap(R.id.reseller); tap(R.id.save)
        assertEquals("the reseller is still asked for", word(R.string.choose_reseller), mistake(R.id.who))
        tap(R.id.me); tap(R.id.save)
        assertEquals(listOf(listOf("KI7501234567", 2500.0, "Leopards")), all().map { listOf(it.trackingId, it.parcelAmount, it.courier) })
    }

    @Test fun `each number shows up as it is read, and what there is can be used`() {
        allowCamera(); openForm(); tap(R.id.scan); withCamera()
        assertEquals(listOf("Looking", "Looking", "Looking"), listOf(R.id.tracking, R.id.price, R.id.weight).map(::row))
        assertFalse(view<View>(R.id.use).isEnabled)
        picture("scan_looking")
        see(SlipDetails("KI7501234567", 2500.0))
        assertEquals(listOf("KI7501234567", "Rs 2,500", "Looking"), listOf(R.id.tracking, R.id.price, R.id.weight).map(::row))
        settle(12000)
        assertEquals(word(R.string.scan_slow), text(R.id.hint))
        picture("scan_two_found")
        assertNothingDead()
        tap(R.id.use)
        assertEquals(listOf("KI7501234567", "2500", ""), boxes())
        assertEquals("Could not read the weight and courier. Fill in what is empty, and check the rest.", slipNote)
        picture("scan_form_missing")
        type(R.id.weight, "1"); tap(R.id.tcs)
        assertEquals(word(R.string.slip_check), text(R.id.slipNote))
        assertNull(notes()[2])
    }

    @Test fun `a second slip leaves nothing of the first behind`() {
        allowCamera(); openForm()
        tap(R.id.scan); see(whole); settle(1500)
        tap(R.id.scan); see(SlipDetails("KI7509999999")); tap(R.id.use)
        assertEquals(listOf("KI7509999999", "", ""), boxes())
        assertEquals("Could not read the price, weight and courier. Fill in what is empty, and check the rest.", slipNote)
        assertFalse("the first slip's courier is gone too", isChosen(R.id.leopards))
    }

    @Test fun `a courier the slip does not say stays as it was chosen`() {
        allowCamera(); openForm(); tap(R.id.mnp)
        tap(R.id.scan); see(SlipDetails("5012345678", 900.0, 1.0)); settle(1500)
        assertTrue(isChosen(R.id.mnp))
        assertEquals(word(R.string.slip_check), slipNote)
    }

    @Test fun `a slip that has no weight on it is not waited for`() {
        allowCamera(); openForm(); tap(R.id.scan); withCamera()
        see(SlipDetails("21040010001234", 1900.0, 0.0, Courier.POSTEX))
        assertEquals("Not on the slip", row(R.id.weight))
        picture("scan_no_weight")
        settle(1500)
        assertScreen("orderFormFragment")
        assertEquals(listOf("21040010001234", "1900", ""), boxes())
        assertTrue(isChosen(R.id.postex))
        assertEquals("This slip has no weight on it. Fill in what is empty, and check the rest.", slipNote)
        picture("scan_form_no_weight")
    }

    @Test fun `a parcel already paid for asks what the customer paid`() {
        allowCamera(); openForm(); tap(R.id.scan)
        see(SlipDetails("779412345678", 0.0, 0.5, Courier.TCS))
        assertEquals("Rs 0", row(R.id.price))
        settle(1500)
        assertEquals(listOf("779412345678", "", "0.5"), boxes())
        assertEquals("This slip has Rs 0 to collect. Fill in what is empty, and check the rest.", slipNote)
        tap(R.id.save)
        assertEquals(word(R.string.type_price), mistake(R.id.price))
    }

    @Test fun `two slips in view asks for one`() {
        allowCamera(); openForm(); tap(R.id.scan); withCamera()
        see(SlipDetails(several = true))
        assertEquals(word(R.string.scan_several), text(R.id.hint))
        picture("scan_several")
        see(SlipDetails("KI7501234567"))
        assertEquals(word(R.string.scan_hold), text(R.id.hint))
    }

    @Test fun `what was typed stays when the slip does not have it`() {
        allowCamera(); openForm(); type(R.id.weight, "3")
        tap(R.id.scan); see(SlipDetails("KI7501234567", 2500.0)); tap(R.id.use)
        assertEquals(listOf("KI7501234567", "2500", "3"), boxes())
        type(R.id.price, "2600")
        assertEquals("a changed number is no longer from the slip", listOf(word(R.string.from_slip), null, null), notes())
    }

    @Test fun `a parcel already saved is pointed out at once`() {
        parcel(ownOrder(me, "KI7501234567"))
        allowCamera(); openForm(); tap(R.id.scan); see(whole); settle(1500)
        assertEquals(word(R.string.tracking_used), mistake(R.id.tracking))
        tap(R.id.openDuplicate)
        assertScreen("orderFragment")
    }

    @Test fun `going back from the camera changes nothing`() {
        allowCamera(); openForm(); type(R.id.tracking, "TRK-1")
        tap(R.id.scan); back()
        assertEquals(listOf("TRK-1", "", ""), boxes())
        assertFalse(shows(R.id.slipNote))
    }

    @Test fun `turning the phone keeps what was read`() {
        allowCamera(); openForm(); tap(R.id.scan); see(SlipDetails("KI7501234567", 2500.0)); turn()
        assertEquals("Rs 2,500", row(R.id.price))
        withCamera(); tap(R.id.use); turn()
        assertEquals(listOf("KI7501234567", "2500", ""), boxes())
        assertEquals(listOf(word(R.string.from_slip), word(R.string.from_slip), null), notes())
        assertTrue(shows(R.id.slipNote))
    }

    @Test fun `refusing the camera says why it is needed and how to allow it`() {
        openForm(); tap(R.id.scan)
        val asked = shadowOf(on<Activity> { it }).lastRequestedPermission
        assertEquals(listOf(Manifest.permission.CAMERA), asked.requestedPermissions.toList())
        on { it.onRequestPermissionsResult(asked.requestCode, asked.requestedPermissions, intArrayOf(PackageManager.PERMISSION_DENIED)) }
        settle()
        assertTrue(word(R.string.camera_ask) in words())
        picture("scan_not_allowed")
        tapWords(word(R.string.camera_allow))
        assertEquals("Android has stopped asking, so it opens the settings", Settings.ACTION_APPLICATION_DETAILS_SETTINGS, shadowOf(app).nextStartedActivity.action)
        tap(view<View>(R.id.blocked).findViewById<View>(R.id.back))
        assertScreen("orderFormFragment")
    }

    @Test fun `a camera that does not open says so`() {
        allowCamera(); openForm(); tap(R.id.scan)
        waitFor("the camera to fail") { word(R.string.camera_broken) in words() }
        assertNothingDead()
        picture("scan_broken")
    }

    @Test fun `a phone without a camera can still choose a photo`() {
        shadowOf(app.packageManager).setSystemFeature(PackageManager.FEATURE_CAMERA_ANY, false)
        openForm()
        assertFalse(shows(R.id.scan)); assertTrue(shows(R.id.photo))
    }

    @Test fun `editing a parcel has no slip buttons`() {
        parcel(ownOrder(me, "TRK-1", price = 3000.0))
        start(); tap(R.id.tabOrders); tap(list().single().findViewById<View>(R.id.slip)); menu(R.string.edit)
        assertFalse(shows(R.id.slipButtons))
    }

    @Config(qualifiers = "w320dp-h568dp-xhdpi")
    @Test fun `the camera page fits a small phone`() = cameraPage("small")

    @Test fun `the camera page fits big text`() { RuntimeEnvironment.setFontScale(1.5f); try { cameraPage("bigtext") } finally { RuntimeEnvironment.setFontScale(1f) } }

    @Config(qualifiers = "w844dp-h390dp-land-xhdpi")
    @Test fun `the camera page fits a phone on its side`() = cameraPage("side")

    private fun cameraPage(name: String) {
        allowCamera(); openForm(); picture("scan_form_$name"); tap(R.id.scan); withCamera()
        see(SlipDetails("502912345678901", 125000.0))
        picture("scan_$name")
        assertTrue("room for the slip", view<View>(R.id.frame).height > 130 * app.resources.displayMetrics.density)
    }

    // ── Photo ──

    private fun choose(photo: ByteArray?, eyes: SlipEyes = FakeEyes()) {
        SlipEyes.open = { eyes }
        val uri = Uri.parse("content://photos/1")
        if (photo != null) shadowOf(app.contentResolver).registerInputStreamSupplier(uri) { ByteArrayInputStream(photo) }
        tap(R.id.photo)
        val asked = shadowOf(on<Activity> { it }).nextStartedActivityForResult
        on { shadowOf(it).receiveResult(asked.intent, Activity.RESULT_OK, Intent().setData(uri)) }
        waitFor("the photo") { view<View>(R.id.photo).isEnabled }
        settle()
    }

    private fun png(wide: Int = 60, high: Int = 40) = ByteArrayOutputStream()
        .also { Bitmap.createBitmap(wide, high, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()

    private val page = slip("Weight: 500 g\nCOD Amount: Rs 2,500", bars("KI7501234567"))

    @Test fun `a photo of several slips fills nothing and says why`() {
        openForm(); choose(png(), FakeEyes { slip("", bars("21040010001234"), bars("21040010005678")) })
        assertTrue(word(R.string.photo_several) in words())
        assertEquals(listOf("", "", ""), boxes())
        picture("photo_several")
    }

    @Test fun `a sideways slip with two long numbers is not taken for two slips`() {
        val codes = arrayOf(bars("21040010001234"), bars("21040010005678"))
        openForm()
        choose(png(), FakeEyes { turn -> slip(if (turn == 270) "PostEx\nOrder Ref: 21040010005678\nAmount: 900/-" else "", *codes) })
        assertEquals(listOf("21040010001234", "900", ""), boxes())
    }

    @Test fun `a sideways photo is still turned when its codes say almost everything`() {
        val codes = arrayOf(bars("779412345678"), bars("RS1300"))
        openForm(); choose(png(), FakeEyes { turn -> if (turn == 90) slip("TCS (Pvt) Ltd\nWeight 0.5\nCOD AMOUNT", *codes) else slip("", *codes) })
        assertEquals(listOf("779412345678", "1300", "0.5"), boxes())
        assertTrue(isChosen(R.id.tcs))
    }

    @Test fun `a chosen photo fills the same boxes`() {
        openForm(); choose(png(), FakeEyes { page })
        assertEquals(listOf("KI7501234567", "2500", "0.5"), boxes())
        assertEquals(word(R.string.choose_photo), text(R.id.photo))
    }

    @Test fun `a sideways photo is turned until its words can be read`() {
        val turns = ArrayList<Int>()
        openForm()
        choose(png(), FakeEyes { turn -> turns += turn; if (turn == 270) page else SlipPage(emptyList(), page.codes) })
        assertEquals(listOf(0, 90, 270), turns)
        assertEquals(listOf("KI7501234567", "2500", "0.5"), boxes())
    }

    @Test fun `a photo that cannot be read changes nothing and says so`() {
        openForm(); type(R.id.tracking, "TRK-1")
        choose(png())
        assertTrue(word(R.string.photo_unreadable) in words())
        choose("not a photo".toByteArray())
        choose(null)
        assertEquals(listOf("TRK-1", "", ""), boxes())
        assertFalse(shows(R.id.slipNote))
    }

    @Test fun `huge photos are opened smaller`() {
        assertEquals(listOf(1, 1, 2, 4, 4), listOf(1600, 3600, 4000, 9248, 12000).map(SlipPhoto::shrink))
        assertEquals("and tiny ones are enlarged", listOf(3f, 3f, 2f, 1f, 1f), listOf(60, 600, 900, 1800, 4000).map(SlipPhoto::enlarge))
    }

    // ── What the app may do ──

    @Test fun `the app asks for the camera and never for the internet`() {
        val info = app.packageManager.getPackageInfo(app.packageName, PackageManager.GET_PERMISSIONS or PackageManager.GET_SERVICES)
        assertEquals(listOf(Manifest.permission.CAMERA), info.requestedPermissions.filter { it.startsWith("android.") })
        assertTrue("nothing that sends usage reports", info.services.orEmpty().none { "datatransport" in it.name })
    }
}
