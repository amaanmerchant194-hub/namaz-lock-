package com.namazlock.app

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.LinearLayout
import android.widget.ScrollView
import androidx.fragment.app.Fragment

/** Every page extends this: scrolling column, title header, staggered entrance, auto-refresh when you come back. */
abstract class BaseFragment : Fragment() {
    protected lateinit var root: LinearLayout
    protected abstract val title: String
    protected open val showBack = false
    protected open val showHeader = true
    protected open fun subtitle(): String? = null
    protected abstract fun build(root: LinearLayout)
    protected open fun onLeave() {}
    private var stale = false

    override fun onCreateView(i: LayoutInflater, p: ViewGroup?, s: Bundle?): View {
        val c = requireContext()
        root = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; setPadding(c.dp(18), c.dp(28), c.dp(18), c.dp(24)) }
        val sv = ScrollView(c).apply { isVerticalScrollBarEnabled = false; addView(root) }
        return android.widget.FrameLayout(c).apply { addView(PatternBg(c), android.widget.FrameLayout.LayoutParams(-1, -1)); addView(sv, android.widget.FrameLayout.LayoutParams(-1, -1)) }
    }

    override fun onViewCreated(v: View, s: Bundle?) { super.onViewCreated(v, s); refresh(true) }
    override fun onResume() { super.onResume(); if (stale) { stale = false; refresh(false) } }
    override fun onPause() { super.onPause(); stale = true }
    override fun onDestroyView() { onLeave(); super.onDestroyView() }

    fun refresh(animate: Boolean = false) {
        if (view == null) return
        val c = requireContext(); onLeave(); root.removeAllViews()
        if (showHeader) root.addView(header(c)); build(root)
        if (animate) for (i in 0 until root.childCount) root.getChildAt(i).apply {
            alpha = 0f; translationY = c.dp(40).toFloat()
            animate().alpha(1f).translationY(0f).setStartDelay(i * 60L).setDuration(450).setInterpolator(DecelerateInterpolator()).start() }
    }

    private fun header(c: android.content.Context) = LinearLayout(c).apply {
        orientation = LinearLayout.VERTICAL; setPadding(c.dp(4), 0, 0, c.dp(18))
        if (showBack) addView(c.iconText("chevron", "Back", 18, C.ACCENT, 14f, C.ACCENT).apply { setOnClickListener { requireActivity().onBackPressedDispatcher.onBackPressed() } })
        addView(c.text(title, 30f, C.TEXT, true))
        subtitle()?.let { addView(c.text(it, 14f, C.SUB)) }
    }
}
