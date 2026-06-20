package com.balencio.app.ui.auth

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.viewpager2.widget.ViewPager2
import android.animation.ValueAnimator
import android.view.animation.AccelerateDecelerateInterpolator
import com.balencio.app.R
import com.balencio.app.databinding.FragmentOnboardingBinding

class OnboardingFragment : Fragment() {

    private var _binding: FragmentOnboardingBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(inf: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _binding = FragmentOnboardingBinding.inflate(inf, c, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val pages = listOf(
            OnboardingPage(R.string.onboarding_title_1, R.string.onboarding_desc_1, R.drawable.onboarding_shops),
            OnboardingPage(R.string.onboarding_title_2, R.string.onboarding_desc_2, R.drawable.onboarding_orders),
            OnboardingPage(R.string.onboarding_title_3, R.string.onboarding_desc_3, R.drawable.onboarding_resellers)
        )
        val adapter = OnboardingAdapter(pages)
        binding.viewPager.adapter = adapter

        binding.tvSkip.setOnClickListener { goToLogin() }

        binding.viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                if (position == pages.size - 1) {
                    binding.btnNext.text = getString(R.string.get_started)
                } else {
                    binding.btnNext.text = "Next"
                }
            }
        })

        binding.btnNext.setOnClickListener {
            val current = binding.viewPager.currentItem
            if (current < pages.size - 1) {
                slowScrollToPage(current + 1)
            } else {
                goToLogin()
            }
        }
    }

    private fun slowScrollToPage(page: Int) {
        val pxToDrag = binding.viewPager.width
        val animator = ValueAnimator.ofInt(0, pxToDrag)
        var previousValue = 0
        animator.addUpdateListener { valueAnimator ->
            val currentValue = valueAnimator.animatedValue as Int
            val currentPxToDrag = (currentValue - previousValue).toFloat()
            binding.viewPager.fakeDragBy(-currentPxToDrag)
            previousValue = currentValue
        }
        animator.addListener(object : android.animation.Animator.AnimatorListener {
            override fun onAnimationStart(animation: android.animation.Animator) { binding.viewPager.beginFakeDrag() }
            override fun onAnimationEnd(animation: android.animation.Animator) { binding.viewPager.endFakeDrag() }
            override fun onAnimationCancel(animation: android.animation.Animator) { binding.viewPager.endFakeDrag() }
            override fun onAnimationRepeat(animation: android.animation.Animator) {}
        })
        animator.interpolator = AccelerateDecelerateInterpolator()
        animator.duration = 600 // Slow down the animation (default is much faster)
        animator.start()
    }

    private fun goToLogin() {
        findNavController().navigate(R.id.action_onboarding_to_login)
    }

    override fun onDestroyView() { super.onDestroyView(); _binding = null }
}

data class OnboardingPage(val titleRes: Int, val descRes: Int, val imageRes: Int)
