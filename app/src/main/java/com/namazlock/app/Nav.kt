package com.namazlock.app

import android.content.Context
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

/** Bottom navigation with a sliding gold indicator. */
class NavBar(c: Context, private val tabs: List<Triple<String, String, String>>, private val onPick: (Int) -> Unit) : FrameLayout(c) {
    private val icons = mutableListOf<IconView>()
    private val labels = mutableListOf<TextView>()
    private val items = mutableListOf<LinearLayout>()
    private val pills = mutableListOf<FrameLayout>()
    private val bar = View(c).apply { background = round(C.ACCENT, c.dp(2)); layoutParams = FrameLayout.LayoutParams(c.dp(30), c.dp(3)) }
    private val ctx = c
    private var sel = -1

    init {
        background = round(C.CARD, c.dp(28)); elevation = c.dp(10).toFloat()
        val row = LinearLayout(c)
        tabs.forEachIndexed { i, t ->
            val ic = c.icon(t.third, 24, C.SUB)
            val pill = FrameLayout(c).apply { layoutParams = LinearLayout.LayoutParams(c.dp(52), c.dp(30)); addView(ic, FrameLayout.LayoutParams(c.dp(24), c.dp(24), Gravity.CENTER)) }; pills.add(pill)
            val lb = c.text(t.second, 10f, C.SUB)
            icons.add(ic); labels.add(lb)
            val item = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; layoutParams = LinearLayout.LayoutParams(0, c.dp(60), 1f)
                addView(pill); addView(lb.apply { setPadding(0, c.dp(3), 0, 0) }); setOnClickListener { Sfx.play("tap"); Sfx.buzz(10); onPick(i) } }
            items.add(item); row.addView(item)
        }
        addView(row); addView(bar)
    }

    fun select(i: Int) {
        if (i == sel) return
        sel = i
                icons.forEachIndexed { k, ic -> val on = k == i; ic.color = if (on) C.ACCENT else C.SUB; pills[k].background = if (on) round(C.SOFT, ctx.dp(15)) else null; labels[k].setTextColor(if (on) C.ACCENT else C.SUB)
            ic.animate().scaleX(if (on) 1.18f else 1f).scaleY(if (on) 1.18f else 1f).setDuration(200).start() }
        post { bar.animate().translationX(items[i].left + (items[i].width - bar.width) / 2f).setDuration(260).start() }
    }
}
