package com.balencio.app.ui.common

import android.app.Application
import android.os.Bundle
import android.view.View
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.viewModels
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.map
import com.balencio.app.R
import com.balencio.app.data.Repos
import com.balencio.app.databinding.ItemChoiceBinding
import com.balencio.app.databinding.SheetChooseBinding
import com.balencio.app.ui.home.Payee
import com.balencio.app.ui.home.PayeeKind
import com.balencio.app.ui.kit.Rows
import com.balencio.app.ui.kit.Sheet
import com.balencio.app.ui.kit.open

class ChooseViewModel(app: Application, state: SavedStateHandle) : AndroidViewModel(app) {
    private val repos = Repos(app)
    val kind = PayeeKind.valueOf(state.get<String>("kind")!!)

    val choices: LiveData<List<Payee>> = when (kind) {
        PayeeKind.SHOP -> repos.shops.observeBalances(repos.userId).map { list ->
            list.map { Payee(kind, it.shop.id, it.shop.shopName, it.owed) }
        }
        PayeeKind.RESELLER -> repos.resellers.observeBalances(repos.userId).map { list ->
            list.map { Payee(kind, it.reseller.id, it.reseller.name, it.owed) }
        }
    }.map { list -> list.sortedBy { it.name.lowercase() } }
}

/** Picks a shop or a reseller. The answer arrives as a fragment result named after the kind. */
class ChooseSheet : Sheet<SheetChooseBinding>(SheetChooseBinding::inflate) {

    private val vm: ChooseViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val shop = vm.kind == PayeeKind.SHOP
        b.title.setText(if (shop) R.string.which_shop else R.string.which_reseller)
        b.add.setText(if (shop) R.string.new_shop else R.string.new_reseller)
        b.empty.setText(if (shop) R.string.no_shops_short else R.string.no_resellers_short)
        b.close.setOnClickListener { dismiss() }
        b.add.setOnClickListener { open(if (shop) R.id.shopFormFragment else R.id.resellerFormFragment, instead = true) }

        val rows = Rows(ItemChoiceBinding::inflate, Payee::id) { payee ->
            name.text = payee.name
            owed.text = resources.oweSentence(payee.name, payee.owed)
            root.setOnClickListener {
                parentFragmentManager.setFragmentResult(resultKey(vm.kind), bundleOf(ID to payee.id))
                dismiss()
            }
        }
        b.list.adapter = rows
        vm.choices.observe(viewLifecycleOwner) { b.empty.isVisible = it.isEmpty(); rows.submitList(it) }
    }

    companion object {
        const val ID = "id"
        fun args(kind: PayeeKind) = bundleOf("kind" to kind.name)
        fun resultKey(kind: PayeeKind) = "chosen_${kind.name}"
    }
}
