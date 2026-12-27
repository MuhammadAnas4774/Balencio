package com.balencio.app.ui.home

import android.os.Bundle
import android.view.View
import androidx.fragment.app.activityViewModels
import com.balencio.app.R
import com.balencio.app.databinding.SheetBreakdownBinding
import com.balencio.app.ui.kit.Money
import com.balencio.app.ui.kit.Sheet
import kotlin.math.abs

/** The big number on Home, in parts. */
class BreakdownSheet : Sheet<SheetBreakdownBinding>(SheetBreakdownBinding::inflate) {

    private val vm: HomeViewModel by activityViewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        b.close.setOnClickListener { dismiss() }
        vm.state.observe(viewLifecycleOwner) { home ->
            b.collected.text = Money.plain(home.totals.collected)
            b.toCome.text = Money.plain(home.totals.toCome)
            b.returns.text = Money.plain(home.totals.returns)
            b.bought.text = Money.plain(-home.bought)
            b.totalLabel.setText(if (home.ahead < 0) R.string.behind_by else R.string.ahead_by)
            b.total.text = Money.rs(abs(home.ahead))
        }
    }
}
