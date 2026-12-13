package com.namazlock.app

import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Islamic calendar: month grid with the English date under each Hijri day, today highlighted, events and the next big day. */
class HijriFragment : BaseFragment() {
    override val title = "Hijri Calendar"
    override val showBack = true
    override fun subtitle() = "Islamic dates, with the English date under each day."

    private var vy = 0
    private var vm = 0
    private val dayFmt = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
    private val longFmt = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.ENGLISH)

    private fun shift(by: Int) {
        vm += by
        if (vm > 12) { vm = 1; vy++ } else if (vm < 1) { vm = 12; vy-- }
        refresh()
    }

    override fun build(root: LinearLayout) {
        val c = requireContext()
        val t = Hijri.today()
        if (vy == 0) { vy = Hijri.year(t); vm = Hijri.month(t) }
        val len = HijrahDate.of(vy, vm, 1).lengthOfMonth()
        val first = Hijri.greg(vy, vm, 1)
        val last = Hijri.greg(vy, vm, len)
        val todayG = LocalDate.now()
        val isThisMonth = vy == Hijri.year(t) && vm == Hijri.month(t)

        // next big event
        Hijri.nextEvent(true)?.let { (ev, days) ->
            val g = todayG.plusDays(days.toLong())
            root.addView(c.heroCard(c.label("star", "NEXT BIG DAY"),
                c.text(ev.name, 20f, C.TEXT, true),
                c.text(if (days == 0) "Today  |  " + g.format(longFmt) else "In $days days  |  " + g.format(longFmt), 13f, C.SUB).apply { setPadding(0, c.dp(2), 0, 0) }))
        }

        // month header with arrows
        fun arrow(rot: Float, by: Int) = LinearLayout(c).apply {
            gravity = Gravity.CENTER; background = round(C.SOFT, c.dp(20)); layoutParams = LinearLayout.LayoutParams(c.dp(40), c.dp(40))
            addView(c.icon("chevron", 18, C.ACCENT).apply { rotation = rot })
            setOnClickListener { Sfx.play("tap"); shift(by) } }
        val header = LinearLayout(c).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(arrow(0f, -1))
            addView(LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
                addView(c.text(Hijri.MONTHS[vm - 1], 20f, C.TEXT, true).apply { gravity = Gravity.CENTER })
                addView(c.text("$vy AH  |  ${first.format(dayFmt)} to ${last.format(dayFmt)} ${last.year}", 12f, C.SUB).apply { gravity = Gravity.CENTER }) })
            addView(arrow(180f, 1))
        }

        // weekday row + grid
        val names = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
        val week = LinearLayout(c).apply { setPadding(0, c.dp(14), 0, c.dp(4))
            names.forEachIndexed { i, n -> addView(c.text(n, 11f, if (i == 5) C.ACCENT else C.SUB, true).apply { gravity = Gravity.CENTER; layoutParams = LinearLayout.LayoutParams(0, -2, 1f) }) } }

        val grid = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        val lead = first.dayOfWeek.value % 7           // Sunday = 0
        val cells = lead + len
        val rows = (cells + 6) / 7
        for (r in 0 until rows) {
            val row = LinearLayout(c)
            for (col in 0 until 7) {
                val d = r * 7 + col - lead + 1
                if (d < 1 || d > len) { row.addView(View(c), LinearLayout.LayoutParams(0, c.dp(58), 1f)); continue }
                val g = Hijri.greg(vy, vm, d)
                val isToday = isThisMonth && g == todayG
                val evs = Hijri.eventsOn(vm, d)
                val beez = d in 13..15
                val gLabel = if (g.dayOfMonth == 1) g.format(DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)) else g.dayOfMonth.toString()
                val cell = LinearLayout(c).apply {
                    orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                    layoutParams = LinearLayout.LayoutParams(0, c.dp(58), 1f).apply { setMargins(c.dp(2), c.dp(2), c.dp(2), c.dp(2)) }
                    background = when { isToday -> round(C.ACCENT, c.dp(14)); beez -> round(C.SOFT, c.dp(14)); else -> null }
                    addView(c.text(d.toString(), 16f, if (isToday) C.ON else if (Hijri.isFriday(g)) C.ACCENT else C.TEXT, true))
                    addView(c.text(gLabel, 10f, if (isToday) 0xCCFFFFFF.toInt() else C.SUB))
                    addView(View(c).apply {
                        layoutParams = LinearLayout.LayoutParams(c.dp(5), c.dp(5)).apply { topMargin = c.dp(2) }
                        if (evs.isNotEmpty()) background = round(if (isToday) C.ON else if (evs.any { it.big }) C.RED else C.ACCENT2, c.dp(3)) })
                    setOnClickListener { Sfx.play("tap"); showDay(d, g) }
                }
                row.addView(cell)
            }
            grid.addView(row)
        }
        root.addView(c.card(header, week, grid))

        if (!isThisMonth) root.addView(c.button("Back to today", false) { vy = Hijri.year(t); vm = Hijri.month(t); refresh() })

        // events in this month
        val evs = Hijri.EVENTS.filter { it.m == vm }
        val box = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        if (vm in Hijri.SACRED) box.addView(c.text("A sacred month. Fighting is forbidden and good deeds count for more.", 13f, C.SUB).apply { setPadding(0, 0, 0, c.dp(8)) })
        evs.forEach { e ->
            val g = Hijri.greg(vy, vm, e.d)
            box.addView(LinearLayout(c).apply { gravity = Gravity.CENTER_VERTICAL; setPadding(0, c.dp(7), 0, c.dp(7))
                addView(c.text(e.d.toString(), 14f, C.ON, true).apply { gravity = Gravity.CENTER; background = round(if (e.big) C.RED else C.ACCENT, c.dp(16)); layoutParams = LinearLayout.LayoutParams(c.dp(32), c.dp(32)) })
                addView(LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; setPadding(c.dp(12), 0, 0, 0)
                    addView(c.text(e.name, 15f, C.TEXT, true)); addView(c.text(g.format(longFmt), 12f, C.SUB)) }) })
        }
        box.addView(c.text("13, 14 and 15 of every month are Ayyam-e-Beez (white days, sunnah fasts).", 12f, C.SUB).apply { setPadding(0, c.dp(6), 0, 0) })
        root.addView(c.card(c.label("calendar", "THIS MONTH"), box))

        // adjust
        root.addView(c.card(c.label("gear", "DATE ADJUST"),
            c.stepper("Adjust Hijri date", Store.hijriAdj, -2, 2, 1, "day") { Store.hijriAdj = it; refresh() },
            c.text("The calendar follows Umm al-Qura. If the moon is seen a day earlier or later in your area, use +1 or -1. This also changes the date on Home.", 12f, C.SUB)))
    }

    private fun showDay(d: Int, g: LocalDate) {
        val ev = Hijri.eventsOn(vm, d).map { it.name }.toMutableList()
        if (d in 13..15) ev.add("Ayyam-e-Beez (white days, sunnah fasts)")
        if (Hijri.isFriday(g)) ev.add("Jumma (Friday)")
        val dow = g.dayOfWeek
        if (dow == java.time.DayOfWeek.MONDAY || dow == java.time.DayOfWeek.THURSDAY) ev.add("Sunnah fast day (Monday or Thursday)")
        val msg = g.format(longFmt) + if (ev.isEmpty()) "" else "\n\n" + ev.joinToString("\n")
        Pop.show(requireActivity(), "calendar", "$d ${Hijri.MONTHS[vm - 1]} $vy", msg, sound = false)
    }
}
