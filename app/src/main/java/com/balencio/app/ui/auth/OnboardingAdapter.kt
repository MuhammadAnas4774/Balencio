package com.balencio.app.ui.auth

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.balencio.app.databinding.ItemOnboardingBinding

class OnboardingAdapter(private val pages: List<OnboardingPage>) :
    RecyclerView.Adapter<OnboardingAdapter.VH>() {

    inner class VH(val b: ItemOnboardingBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(p: ViewGroup, t: Int) =
        VH(ItemOnboardingBinding.inflate(LayoutInflater.from(p.context), p, false))

    override fun getItemCount() = pages.size

    override fun onBindViewHolder(h: VH, pos: Int) {
        h.b.tvTitle.setText(pages[pos].titleRes)
        h.b.tvDesc.setText(pages[pos].descRes)
        h.b.ivIllustration.setImageResource(pages[pos].imageRes)
    }
}
