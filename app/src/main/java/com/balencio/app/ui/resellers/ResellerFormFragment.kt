package com.balencio.app.ui.resellers

import android.app.Application
import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.balencio.app.R
import com.balencio.app.data.model.Reseller
import com.balencio.app.databinding.FragmentResellerFormBinding
import com.balencio.app.ui.kit.FormViewModel
import com.balencio.app.ui.kit.askBeforeLeaving
import com.balencio.app.ui.kit.bindForm
import com.balencio.app.ui.kit.nav
import com.balencio.app.ui.kit.snack
import kotlinx.coroutines.launch

class ResellerFormViewModel(app: Application, private val state: SavedStateHandle) : FormViewModel(app) {
    private val resellerId: Long = state["resellerId"] ?: -1L
    val isEdit = resellerId != -1L
    private val _original = MutableLiveData<Reseller>()
    val original: LiveData<Reseller> = _original
    var before: String?
        get() = state["before"]
        set(value) { state["before"] = value }

    init { if (isEdit) viewModelScope.launch { _original.value = repos.resellers.find(resellerId) } }

    fun save(name: String, phone: String, account: String, address: String) = saveOnce {
        val base = _original.value ?: Reseller(userId = repos.userId, name = "", phoneNumber = "", accountNumber = "", address = "")
        repos.resellers.save(base.copy(name = name, phoneNumber = phone, accountNumber = account, address = address))
    }
}

class ResellerFormFragment : Fragment(R.layout.fragment_reseller_form) {

    private val vm: ResellerFormViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentResellerFormBinding.bind(view)
        fun typed() = listOf(b.name, b.phone, b.account, b.address).map { it.text }.toString()

        b.header.title = getString(if (vm.isEdit) R.string.edit_reseller else R.string.new_reseller)
        b.save.setText(if (vm.isEdit) R.string.save_changes else R.string.save_reseller)
        askBeforeLeaving { vm.before != null && vm.before != typed() }

        if (vm.before == null) {
            if (!vm.isEdit) vm.before = typed()
            else vm.original.observe(viewLifecycleOwner) { reseller ->
                if (vm.before != null) return@observe
                b.name.text = reseller.name
                b.phone.text = reseller.phoneNumber
                b.account.text = reseller.accountNumber
                b.address.text = reseller.address
                vm.before = typed()
            }
        }

        b.save.setOnClickListener {
            if (b.name.text.isBlank()) b.name.fail(getString(R.string.type_reseller_name))
            else vm.save(b.name.text, b.phone.text, b.account.text, b.address.text)
        }
        bindForm(vm, b.save) {
            snack(if (vm.isEdit) R.string.changes_saved else R.string.reseller_saved)
            nav.popBackStack(R.id.resellerFormFragment, true)
        }
    }
}
