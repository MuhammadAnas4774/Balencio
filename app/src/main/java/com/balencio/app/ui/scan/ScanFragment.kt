package com.balencio.app.ui.scan

import android.Manifest.permission.CAMERA
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Size
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageProxy
import androidx.camera.core.TorchState
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.lifecycleScope
import com.balencio.app.R
import com.balencio.app.data.model.Courier
import com.balencio.app.data.slip.SlipBox
import com.balencio.app.data.slip.SlipDetails
import com.balencio.app.data.slip.SlipReader
import com.balencio.app.data.slip.SlipVotes
import com.balencio.app.data.slip.turned
import com.balencio.app.databinding.FragmentScanBinding
import com.balencio.app.ui.kit.Money
import com.balencio.app.ui.kit.Motion
import com.balencio.app.ui.kit.nav
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ExecutionException

class ScanViewModel : ViewModel() {
    private val eyes = SlipEyes.open()
    private val votes = SlipVotes()
    private val _found = MutableLiveData(SlipDetails())
    /** What enough looks have agreed on so far. */
    val found: LiveData<SlipDetails> = _found

    private var severalLooks = 0
    private val _several = MutableLiveData(false)
    /** More than one slip is in view, so there is no telling which is meant. */
    val several: LiveData<Boolean> = _several

    suspend fun look(picture: SlipPicture, area: SlipBox?) {
        val page = eyes.look(picture, area)
        add(withContext(Dispatchers.Default) { SlipReader.read(page) })
    }

    fun add(look: SlipDetails) {
        val now = votes.add(look)
        if (now != _found.value) _found.value = now
        severalLooks = if (look.several) severalLooks + 1 else 0
        if (_several.value != severalLooks > 1) _several.value = severalLooks > 1
    }

    override fun onCleared() = eyes.close()
}

/** Reads a courier slip through the camera, and hands what it found back to the parcel form. */
class ScanFragment : Fragment(R.layout.fragment_scan) {

    private val vm: ScanViewModel by viewModels()
    private var binding: FragmentScanBinding? = null
    private val b get() = binding!!
    private var camera: LifecycleCameraController? = null
    private var leaving = false
    private var slow = false

    private val ask = registerForActivityResult(RequestPermission()) { if (binding != null) begin() }
    private val isAllowed get() = ContextCompat.checkSelfPermission(requireContext(), CAMERA) == PackageManager.PERMISSION_GRANTED

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding = FragmentScanBinding.bind(view)
        leaving = false
        slow = false
        view.keepScreenOn = true
        b.tracking.label.setText(R.string.tracking_number)
        // Room for 15 digits on one line, which are easier to compare with the slip than two.
        b.tracking.value.maxWidth = (230 * resources.displayMetrics.density).toInt()
        b.price.label.setText(R.string.customer_pays)
        b.weight.label.setText(R.string.weight)
        b.header.action.isVisible = false
        b.header.action.setOnClickListener { camera?.run { enableTorch(torchState.value != TorchState.ON) } }
        b.use.setOnClickListener { finish() }

