package com.balencio.app.ui.orders

import android.app.Application
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.map
import androidx.lifecycle.switchMap
import androidx.lifecycle.viewModelScope
import com.balencio.app.R
import com.balencio.app.data.engine.CalcEngine
import com.balencio.app.data.model.DispatchedByType
import com.balencio.app.data.model.Order
import com.balencio.app.data.model.OrderStatus
import com.balencio.app.data.slip.SlipDetails
import com.balencio.app.databinding.FragmentOrderFormBinding
import com.balencio.app.ui.common.ChooseSheet
import com.balencio.app.ui.home.PayeeKind
import com.balencio.app.ui.kit.FormViewModel
import com.balencio.app.ui.kit.Money
import com.balencio.app.ui.kit.Once
import com.balencio.app.ui.kit.askBeforeLeaving
import com.balencio.app.ui.kit.bindForm
import com.balencio.app.ui.kit.isOwed
import com.balencio.app.ui.kit.nav
import com.balencio.app.ui.kit.open
import com.balencio.app.ui.kit.snack
import com.balencio.app.ui.scan.ScanFragment
import com.balencio.app.ui.scan.SlipPhoto
import kotlinx.coroutines.launch

class OrderFormViewModel(app: Application, private val state: SavedStateHandle) : FormViewModel(app) {
    private val orderId: Long = state["orderId"] ?: NEW
    val isEdit = orderId != NEW

    private val _original = MutableLiveData<Order>()
    /** The parcel being changed. */
    val original: LiveData<Order> = _original

    private val _resellerId = state.getLiveData("resellerId", NEW)
    val resellerId: Long? get() = _resellerId.value?.takeIf { it != NEW }
    val resellerName: LiveData<String?> = _resellerId.switchMap { id ->
        repos.resellers.getResellers(repos.userId).map { list -> list.find { it.id == id }?.name }
    }

    /** What the form held when it opened, to tell whether anything was typed. */
    var before: String?
        get() = state["before"]
        set(value) { state["before"] = value }

    init { if (isEdit) viewModelScope.launch { _original.value = repos.orders.find(orderId) } }

    // ── The courier slip ──

    /**
     * What the last slip said: tracking number, price, weight, courier. Empty is "could not read it", and "0"
     * is "read, but the slip has none". Null before any slip.
     */
    var fromSlip: List<String>?
        get() = state.get<Array<String>>("fromSlip")?.toList()
        set(value) { state["fromSlip"] = value?.toTypedArray() }

    private val _readingPhoto = MutableLiveData(false)
    val readingPhoto: LiveData<Boolean> = _readingPhoto
    private val _photoRead = MutableLiveData<Once<SlipDetails>>()
    val photoRead: LiveData<Once<SlipDetails>> = _photoRead
    private val _sameTracking = MutableLiveData<Once<Long>>()
    /** A saved parcel that already has the slip's tracking number. */
    val sameTracking: LiveData<Once<Long>> = _sameTracking

    fun readPhoto(photo: Uri) {
        if (_readingPhoto.value == true) return
        _readingPhoto.value = true
        viewModelScope.launch {
            try { _photoRead.value = Once(SlipPhoto.read(getApplication(), photo)) } finally { _readingPhoto.value = false }
        }
    }

    fun lookForSame(tracking: String) {
        viewModelScope.launch { repos.orders.findSame(repos.userId, tracking)?.let { _sameTracking.value = Once(it) } }
    }

    fun chooseReseller(id: Long) { _resellerId.value = id }

    fun build(tracking: String, courier: String?, byReseller: Boolean, price: Double, kg: Double, yours: Double?, date: Long): Order {
        val base = _original.value ?: Order(userId = repos.userId, trackingId = tracking, weightKg = kg, parcelAmount = price)
        return base.copy(
            trackingId = tracking, courier = courier, weightKg = kg, parcelAmount = price, orderDate = date,
            dispatchedByType = if (byReseller) DispatchedByType.RESELLER else DispatchedByType.SELF,
            resellerId = if (byReseller) resellerId else null, realAmount = if (byReseller) yours else null
        )
    }

    fun save(order: Order) = saveOnce { repos.orders.save(order) }

    companion object { const val NEW = -1L }
}

/** A new parcel, or changes to one. */
class OrderFormFragment : Fragment(R.layout.fragment_order_form) {

    private val vm: OrderFormViewModel by viewModels()
    private var binding: FragmentOrderFormBinding? = null
    private val b get() = binding!!

    private val byReseller get() = b.sender.checkedButtonId == R.id.reseller
    private val slipBoxes get() = listOf(b.tracking, b.price, b.weight)

