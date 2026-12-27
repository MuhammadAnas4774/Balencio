package com.balencio.app.ui.common

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.balencio.app.R
import com.balencio.app.databinding.FragmentPeopleBinding
import com.balencio.app.databinding.ItemPersonBinding
import com.balencio.app.ui.home.HomeViewModel
import com.balencio.app.ui.home.Payee
import com.balencio.app.ui.home.PayeeKind
import com.balencio.app.ui.kit.EmptyView
import com.balencio.app.ui.kit.Money
import com.balencio.app.ui.kit.Rows
import com.balencio.app.ui.kit.belowCamera
import com.balencio.app.ui.kit.isOwed
import com.balencio.app.ui.kit.open
import kotlin.math.abs

/** The Shops and Resellers tabs: everyone, with what is owed, most owed first. */
abstract class PeopleFragment(private val kind: PayeeKind) : Fragment(R.layout.fragment_people) {

    private val vm: HomeViewModel by activityViewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentPeopleBinding.bind(view)
        b.top.belowCamera()
        val shop = kind == PayeeKind.SHOP
        val form = if (shop) R.id.shopFormFragment else R.id.resellerFormFragment

        b.title.setText(if (shop) R.string.tab_shops else R.string.tab_resellers)
        b.add.contentDescription = getString(if (shop) R.string.new_shop else R.string.new_reseller)
        b.add.setOnClickListener { open(form) }
        b.empty.picture(if (shop) EmptyView.Picture.SHOP else EmptyView.Picture.BALANCE)
        b.empty.show(
            getString(if (shop) R.string.no_shops else R.string.no_resellers),
            getString(if (shop) R.string.no_shops_text else R.string.no_resellers_text),
            getString(if (shop) R.string.new_shop else R.string.new_reseller)
        ) { open(form) }

        val rows = Rows(ItemPersonBinding::inflate, Payee::id) { person ->
            name.text = person.name
            sentence.text = when {
                person.owed.isOwed -> getString(R.string.you_owe_short)
                (-person.owed).isOwed -> getString(R.string.owes_you_short)
                else -> getString(R.string.nothing_to_pay)
            }
            amount.text = Money.plain(abs(person.owed))
            slip.setOnClickListener { openPayee(kind, person.id) }
        }
        b.list.adapter = rows

        vm.state.observe(viewLifecycleOwner) { home ->
            val people = home.payees.filter { it.kind == kind }
            rows.submitList(people)
            b.empty.isVisible = people.isEmpty()
            b.add.isVisible = people.isNotEmpty()
            val owed = home.toPay(kind).sumOf { it.owed }
            b.summary.text = if (owed.isOwed) getString(R.string.you_owe, Money.rs(owed)) else getString(R.string.nothing_to_pay)
        }
    }
}
