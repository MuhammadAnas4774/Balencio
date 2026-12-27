package com.balencio.app.ui.auth

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.annotation.StringRes
import androidx.core.view.isInvisible
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.balencio.app.R
import com.balencio.app.databinding.FragmentWelcomeBinding
import com.balencio.app.databinding.ItemWelcomeBinding
import com.balencio.app.ui.art.BalanceScene
import com.balencio.app.ui.art.DeliveryScene
import com.balencio.app.ui.art.SceneView
import com.balencio.app.ui.art.ShopScene
import com.balencio.app.ui.kit.Motion
import com.balencio.app.ui.kit.belowCamera
import com.google.android.material.tabs.TabLayoutMediator

class WelcomeFragment : Fragment(R.layout.fragment_welcome) {

    private class Page(@StringRes val title: Int, @StringRes val text: Int, val scene: (Context) -> SceneView)

    private val pages = listOf(
        Page(R.string.welcome_title_1, R.string.welcome_text_1, { DeliveryScene(it) }),
        Page(R.string.welcome_title_2, R.string.welcome_text_2, { ShopScene(it) }),
        Page(R.string.welcome_title_3, R.string.welcome_text_3, { BalanceScene(it) })
    )

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentWelcomeBinding.bind(view)
        b.root.belowCamera()
        val scenes = pages.map { it.scene(requireContext()) }
        scenes.forEach { it.active = false }
        b.pager.adapter = Pages(scenes)
        // Ready before the first swipe, so nothing has to be made while a finger is moving.
        b.pager.offscreenPageLimit = pages.size - 1
        TabLayoutMediator(b.dots, b.pager) { tab, i ->
            tab.contentDescription = getString(R.string.welcome_page, i + 1, pages.size)
        }.attach()
        b.pager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            // Only what can be seen moves, and each scene waits for its page before it begins.
            override fun onPageScrolled(position: Int, offset: Float, pixels: Int) {
                scenes.forEachIndexed { i, scene -> scene.active = i == position || offset > 0.02f && i == position + 1 }
            }

            override fun onPageSelected(position: Int) {
                val last = position == pages.lastIndex
                b.next.setText(if (last) R.string.welcome_start else R.string.next)
                b.skip.isInvisible = last
            }
        })
        b.next.setOnClickListener {
            if (b.pager.currentItem == pages.lastIndex) leave()
            else b.pager.setCurrentItem(b.pager.currentItem + 1, Motion.isOn(requireContext()))
        }
        b.skip.setOnClickListener { leave() }
    }

    private fun leave() {
        (requireActivity() as AuthActivity).welcomeSeen = true
        findNavController().navigate(R.id.action_welcome_to_login)
    }

    private inner class Pages(private val scenes: List<SceneView>) : RecyclerView.Adapter<Holder>() {
        override fun getItemCount() = pages.size
        override fun onCreateViewHolder(parent: ViewGroup, type: Int) =
            Holder(ItemWelcomeBinding.inflate(LayoutInflater.from(parent.context), parent, false))
        override fun onBindViewHolder(holder: Holder, position: Int) = with(holder.b) {
            scene.removeAllViews()
            (scenes[position].parent as? ViewGroup)?.removeView(scenes[position])
            scene.addView(scenes[position])
            title.setText(pages[position].title)
            text.setText(pages[position].text)
        }
    }

    private class Holder(val b: ItemWelcomeBinding) : RecyclerView.ViewHolder(b.root)
}
