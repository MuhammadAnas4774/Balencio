package com.balencio.app.ui.shops

import android.app.Application
import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.balencio.app.R
import com.balencio.app.data.model.Shop
import com.balencio.app.databinding.FragmentShopFormBinding
import com.balencio.app.ui.kit.FormViewModel
import com.balencio.app.ui.kit.Money
import com.balencio.app.ui.kit.askBeforeLeaving
import com.balencio.app.ui.kit.bindForm
import com.balencio.app.ui.kit.nav
import com.balencio.app.ui.kit.snack
import kotlinx.coroutines.launch

class ShopFormViewModel(app: Application, private val state: SavedStateHandle) : FormViewModel(app) {
    private val shopId: Long = state["shopId"] ?: -1L
    val isEdit = shopId != -1L
    private val _original = MutableLiveData<Shop>()
    val original: LiveData<Shop> = _original
    var before: String?
        get() = state["before"]
        set(value) { state["before"] = value }

    init { if (isEdit) viewModelScope.launch { _original.value = repos.shops.find(shopId) } }

    fun save(name: String, phone: String, account: String, alreadyOwed: Double) = saveOnce {
        val base = _original.value ?: Shop(userId = repos.userId, shopName = "", phoneNumber = "", accountNumber = "")
        repos.shops.save(base.copy(shopName = name, phoneNumber = phone, accountNumber = account), alreadyOwed)
    }
}

class ShopFormFragment : Fragment(R.layout.fragment_shop_form) {

    private val vm: ShopFormViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentShopFormBinding.bind(view)
        fun typed() = listOf(b.name, b.phone, b.account, b.owed).map { it.text }.toString()

        b.header.title = getString(if (vm.isEdit) R.string.edit_shop else R.string.new_shop)
        b.owed.isVisible = !vm.isEdit
        b.save.setText(if (vm.isEdit) R.string.save_changes else R.string.save_shop)
        askBeforeLeaving { vm.before != null && vm.before != typed() }

        if (vm.before == null) {
            if (!vm.isEdit) vm.before = typed()
            else vm.original.observe(viewLifecycleOwner) { shop ->
                if (vm.before != null) return@observe
                b.name.text = shop.shopName
                b.phone.text = shop.phoneNumber
                b.account.text = shop.accountNumber
                vm.before = typed()
            }
        }

        b.save.setOnClickListener {
            val owed = b.owed.text.trim()
            if (owed.isNotEmpty() && Money.parse(owed) == null) b.owed.fail(getString(R.string.type_number))
            if (b.name.text.isBlank()) b.name.fail(getString(R.string.type_shop_name))
            if (b.name.error == null && b.owed.error == null) {
                vm.save(b.name.text, b.phone.text, b.account.text, Money.parse(owed) ?: 0.0)
            }
        }
        bindForm(vm, b.save, onDuplicate = { b.name.fail(getString(R.string.shop_name_used)) }) {
            snack(if (vm.isEdit) R.string.changes_saved else R.string.shop_saved)
            nav.popBackStack(R.id.shopFormFragment, true)
        }
    }
}
