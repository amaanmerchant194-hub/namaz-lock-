package com.namazlock.app

import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.LinearLayout
import java.text.SimpleDateFormat
import java.util.*

class PrayersFragment : BaseFragment() {
    override val title = "Prayers"
    override fun subtitle() = "Switch on the prayers that lock your phone."
    private val fmt = SimpleDateFormat("hh:mm a", Locale.getDefault())

    override fun build(root: LinearLayout) {
        val c = requireContext()
        if (!Store.hasLocation) { root.addView(c.card(c.label("pin", "LOCATION"), c.text("Set your location in Settings to see prayer times.", 15f, C.SUB))); return }
        val wins = Scheduler.windowsFor(Date()); val done = Game.doneToday(); val now = System.currentTimeMillis()
        val enabled = Store.enabled.toMutableSet()
        val on = Scheduler.NAMES.filter { it in enabled }
        root.addView(c.heroCard(
            LinearLayout(c).apply { gravity = Gravity.CENTER_VERTICAL
                addView(LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
                    addView(c.text("Today", 13f, C.SUB)); addView(c.text("${on.count { it in done }} of ${on.size} prayed", 24f, C.TEXT, true)) })
                addView(c.chip("${Game.streak()} day streak", C.ACCENT, "flame")) },
            c.progress(on.count { it in done } / maxOf(on.size, 1).toFloat())))
        wins.forEach { w ->
            val n = w.name; val current = now in w.start until w.end; val over = now >= w.end; val isDone = n in done; val isOn = n in enabled
            val chip = when {
                isDone -> c.chip("Prayed", C.GREEN, "check")
                !isOn -> c.chip("Lock off", C.SUB)
                over -> c.chip("Missed", C.RED, "warn")
                current -> c.chip("Now", C.ACCENT, "clock")
                else -> c.chip("Upcoming", C.SUB)
            }
            val left = w.end - now
            val range = if (n == "Isha") fmt.format(Date(w.start)) + "  to  Fajr" else fmt.format(Date(w.start)) + "  to  " + fmt.format(Date(w.end))
            val row = LinearLayout(c).apply {
                gravity = Gravity.CENTER_VERTICAL
                addView(c.icon(Scheduler.ICON.getValue(n), 30, if (current) C.ACCENT else C.SUB))
                addView(LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; setPadding(c.dp(14), 0, 0, 0); layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
                    addView(LinearLayout(c).apply { gravity = Gravity.CENTER_VERTICAL; addView(c.text(n, 19f, C.TEXT, true)); addView(c.text("  " + (Scheduler.ARABIC[n] ?: ""), 15f, C.SUB)) })
                    addView(c.text(range, 13f, if (current) C.ACCENT2 else C.SUB).apply { setPadding(0, c.dp(2), 0, c.dp(6)) })
                    addView(LinearLayout(c).apply { addView(chip); if (current && !isDone) addView(c.chip("%dh %02dm left".format(left / 3_600_000, left / 60_000 % 60), C.ACCENT2)) }) })
                addView(c.toggle("", null, isOn) { v -> if (v) enabled.add(n) else enabled.remove(n); Store.enabled = enabled.toSet(); refresh() }.apply { layoutParams = LinearLayout.LayoutParams(-2, -2) })
            }
            root.addView(c.card(row).apply { if (current) background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(C.SOFT, C.CARD2)).apply { cornerRadius = c.dp(22).toFloat(); setStroke(c.dp(2), C.ACCENT) } })
        }
        root.addView(c.text("A prayer you switch on locks your phone when its time starts. If its time ends before you pray, ${Game.MISS_PENALTY} ${Game.unit} are cut.", 12f, C.SUB).apply { setPadding(c.dp(4), c.dp(4), c.dp(4), 0) })
        root.addView(c.text("Method: ${Scheduler.METHODS[Store.method]}. Asr uses the Hanafi rule.", 12f, C.SUB).apply { setPadding(c.dp(4), c.dp(4), c.dp(4), 0) })
    }
}