        vm.found.observe(viewLifecycleOwner) { found ->
            show(b.tracking.value, found.tracking, 24f)
            show(b.price.value, found.price?.let(Money::rs))
            // Some slips have no weight on them at all. Then there is nothing more to wait for.
            if (found.kg == 0.0) show(b.weight.value, getString(R.string.not_on_slip), 20f)
            else show(b.weight.value, found.kg?.let { getString(R.string.kilos, Money.weight(it)) })
            b.use.isEnabled = found.found > 0
            if (found.isWhole) allFound()
        }
        vm.several.observe(viewLifecycleOwner) { hint() }
        if (savedInstanceState == null && !isAllowed) ask.launch(CAMERA)
    }

    // Also after coming back from the phone's settings, where the camera may just have been allowed.
    override fun onResume() {
        super.onResume()
        begin()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        camera = null
        binding = null
    }

    private fun begin() {
        if (!isAllowed) return block(R.string.camera_ask, R.string.camera_ask_text, R.string.camera_allow, ::askAgain)
        if (camera != null) return
        b.blocked.isVisible = false
        val context = requireContext()
        val main = ContextCompat.getMainExecutor(context)
        val scope = viewLifecycleOwner.lifecycleScope
        val controller = LifecycleCameraController(context)
        camera = controller
        controller.setEnabledUseCases(CameraController.IMAGE_ANALYSIS)
        // Small print needs this many dots. It is given the way the phone is held.
        val side = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        controller.imageAnalysisTargetSize = CameraController.OutputSize(if (side) Size(1920, 1440) else Size(1440, 1920))
        controller.setImageAnalysisAnalyzer(main) { frame ->
            scope.launch { look(frame) }.invokeOnCompletion { frame.close() }
        }
        controller.torchState.observe(viewLifecycleOwner) { light ->
            b.header.action.contentDescription = getString(if (light == TorchState.ON) R.string.light_off else R.string.light_on)
            (b.header.action as ImageView).imageTintList =
                ContextCompat.getColorStateList(context, if (light == TorchState.ON) R.color.peach_400 else R.color.surface_0)
        }
        controller.initializationFuture.addListener({
            if (binding == null || camera !== controller) return@addListener
            val works = try {
                controller.initializationFuture.get()
                controller.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)
            } catch (e: ExecutionException) { false } catch (e: IllegalStateException) { false }
            if (!works) return@addListener broken()
            controller.bindToLifecycle(viewLifecycleOwner)
            b.preview.controller = controller
            b.header.action.isVisible = context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)
        }, main)
        scope.launch {
            delay(SLOW)
            slow = true
            hint()
        }
    }

    private fun hint() = b.hint.setText(
        when {
            vm.several.value == true -> R.string.scan_several
            slow && vm.found.value?.isWhole != true -> R.string.scan_slow
            else -> R.string.scan_hold
        }
    )

    @OptIn(ExperimentalGetImage::class)
    private suspend fun look(frame: ImageProxy) {
        val picture = frame.image ?: return
        if (leaving) return
        val turn = frame.imageInfo.rotationDegrees
        // The camera sees more than the screen shows. Only what is on screen counts.
        val shown = frame.cropRect.run { SlipBox(left.toFloat(), top.toFloat(), right.toFloat(), bottom.toFloat()) }
        vm.look(SlipPicture.Frame(picture, turn), shown.turned(turn, frame.width, frame.height))
    }

    private fun show(view: TextView, text: String?, size: Float = 28f) {
        val words = text ?: getString(R.string.looking)
        if (view.text.toString() == words) return
        view.text = words
        view.textSize = if (text == null) 20f else size
        view.alpha = if (text == null) 0.75f else 1f
        if (text != null) Motion.press(view)
    }

    /** A moment to see the numbers, then back to the form by itself. */
    private fun allFound() {
        if (b.frame.isFound) return
        b.frame.isFound = true
        b.root.performHapticFeedback(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM
            else HapticFeedbackConstants.VIRTUAL_KEY
        )
        viewLifecycleOwner.lifecycleScope.launch { delay(LOOK); finish() }
    }

    private fun finish() {
        val found = vm.found.value ?: return
        if (leaving || found.found == 0) return
        leaving = true
        parentFragmentManager.setFragmentResult(
            RESULT, bundleOf("tracking" to found.tracking, "price" to found.price, "kg" to found.kg, "courier" to found.courier?.label)
        )
        nav.popBackStack(R.id.scanFragment, true)
    }

    private fun block(title: Int, text: Int, button: Int, action: () -> Unit) {
        b.blocked.isVisible = true
        b.blockedNote.gravity = Gravity.CENTER
        b.blockedNote.show(getString(title), getString(text), getString(button), action)
    }

    private fun broken() = block(R.string.camera_broken, R.string.camera_broken_text, R.string.try_again) {
        camera = null
        begin()
    }

    /** After two refusals Android stops asking, and only the phone's settings can allow it. */
    private fun askAgain() {
        if (shouldShowRequestPermissionRationale(CAMERA)) return ask.launch(CAMERA)
        try {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", requireContext().packageName, null)))
        } catch (e: ActivityNotFoundException) {
            ask.launch(CAMERA)
        }
    }

    companion object {
        const val RESULT = "slip"
        private const val SLOW = 9000L
        private const val LOOK = 750L

        @Suppress("DEPRECATION")
        fun details(result: Bundle) = SlipDetails(
            result.getString("tracking"), result.get("price") as Double?, result.get("kg") as Double?,
            Courier.named(result.getString("courier"))
        )
    }
}
