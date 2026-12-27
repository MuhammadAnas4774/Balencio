package com.balencio.app.ui.kit

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import com.balencio.app.databinding.ViewBottomBarBinding

class BottomBarView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) :
    LinearLayout(context, attrs) {

    enum class Tab { HOME, SHOPS, ORDERS, RESELLERS }

    private val b = ViewBottomBarBinding.inflate(LayoutInflater.from(context), this)
    private val tabs: Map<Tab, View> = mapOf(
        Tab.HOME to b.tabHome, Tab.SHOPS to b.tabShops, Tab.ORDERS to b.tabOrders, Tab.RESELLERS to b.tabResellers
    )

    var onTab: (Tab) -> Unit = {}
    var onAdd: () -> Unit = {}

    init {
        orientation = HORIZONTAL
        tabs.forEach { (tab, view) -> view.setOnClickListener { onTab(tab) } }
        b.add.setOnClickListener { onAdd() }
    }

    fun select(tab: Tab) = tabs.forEach { (each, view) -> view.isSelected = each == tab }
}
