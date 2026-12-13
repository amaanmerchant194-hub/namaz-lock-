package com.namazlock.app

import android.os.Bundle
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.fragment.app.Fragment

/** Send durood as many times as you want: pick a durood, pick a target (or free count), tap to count. */
class DuroodFragment : Fragment() {
    private var count = 0
    private lateinit var countTv: TextView
    private lateinit var subTv: TextView
    private lateinit var ring: RingView
    private lateinit var todayTv: TextView
    private lateinit var totalTv: TextView
    private lateinit var textBox: LinearLayout
    private lateinit var targetRow: LinearLayout
    private lateinit var pickRow: LinearLayout

    override fun onCreateView(i: android.view.LayoutInflater, p: ViewGroup?, b: Bundle?): View {
        val c = requireContext()
        countTv = c.text("0", 56f, C.TEXT, true).apply { gravity = Gravity.CENTER }
        subTv = c.text("", 13f, C.SUB).apply { gravity = Gravity.CENTER }
        ring = RingView(c).apply { calm = Store.calm }
        val ringBox = FrameLayout(c).apply {
            layoutParams = LinearLayout.LayoutParams(c.dp(250), c.dp(250)).apply { gravity = Gravity.CENTER_HORIZONTAL }
            addView(ring, FrameLayout.LayoutParams(-1, -1))
            addView(LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; addView(countTv); addView(subTv) }, FrameLayout.LayoutParams(-1, -1))
            setOnClickListener { tap(it) }
        }
        todayTv = c.text("", 13f, C.ACCENT, true); totalTv = c.text("", 13f, C.SUB)
        textBox = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        targetRow = LinearLayout(c); pickRow = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }

        val col = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; setPadding(c.dp(20), c.dp(28), c.dp(20), c.dp(40))
            addView(c.iconText("chevron", "Back", 18, C.ACCENT, 14f, C.ACCENT).apply { setOnClickListener { requireActivity().onBackPressedDispatcher.onBackPressed() } })
            addView(c.text("Durood Sharif", 30f, C.TEXT, true).apply { setPadding(0, c.dp(8), 0, 0) })
            addView(c.text("Send blessings on the Prophet, peace be upon him. Count as many as you like.", 14f, C.SUB).apply { setPadding(0, c.dp(4), 0, c.dp(16)) })
            addView(ringBox)
            addView(LinearLayout(c).apply { gravity = Gravity.CENTER; setPadding(0, c.dp(10), 0, c.dp(4)); addView(todayTv); addView(c.text("   |   ", 13f, C.SUB)); addView(totalTv) })
            addView(c.text("Tap the circle to count", 12f, C.SUB).apply { gravity = Gravity.CENTER; setPadding(0, 0, 0, c.dp(14)) })
            addView(c.card(c.label("speaker", "TARGET"), android.widget.HorizontalScrollView(c).apply { isHorizontalScrollBarEnabled = false; addView(targetRow) },
                c.button("Start again from 0", false) { count = 0; refresh() }.apply { (layoutParams as LinearLayout.LayoutParams).topMargin = c.dp(10) }))
            addView(c.card(c.label("book", "THE DUROOD"), textBox))
            addView(c.card(c.label("heart", "CHOOSE DUROOD"), pickRow))
        }
        val root = FrameLayout(c).apply { addView(PatternBg(c), FrameLayout.LayoutParams(-1, -1)); addView(ScrollView(c).apply { isVerticalScrollBarEnabled = false; addView(col) }, FrameLayout.LayoutParams(-1, -1)) }
        refresh(); return root
    }

    private fun tap(v: View) {
        v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY); Sfx.play("bead"); Sfx.buzz(12)
        count++; Durood.add()
        v.animate().scaleX(0.96f).scaleY(0.96f).setDuration(60).withEndAction { v.animate().scaleX(1f).scaleY(1f).setDuration(120).start() }.start()
        val t = Durood.target
        if (t > 0 && count > 0 && count % t == 0) {
            val pts = Durood.roundDone(requireContext()); Sfx.play("success"); Sfx.buzz(60)
            Pop.show(requireActivity(), "heart", "Durood complete", "$t durood sent." + if (pts > 0) " +$pts ${Game.unit}" else "", "Continue", "good", sound = false)
        }
        refresh()
    }

    private fun refresh() {
        val c = requireContext(); val t = Durood.target; val d = Durood.item(Durood.selected)
        countTv.text = count.toString()
        subTv.text = if (t > 0) "of $t" else "free count"
        ring.animateTo(if (t > 0) (count % t).let { if (it == 0 && count > 0) 1f else it / t.toFloat() } else 0f, 200)
        todayTv.text = "Today ${Durood.today()}"; totalTv.text = "Total ${Durood.total()}"

        textBox.removeAllViews()
        textBox.addView(c.text(d.arabic, 26f, C.TEXT).apply { typeface = Fonts.quran(); gravity = Gravity.END; setLineSpacing(0f, 1.6f); layoutDirection = View.LAYOUT_DIRECTION_RTL; textDirection = View.TEXT_DIRECTION_RTL })
        textBox.addView(c.text(d.roman, 15f, C.ACCENT2).apply { setPadding(0, c.dp(12), 0, c.dp(6)); setLineSpacing(0f, 1.15f) })
        textBox.addView(c.text(d.meaning, 13f, C.SUB).apply { setLineSpacing(0f, 1.15f) })

        targetRow.removeAllViews()
        Durood.TARGETS.forEach { n ->
            val on = n == t
            targetRow.addView(c.text(if (n == 0) "Free" else n.toString(), 14f, if (on) C.ON else C.ACCENT, true).apply {
                gravity = Gravity.CENTER; setPadding(c.dp(18), c.dp(10), c.dp(18), c.dp(10)); background = if (on) round(C.ACCENT, c.dp(20)) else round(0x222F7D4F, c.dp(20))
                layoutParams = LinearLayout.LayoutParams(-2, -2).apply { marginEnd = c.dp(8) }
                setOnClickListener { Sfx.play("tap"); Durood.target = n; count = 0; refresh() } })
        }
        pickRow.removeAllViews()
        Durood.ALL.forEach { it2 ->
            val on = it2.id == Durood.selected
            pickRow.addView(LinearLayout(c).apply { gravity = Gravity.CENTER_VERTICAL; setPadding(c.dp(12), c.dp(12), c.dp(12), c.dp(12)); background = if (on) round(0x332F7D4F, c.dp(14)) else null
                addView(c.icon(if (on) "check" else "empty", 20, C.ACCENT)); addView(c.text(it2.name, 15f, C.TEXT, on).apply { setPadding(c.dp(12), 0, 0, 0) })
                setOnClickListener { Sfx.play("tap"); Durood.selected = it2.id; refresh() } })
        }
    }
}
