package com.balencio.app.ui.shops

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.balencio.app.data.engine.CalcEngine
import com.balencio.app.data.model.Shop
import com.balencio.app.databinding.ItemShopBinding

class ShopAdapter(
    private val onClick: (Shop) -> Unit
) : ListAdapter<Shop, ShopAdapter.VH>(DIFF) {

    // Cache of shopId -> balance, updated from Fragment before submitList
    private val balanceCache = mutableMapOf<Long, Double>()

    fun updateBalances(map: Map<Long, Double>) {
        balanceCache.clear()
        balanceCache.putAll(map)
        notifyDataSetChanged()
    }

    inner class VH(val b: ItemShopBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(p: ViewGroup, t: Int) =
        VH(ItemShopBinding.inflate(LayoutInflater.from(p.context), p, false))

    override fun onBindViewHolder(h: VH, pos: Int) {
        val shop = getItem(pos)
        h.b.tvShopName.text = shop.shopName
        h.b.tvShopPhone.text = shop.phoneNumber
        h.b.tvInitial.text = shop.shopName.firstOrNull()?.uppercase() ?: "S"
        // Synchronous lookup from cache — no recycling race condition
        val balance = balanceCache[shop.id] ?: 0.0
        h.b.tvBalance.text = CalcEngine.formatRs(balance)
        h.itemView.setOnClickListener { onClick(shop) }
    }

    fun updateBalance(position: Int, balance: Double, view: ItemShopBinding) {
        view.tvBalance.text = CalcEngine.formatRs(balance)
        // Kept white as per the dark premium design
    }

    companion object {
        val DIFF = object : DiffUtil.ItemCallback<Shop>() {
            override fun areItemsTheSame(a: Shop, b: Shop) = a.id == b.id
            override fun areContentsTheSame(a: Shop, b: Shop) = a == b
        }
    }
}
