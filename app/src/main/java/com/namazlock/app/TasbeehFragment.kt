package com.namazlock.app

import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.Toast

class TasbeehFragment : BaseFragment() {
    override val title = "Tasbeeh"
    override val showBack = true
    override fun subtitle() = "Tap the circle. 33 + 33 + 34 completes one set."
    private val phrases = listOf("SubhanAllah" to 33, "Alhamdulillah" to 33, "Allahu Akbar" to 34)
    private var phase = 0
    private var count = 0

    override fun build(root: LinearLayout) {
        val c = requireContext()
        val ring = RingView(c).apply { calm = true; progress = count / phrases[phase].second.toFloat() }
        val num = c.text("$count", 64f, C.TEXT, true).apply { gravity = Gravity.CENTER }
        val phrase = c.text(phrases[phase].first, 20f, C.ACCENT, true).apply { gravity = Gravity.CENTER }
        val target = c.text("of ${phrases[phase].second}", 13f, C.SUB).apply { gravity = Gravity.CENTER }
        val dots = LinearLayout(c).apply { gravity = Gravity.CENTER; setPadding(0, c.dp(20), 0, c.dp(20)) }
        fun drawDots() { dots.removeAllViews(); phrases.indices.forEach { i -> dots.addView(android.view.View(c).apply {
            background = round(if (i <= phase) C.ACCENT else 0x26000000, c.dp(6)); layoutParams = LinearLayout.LayoutParams(c.dp(if (i == phase) 28 else 12), c.dp(12)).apply { marginStart = c.dp(5); marginEnd = c.dp(5) } }) } }
        drawDots()

        val box = FrameLayout(c).apply {
            layoutParams = LinearLayout.LayoutParams(c.dp(290), c.dp(290)).apply { gravity = Gravity.CENTER_HORIZONTAL }
            addView(ring, FrameLayout.LayoutParams(-1, -1))
            addView(LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; addView(phrase); addView(num); addView(target) }, FrameLayout.LayoutParams(-1, -1))
            setOnClickListener { v ->
                v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY); Sfx.play("bead"); Sfx.buzz(12)
                count++; val goal = phrases[phase].second
                num.text = "$count"; ring.animateTo(count / goal.toFloat(), 120)
                num.scaleX = 1.25f; num.scaleY = 1.25f; num.animate().scaleX(1f).scaleY(1f).setDuration(160).start()
                if (count >= goal) {
                    val pts = Game.tasbeehPhaseDone(c); Sfx.play(if (pts > 0) "coin" else "pop")
                    Toast.makeText(c, if (pts > 0) "${phrases[phase].first} done. +$pts ${Game.unit}" else "${phrases[phase].first} done", Toast.LENGTH_SHORT).show()
                    count = 0; phase++
                    if (phase >= phrases.size) { phase = 0; Toast.makeText(c, "Set complete. Maa shaa Allah.", Toast.LENGTH_LONG).show() }
                    ring.progress = 0f; num.text = "0"; phrase.text = phrases[phase].first; target.text = "of ${phrases[phase].second}"; drawDots()
                }
            }
        }
        root.addView(box); root.addView(dots)
        root.addView(c.button("Reset", false) { count = 0; phase = 0; refresh() })
    }
}
