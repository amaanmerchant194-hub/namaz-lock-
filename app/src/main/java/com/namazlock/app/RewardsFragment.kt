package com.namazlock.app

import android.animation.ObjectAnimator
import android.content.res.ColorStateList
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.Toast

class RewardsFragment : BaseFragment() {
    override val title = "Rewards"
    override fun subtitle() = "Every prayer you complete grows your light."

    override fun build(root: LinearLayout) {
        val c = requireContext(); val t = Game.total(); val lv = Game.level(t)
        val span = maxOf(Game.nextLevelAt(t) - lv.at, 1); val target = minOf(t - lv.at, span) * 1000 / span
        val bar = ProgressBar(c, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 1000; progress = 0; progressTintList = ColorStateList.valueOf(C.ACCENT); progressBackgroundTintList = ColorStateList.valueOf(0x1A000000)
            layoutParams = LinearLayout.LayoutParams(-1, c.dp(10)).apply { topMargin = c.dp(10); bottomMargin = c.dp(6) }
            post { ObjectAnimator.ofInt(this, "progress", 0, target).setDuration(1000).start() } }
        root.addView(c.card(c.label("star", "YOUR LEVEL"), c.iconText(lv.icon, lv.name, 40, C.ACCENT, 28f),
            c.text("$t ${Game.unit}", 18f, C.ACCENT, true), bar,
            c.text(if (lv.at == Game.LEVELS.last().at) "Top level reached" else "Next level at ${Game.nextLevelAt(t)}", 12f, C.SUB)))

        root.addView(LinearLayout(c).apply {
            addView(c.statCard("mosque", "${Game.totalPrayers()}", "Prayers")); addView(c.statCard("flame", "${Game.bestStreak()}", "Best streak")); addView(c.statCard("rainbow", "${Game.perfectDays()}", "Perfect days")) })

        root.addView(LinearLayout(c).apply { addView(c.statCard("book", "${Game.quranAyahs()}", "Ayahs read")); addView(c.statCard("warn", "${Game.missedTotal()}", "Missed")) })

        root.addView(c.card(c.label("check", "THIS WEEK"), WeekChart(c, Game.lastDays(7), maxOf(Store.enabled.size, 1))))

        val have = Game.earned()
        root.addView(c.card(c.label("trophy", "BADGES  ${have.size}/${Game.BADGES.size}"), LinearLayout(c).apply { orientation = LinearLayout.VERTICAL
            Game.BADGES.chunked(4).forEach { row -> addView(LinearLayout(c).apply { row.forEach { b ->
                val got = b.id in have
                addView(LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(0, c.dp(10), 0, c.dp(10)); layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
                    addView(c.icon(if (got) b.icon else "lock", 36, if (got) C.ACCENT else C.SUB).apply { alpha = if (got) 1f else 0.45f })
                    addView(c.text(b.name, 11f, if (got) C.TEXT else C.SUB).apply { gravity = Gravity.CENTER; setPadding(0, c.dp(4), 0, 0) })
                    setOnClickListener { Toast.makeText(c, "${b.name}: ${b.desc}", Toast.LENGTH_SHORT).show() } }) } }) } }))

        val hist = Game.history()
        val fmt = java.text.SimpleDateFormat("d MMM, hh:mm a", java.util.Locale.getDefault())
        val rowsV = ArrayList<android.view.View>()
        rowsV.add(c.label("clock", "POINTS HISTORY"))
        if (hist.isEmpty()) rowsV.add(c.text("Nothing yet. Pray a namaz to earn your first ${Game.unit}.", 14f, C.SUB))
        hist.take(15).forEach { h ->
            rowsV.add(LinearLayout(c).apply { gravity = Gravity.CENTER_VERTICAL; setPadding(0, c.dp(6), 0, c.dp(6))
                addView(LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
                    addView(c.text(h.reason, 14f, C.TEXT)); addView(c.text(fmt.format(java.util.Date(h.time)), 11f, C.SUB)) })
                addView(c.text((if (h.delta > 0) "+" else "") + h.delta, 16f, if (h.delta > 0) C.GREEN else C.RED, true)) })
        }
        root.addView(c.card(*rowsV.toTypedArray()))
    }
}
