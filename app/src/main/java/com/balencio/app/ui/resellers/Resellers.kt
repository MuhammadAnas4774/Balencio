package com.balencio.app.ui.resellers

import com.balencio.app.ui.common.LedgerFragment
import com.balencio.app.ui.common.PeopleFragment
import com.balencio.app.ui.home.PayeeKind

class ResellersFragment : PeopleFragment(PayeeKind.RESELLER)

class ResellerFragment : LedgerFragment()