    // The phone's own picker hands over only the photo chosen, so this needs no permission.
    private val pickPhoto = registerForActivityResult(PickVisualMedia()) { photo -> photo?.let(vm::readPhoto) }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding = FragmentOrderFormBinding.bind(view)
        b.header.title = getString(if (vm.isEdit) R.string.edit_parcel else R.string.new_parcel)
        b.save.setText(if (vm.isEdit) R.string.save_changes else R.string.save_parcel)
        askBeforeLeaving { vm.before != null && vm.before != typed() }
        if (resources.configuration.screenHeightDp < 480) {
            // On its side the phone is too short for a fixed panel, so it goes to the end of the form.
            (b.panel.parent as ViewGroup).removeView(b.panel)
            b.panel.setBackgroundResource(R.drawable.slip_peach)
            b.fields.addView(b.panel, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                topMargin = resources.getDimensionPixelSize(R.dimen.between_sections)
            })
        }

        listOf(b.price, b.weight, b.yours).forEach { it.onChange { update() } }
        b.tracking.onChange { b.openDuplicate.isVisible = false }
        slipBoxes.forEach { it.onChange { markSlip() } }
        b.courier.onChange { markSlip() }
        b.slipButtons.isVisible = !vm.isEdit
        b.scan.isVisible = requireContext().packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
        b.scan.setOnClickListener { open(R.id.scanFragment) }
        b.photo.setOnClickListener { pickPhoto.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) }
        parentFragmentManager.setFragmentResultListener(ScanFragment.RESULT, viewLifecycleOwner) { _, result ->
            useSlip(ScanFragment.details(result))
        }
        vm.readingPhoto.observe(viewLifecycleOwner) { reading ->
            b.scan.isEnabled = !reading
            b.photo.isEnabled = !reading
            b.photo.setText(if (reading) R.string.reading else R.string.choose_photo)
        }
        vm.photoRead.observe(viewLifecycleOwner) { once ->
            val details = once.take() ?: return@observe
            when {
                details.several -> snack(R.string.photo_several)
                details.found == 0 -> snack(R.string.photo_unreadable)
                else -> useSlip(details)
            }
        }
        vm.sameTracking.observe(viewLifecycleOwner) { once -> once.take()?.let(::showDuplicate) }
        b.sender.addOnButtonCheckedListener { _, _, _ -> update() }
        b.who.onPick { open(R.id.chooseSheet, ChooseSheet.args(PayeeKind.RESELLER)) }
        parentFragmentManager.setFragmentResultListener(
            ChooseSheet.resultKey(PayeeKind.RESELLER), viewLifecycleOwner
        ) { _, result -> vm.chooseReseller(result.getLong(ChooseSheet.ID)) }
        vm.resellerName.observe(viewLifecycleOwner) { b.who.text = it.orEmpty(); update() }

        if (savedInstanceState == null && vm.before == null) {
            if (!vm.isEdit) {
                b.sender.check(if (vm.resellerId != null) R.id.reseller else R.id.me)
                vm.before = typed()
            } else vm.original.observe(viewLifecycleOwner) { if (vm.before == null) fill(it) }
        }

        // One last quick tap can still arrive while the saved form is closing.
        b.save.setOnClickListener { if (binding != null) save() }
        bindForm(vm, b.save, onDuplicate = ::showDuplicate) {
            snack(if (vm.isEdit) R.string.changes_saved else R.string.parcel_saved)
            nav.popBackStack(R.id.orderFormFragment, true)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding = null
    }

    // The text comes back after the page does, so the sums have to be done again then.
    override fun onViewStateRestored(savedInstanceState: Bundle?) {
        super.onViewStateRestored(savedInstanceState)
        update()
        markSlip()
    }

    private fun showDuplicate(id: Long) {
        b.tracking.fail(getString(R.string.tracking_used))
        b.openDuplicate.isVisible = true
        b.openDuplicate.setOnClickListener { open(R.id.orderFragment, bundleOf("orderId" to id)) }
    }

    /** Puts what was read into the boxes. What an earlier slip left there goes, so two parcels never mix. */
    private fun useSlip(details: SlipDetails) {
        val read = listOf(
            details.tracking.orEmpty(), details.price?.let(Money::forTyping).orEmpty(), details.kg?.let(Money::weight).orEmpty(),
            details.courier?.label.orEmpty()
        )
        val earlier = vm.fromSlip
        vm.fromSlip = read
        slipBoxes.forEachIndexed { i, box ->
            if (isNumber(read[i])) box.text = read[i]
            else if (earlier != null && box.text == earlier[i]) box.text = ""
        }
        if (details.courier != null) b.courier.courier = details.courier.label
        else if (earlier != null && b.courier.courier == earlier[COURIER]) b.courier.courier = null
        markSlip()
        details.tracking?.let(vm::lookForSame)
    }

    /** Says which numbers came from the slip and which it could not read, until the person changes them. */
    private fun markSlip() {
        val read = vm.fromSlip
        b.slipNote.isVisible = read != null
        if (read == null) return
        slipBoxes.forEachIndexed { i, box ->
            box.note = if (isNumber(read[i]) && box.text == read[i]) getString(R.string.from_slip) else null
        }
        val empty = slipBoxes.map { it.text.isBlank() } + (b.courier.courier == null)
        val names = listOf(R.string.slip_tracking, R.string.slip_price, R.string.slip_weight, R.string.slip_courier).map(::getString)
        val unread = names.filterIndexed { i, _ -> read[i].isEmpty() && empty[i] }
        val gaps = listOfNotNull(
            if (unread.isEmpty()) null else getString(
                R.string.slip_unread,
                if (unread.size == 1) unread[0] else getString(R.string.this_and_that, unread.dropLast(1).joinToString(), unread.last())
            ),
            if (read[PRICE] == NONE && empty[PRICE]) getString(R.string.slip_no_price) else null,
            if (read[WEIGHT] == NONE && empty[WEIGHT]) getString(R.string.slip_no_weight) else null
        )
        b.slipNote.text = if (gaps.isEmpty()) getString(R.string.slip_check) else (gaps + getString(R.string.slip_fill)).joinToString(" ")
    }

    private fun isNumber(read: String) = read.isNotEmpty() && read != NONE

    private fun fill(order: Order) {
        b.tracking.text = order.trackingId
        b.courier.courier = order.courier
        b.price.text = Money.forTyping(order.parcelAmount)
        b.weight.text = Money.weight(order.weightKg)
        b.date.date = order.orderDate
        if (order.dispatchedByType == DispatchedByType.RESELLER) {
            b.sender.check(R.id.reseller)
            b.yours.text = order.realAmount?.let(Money::forTyping).orEmpty()
            order.resellerId?.let(vm::chooseReseller)
        } else b.sender.check(R.id.me)
        vm.before = typed()
    }

    /** The reseller's name is left out: it arrives a moment later and is not typed. */
    private fun typed() = listOf(b.tracking.text, b.courier.courier, byReseller, vm.resellerId, b.price.text, b.weight.text, b.yours.text, b.date.text).toString()

    private fun draft(): Order? {
        val price = b.price.amount ?: return null
        val kg = b.weight.amount?.takeIf { it > 0 } ?: return null
        val yours = if (byReseller) b.yours.amount ?: return null else null
        return vm.build(b.tracking.text, b.courier.courier, byReseller, price, kg, yours, b.date.date)
    }

    /** "You keep", worked out while typing. */
    private fun update() {
        b.resellerPart.isVisible = byReseller
        val order = draft()
        val name = vm.resellerName.value ?: getString(R.string.the_reseller)
        if (order == null) {
            b.totalLabel.setText(R.string.you_keep)
            b.total.text = Money.plain(0.0)
            b.note.setText(if (byReseller) R.string.fill_price_weight_yours else R.string.fill_price_weight)
            return
        }
        // A returned parcel keeps its return; here the question is what the sale itself gives.
        val sale = order.copy(status = OrderStatus.DISPATCHED)
        val net = CalcEngine.yourNetAmount(sale)
        b.totalLabel.setText(if (net < 0) R.string.you_lose else R.string.you_keep)
        b.total.text = Money.plain(kotlin.math.abs(net))
        val profit = CalcEngine.resellerNetProfitOnOrder(sale)
        b.note.text = when {
            byReseller && profit < 0 -> getString(R.string.note_name_loses, name, Money.rs(-profit))
            byReseller -> getString(R.string.note_name_gets, name, Money.rs(profit))
            else -> getString(
                R.string.note_after, Money.rs(CalcEngine.taxAmount(order.parcelAmount, sale.status)),
                Money.rs(CalcEngine.deliveryCharge(order.weightKg))
            )
        }
    }

    private fun save() {
        // From the bottom up, so the first mistake on the page is the one in focus.
        if (byReseller) {
            if (b.yours.amount?.isOwed != true) b.yours.fail(getString(R.string.type_your_price))
            if (vm.resellerId == null) b.who.fail(getString(R.string.choose_reseller))
        }
        if ((b.weight.amount ?: 0.0) <= 0) b.weight.fail(getString(R.string.type_weight))
        if (b.price.amount?.isOwed != true) b.price.fail(getString(R.string.type_price))
        // Parcels from before couriers were asked for can still be changed without one.
        val needsCourier = !vm.isEdit && b.courier.courier == null
        if (needsCourier) b.courier.fail()
        if (b.tracking.text.isBlank()) b.tracking.fail(getString(R.string.type_tracking))
        val fields = listOf(b.tracking, b.price, b.weight) + if (byReseller) listOf(b.who, b.yours) else emptyList()
        if (!needsCourier && fields.all { it.error == null }) draft()?.let(vm::save)
    }

    private companion object {
        const val NONE = "0"
        const val PRICE = 1
        const val WEIGHT = 2
        const val COURIER = 3
    }
}
