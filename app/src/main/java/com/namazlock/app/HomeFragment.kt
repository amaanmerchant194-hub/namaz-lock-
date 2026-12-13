package com.namazlock.app

import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.graphics.Typeface
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import java.text.SimpleDateFormat
import java.util.*

class HomeFragment : BaseFragment() {
    override val title = "Namaz Lock"
    override val showHeader = false
    private val ui = Handler(Looper.getMainLooper())
    private var tick: Runnable? = null
    private val clockFmt = SimpleDateFormat("hh:mm a", Locale.getDefault())

    override fun subtitle(): String {
        val h = try { java.time.chrono.HijrahDate.now().format(java.time.format.DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH)) + " AH" } catch (e: Exception) { "" }
        return "Assalamu Alaikum, ${Store.displayName}"
    }

    override fun onLeave() { tick?.let { ui.removeCallbacks(it) }; tick = null }

    override fun build(root: LinearLayout) {
        val c = requireContext(); val main = requireActivity() as MainActivity
        if (Store.lockActive) root.addView(c.heroCard(c.label("lock", "LOCK IS ON"),
            c.text("${Store.lockName} is waiting for you", 20f, C.TEXT, true),
            c.text("Your phone stays locked until you unlock it with a proof photo.", 13f, C.SUB).apply { setPadding(0, c.dp(4), 0, c.dp(12)) },
            c.button("Open lock screen") { startActivity(Intent(c, LockActivity::class.java)) }))
        val missing = Perms.missing(c)
        if (missing.isNotEmpty()) root.addView(c.card(c.label("lock", "SETUP NEEDED"),
            c.text("Namaz Lock needs: " + missing.joinToString { it.title }, 14f, C.SUB).apply { setPadding(0, 0, 0, c.dp(12)) },
            c.button("Finish setup") { startActivity(Intent(c, OnboardingActivity::class.java).putExtra("fix", true)) }))

        prayerHero(c, root)
        prayerList(c, root)
        shortcuts(c, root, main)

        root.addView(c.card(c.label("check", "TODAY"), Game.todayRow(c),
            c.progress(Game.doneToday().size / maxOf(Store.enabled.size, 1).toFloat()),
            c.text("${Game.doneToday().size} of ${Store.enabled.size} prayers done", 12f, C.SUB)))
        root.addView(LinearLayout(c).apply {
            addView(c.statCard("flame", "${Game.streak()}", "Day streak")); addView(c.statCard("star", "${Game.total()}", Game.unit.replaceFirstChar { it.uppercase() })) })
        val ls = QuranRepo.lastSurah()
        if (ls > 0) { val sj = QuranRepo.surahs(c)[ls - 1]
            root.addView(c.card(c.label("book", "QURAN"), c.text("${sj.en}, ayah ${QuranRepo.lastAyah()}", 15f, C.TEXT, true).apply { setPadding(0, 0, 0, c.dp(10)) },
                c.button("Continue reading") { main.select(2); main.openReader(sj.n, QuranRepo.lastAyah()) })) }
        root.addView(c.card(c.label("bulb", "TODAY'S TIP"), c.text(Game.TIPS[Calendar.getInstance().get(Calendar.DAY_OF_YEAR) % Game.TIPS.size], 15f)))
    }

    private var showOther = false

    private fun fmtTime(ms: Long) = clockFmt.format(Date(ms))
    private val secFmt = SimpleDateFormat("hh:mm:ss", Locale.getDefault())
    private val apFmt = SimpleDateFormat("a", Locale.getDefault())

    /** "04:28:05 PM" with the PM small and grey. */
    private fun timeSpan(ms: Long, color: Int = C.TEXT): SpannableStringBuilder {
        val sb = SpannableStringBuilder(secFmt.format(Date(ms)))
        sb.setSpan(ForegroundColorSpan(color), 0, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        val st = sb.length
        sb.append(" " + apFmt.format(Date(ms)))
        sb.setSpan(RelativeSizeSpan(0.68f), st, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        sb.setSpan(ForegroundColorSpan(C.SUB), st, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        return sb
    }

    /** Which part of the day it is. Used to pick the sky colour behind the Home picture. */
    private fun phaseFor(w: List<Scheduler.Win>, now: Long): String {
        val sunrise = w[0].end; val asr = w[2].start; val sunset = w[3].start; val isha = w[4].start
        return when {
            now >= w[0].start && now < sunrise -> "Fajr"
            now >= sunrise && now < asr -> "Dhuhr"
            now >= asr && now < sunset -> "Asr"
            now >= sunset && now < isha -> "Maghrib"
            else -> "Isha"
        }
    }

    /** Soft sky colours (top, middle). They fade into the page colour at the bottom. */
    private fun skyColors(phase: String): Pair<Int, Int> = when (phase) {
        "Fajr" -> 0xFFFBE3D3.toInt() to 0xFFFAEFE6.toInt()
        "Dhuhr" -> 0xFFD6E9F6.toInt() to 0xFFEAF3F8.toInt()
        "Asr" -> 0xFFD9D6EC.toInt() to 0xFFEFE6EA.toInt()      // matches the dusk sky of the Green Dome picture
        "Maghrib" -> 0xFFF8D6C6.toInt() to 0xFFF8E9E1.toInt()
        else -> 0xFFD9DFF0.toInt() to 0xFFE9EDF6.toInt()
    }

    /** Top of Home: place and Hijri date, the Green Dome (day) or Kaaba (night), and the time left for the running prayer. */
    private fun prayerHero(c: android.content.Context, root: LinearLayout) {
        val wins = Scheduler.allWindows()
        if (wins.isEmpty()) {
            root.addView(c.heroCard(c.label("pin", "Prayer times"), c.text("Set your location to see prayer times.", 14f, C.SUB).apply { setPadding(0, 0, 0, c.dp(12)) },
                c.button("Set location") { Loc.refresh(c) { refresh() } })); return
        }
        val now = System.currentTimeMillis()
        val cur = wins.firstOrNull { now >= it.start && now < it.end }; val nxt = wins.firstOrNull { it.start > now }
        val name = (cur ?: nxt)?.name ?: return
        val target = if (cur != null) cur.end else nxt!!.start
        val where = Store.city.ifEmpty { "%.2f, %.2f".format(Store.lat, Store.lon) }
        val today = Scheduler.windowsFor(Date())
        val phase = if (today.size >= 5) phaseFor(today, now) else name
        val daytime = today.size >= 5 && now >= today[0].end && now < today[3].start      // sunrise to sunset: Green Dome. Otherwise: Kaaba.
        val (sky1, sky2) = skyColors(phase)
        val gmt = "GMT %+.1f".format(TimeZone.getDefault().getOffset(now) / 3_600_000.0)

        fun digit() = c.text("00", 38f, C.TEXT, true).apply { gravity = Gravity.CENTER; includeFontPadding = false }
        fun cap(t: String) = c.text(t, 8f, C.SUB, true).apply { gravity = Gravity.CENTER; letterSpacing = 0.08f }
        fun colon() = c.text(":", 26f, C.TEXT, true).apply { setPadding(c.dp(2), 0, c.dp(2), c.dp(10)); alpha = 0.6f }
        val h = digit(); val m = digit(); val sec = digit()
        fun col(d: TextView, t: String) = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; addView(d); addView(cap(t)) }

        val head = LinearLayout(c).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
                addView(c.text("Assalamu Alaikum, ${Store.displayName}", 11f, C.SUB).apply { maxLines = 1 })
                addView(LinearLayout(c).apply { gravity = Gravity.CENTER_VERTICAL; setPadding(0, c.dp(2), 0, 0)
                    addView(c.icon("pin", 14, C.ACCENT))
                    addView(c.text(where, 13f, C.TEXT, true).apply { setPadding(c.dp(5), 0, 0, 0); maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END }) }) })
            addView(c.text(Hijri.todayLine(), 12f, C.TEXT, true).apply { gravity = Gravity.END; maxLines = 2; layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
                setOnClickListener { Sfx.play("tap"); (requireActivity() as MainActivity).openHijri() } })
        }

        val title = TextView(c).apply {
            textSize = 14f; typeface = Fonts.regular(); setTextColor(C.TEXT); gravity = Gravity.CENTER
            val sb = SpannableStringBuilder(if (cur != null) "Time remaining for " else "Time until ")
            val st = sb.length; sb.append(name)
            sb.setSpan(ForegroundColorSpan(C.ACCENT), st, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            sb.setSpan(StyleSpan(Typeface.BOLD), st, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            text = sb
        }
        val pill = c.text("$gmt  |  " + (if (cur != null) "Ends " else "Starts ") + fmtTime(target), 11f, C.TEXT, true).apply {
            gravity = Gravity.CENTER; setPadding(c.dp(12), c.dp(6), c.dp(12), c.dp(6)); background = round(0xCCFFFFFF.toInt(), c.dp(16))
            layoutParams = LinearLayout.LayoutParams(-2, -2).apply { topMargin = c.dp(10) } }

        val body = LinearLayout(c).apply {
            gravity = Gravity.CENTER_VERTICAL; setPadding(0, c.dp(12), 0, 0)
            addView(LandmarkView(c, if (daytime) "gumbad" else "kaaba"), LinearLayout.LayoutParams(c.dp(130), c.dp(150)))
            addView(LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL; layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = c.dp(6) }
                addView(title)
                addView(LinearLayout(c).apply { gravity = Gravity.CENTER; setPadding(0, c.dp(4), 0, 0); addView(col(h, "HOURS")); addView(colon()); addView(col(m, "MINUTES")); addView(colon()); addView(col(sec, "SECONDS")) })
                addView(pill) })
        }

        val hero = FrameLayout(c).apply {
            layoutParams = LinearLayout.LayoutParams(-1, c.dp(262)).apply { setMargins(c.dp(-18), c.dp(-28), c.dp(-18), c.dp(-26)) }
            addView(View(c).apply { background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(sky1, sky2, C.BG)) }, FrameLayout.LayoutParams(-1, -1))
            addView(LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; setPadding(c.dp(20), c.dp(26), c.dp(20), 0); addView(head); addView(body) }, FrameLayout.LayoutParams(-1, -1))
        }
        root.addView(hero)
        val r = object : Runnable { override fun run() {
            val ms = target - System.currentTimeMillis()
            if (ms <= 0) { refresh(); return }
            h.text = "%02d".format(ms / 3_600_000); m.text = "%02d".format(ms / 60_000 % 60); sec.text = "%02d".format(ms / 1000 % 60)
            ui.postDelayed(this, 1000) } }
        tick = r; r.run()
    }

    /** The five fard prayers (speaker = play azaan or not; tap a row for details) or the other times of the day. */
    private fun prayerList(c: android.content.Context, root: LinearLayout) {
        val w = Scheduler.windowsFor(Date()); if (w.size < 5) return
        val now = System.currentTimeMillis(); val off = (Store.sp.getStringSet("azaan_off", emptySet()) ?: emptySet()).toMutableSet()
        val box = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        val done = Game.doneToday()
        fun row(iconKind: String, name: String, time: CharSequence, current: Boolean, azaanFor: String?, tick: Boolean, onClick: (() -> Unit)?) = LinearLayout(c).apply {
            gravity = Gravity.CENTER_VERTICAL; setPadding(c.dp(14), c.dp(15), c.dp(12), c.dp(15))
            if (current) background = round(C.SOFT, c.dp(16))
            addView(c.icon(iconKind, 22, if (current) C.ACCENT else C.TEXT))
            addView(c.text(name, 17f, C.TEXT, true).apply { setPadding(c.dp(14), 0, 0, 0); layoutParams = LinearLayout.LayoutParams(0, -2, 1f) })
            if (tick) addView(c.icon("check", 18, C.GREEN).apply { (layoutParams as LinearLayout.LayoutParams).marginEnd = c.dp(8) })
            addView(c.text("", 16f, C.TEXT, true).apply { text = time })
            if (azaanFor != null) { val sp = c.icon("speaker", 22, if (azaanFor in off) C.SUB else C.ACCENT).apply { setPadding(c.dp(10), 0, 0, 0) }
                sp.setOnClickListener { if (azaanFor in off) off.remove(azaanFor) else off.add(azaanFor); Store.sp.edit().putStringSet("azaan_off", off.toSet()).apply(); sp.color = if (azaanFor in off) C.SUB else C.ACCENT
                    Sfx.play("tap"); Pop.banner(requireActivity(), if (azaanFor in off) "$azaanFor azaan off" else "$azaanFor azaan on", "info", "speaker") }
                addView(sp) }
            if (onClick != null) setOnClickListener { Sfx.play("tap"); onClick() } }
        fun line() = View(c).apply { setBackgroundColor(0x12000000); layoutParams = LinearLayout.LayoutParams(-1, 1).apply { marginStart = c.dp(14); marginEnd = c.dp(14) } }
        if (!showOther) {
            val icons = mapOf("Fajr" to "star", "Dhuhr" to "sun", "Asr" to "sun", "Maghrib" to "moon", "Isha" to "moon")
            w.forEachIndexed { i, x ->
                val t: CharSequence = if (x.name == "Fajr") SpannableStringBuilder(timeSpan(x.start)).append("  -  ").append(timeSpan(x.end, C.RED)) else timeSpan(x.start)
                box.addView(row(icons[x.name] ?: "sun", x.name, t, now >= x.start && now < x.end, x.name, x.name in done) { showDetail(x) })
                if (i < w.size - 1) box.addView(line()) }
        } else {
            val sunrise = w[0].end; val maghrib = w[3].start; val nextFajr = w[4].end
            val night = nextFajr - maghrib
            val list = listOf(Triple("sun", "Sunrise", sunrise), Triple("sun", "Ishraq", sunrise + 20 * 60_000L), Triple("moon", "Islamic midnight", maghrib + night / 2), Triple("star", "Tahajjud (last third)", nextFajr - night / 3))
            list.forEachIndexed { i, it -> box.addView(row(it.first, it.second, timeSpan(it.third), false, null, false, null)); if (i < list.size - 1) box.addView(line()) }
        }
        fun seg(t: String, on: Boolean, v: Boolean) = c.text(t, 14f, if (on) C.ON else C.TEXT, true).apply { gravity = Gravity.CENTER; setPadding(c.dp(22), c.dp(10), c.dp(22), c.dp(10))
            background = if (on) round(C.ACCENT2, c.dp(20)) else null; setOnClickListener { Sfx.play("tap"); showOther = v; refresh() } }
        val toggle = LinearLayout(c).apply { gravity = Gravity.CENTER; background = GradientDrawable().apply { setColor(C.CARD); cornerRadius = c.dp(24).toFloat(); setStroke(c.dp(1), 0x14000000) }
            setPadding(c.dp(3), c.dp(3), c.dp(3), c.dp(3)); addView(seg("Fard Times", !showOther, false)); addView(seg("Other Times", showOther, true)) }
        root.addView(c.card(box))
        root.addView(LinearLayout(c).apply { gravity = Gravity.CENTER; setPadding(0, 0, 0, c.dp(10)); addView(toggle) })
    }

    /** Tap on a prayer: its time window, status and the phone lock for it (switch on or off, same as the Prayers tab). */
    private fun showDetail(x: Scheduler.Win) {
        val now = System.currentTimeMillis()
        val prayed = x.name in Game.doneOn(Scheduler.dayKey(x.start))
        val on = x.name in Store.enabled
        val running = now >= x.start && now < x.end
        val status = when { prayed -> "Prayed"; running -> "Time is running now"; now >= x.end -> if (on) "Time is over. Not prayed" else "Time is over"; else -> "Coming up" }
        val range = if (x.name == "Isha") fmtTime(x.start) + "  to  Fajr" else fmtTime(x.start) + "  to  " + fmtTime(x.end)
        val left = x.end - now
        val extra = if (running) "\nTime left: %dh %02dm".format(left / 3_600_000, left / 60_000 % 60) else ""
        Pop.show(requireActivity(), Scheduler.ICON.getValue(x.name), x.name + "  " + (Scheduler.ARABIC[x.name] ?: ""),
            "$range\n$status$extra\nPhone lock: " + (if (on) "On" else "Off"), primary = "OK", tone = if (prayed) "good" else "info",
            secondary = if (on) "Switch lock off" else "Switch lock on",
            onSecondary = { val s = Store.enabled.toMutableSet(); if (on) s.remove(x.name) else s.add(x.name); Store.enabled = s; refresh() }, sound = false)
    }

    private val SHORT = linkedMapOf("quran" to ("book" to "Quran"), "qibla" to ("compass" to "Qibla"), "hijri" to ("calendar" to "Hijri Calendar"),
        "durood" to ("heart" to "Durood"), "tasbeeh" to ("beads" to "Tasbeeh"))

    private fun open(id: String, main: MainActivity) {
        when (id) {
            "quran" -> main.select(2)
            "qibla" -> main.openQibla()
            "hijri" -> main.openHijri()
            "durood" -> main.openDurood()
            else -> main.openTasbeeh()
        }
    }

    private fun editShortcuts() {
        val ids = SHORT.keys.toList(); val sel = Store.shortcuts
        val checked = BooleanArray(ids.size) { ids[it] in sel }
        androidx.appcompat.app.AlertDialog.Builder(requireActivity())
            .setTitle("Edit shortcuts")
            .setMultiChoiceItems(ids.map { SHORT.getValue(it).second }.toTypedArray(), checked) { _, i, on -> checked[i] = on }
            .setPositiveButton("Save") { _, _ -> Store.shortcuts = ids.filterIndexed { i, _ -> checked[i] }.ifEmpty { listOf("quran") }; refresh() }
            .setNegativeButton("Cancel", null).show()
    }

    private fun shortcuts(c: android.content.Context, root: LinearLayout, main: MainActivity) {
        fun tile(id: String) = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL; setPadding(0, c.dp(10), 0, c.dp(10))
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
            addView(c.icon(SHORT.getValue(id).first, 34, C.TEXT)); addView(c.text(SHORT.getValue(id).second, 13f, C.TEXT, true).apply { gravity = Gravity.CENTER; setPadding(c.dp(2), c.dp(8), c.dp(2), 0) })
            setOnClickListener { Sfx.play("tap"); Sfx.buzz(10); open(id, main) } }
        root.addView(LinearLayout(c).apply { gravity = Gravity.CENTER_VERTICAL; setPadding(c.dp(4), c.dp(8), c.dp(4), c.dp(4))
            addView(c.text("My Shortcuts", 18f, C.TEXT, true).apply { layoutParams = LinearLayout.LayoutParams(0, -2, 1f) })
            addView(c.text("Edit Shortcut", 13f, 0xFF1F6FEB.toInt(), true).apply { setOnClickListener { Sfx.play("tap"); editShortcuts() } })
            addView(c.icon("pencil", 14, 0xFF1F6FEB.toInt()).apply { (layoutParams as LinearLayout.LayoutParams).marginStart = c.dp(5) }) })
        val ids = Store.shortcuts.filter { it in SHORT }
        ids.chunked(4).forEach { chunk ->
            root.addView(LinearLayout(c).apply { layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = c.dp(6) }
                chunk.forEach { addView(tile(it)) }
                repeat(4 - chunk.size) { addView(View(c), LinearLayout.LayoutParams(0, 1, 1f)) } }) }
        root.addView(View(c).apply { setBackgroundColor(0x12000000); layoutParams = LinearLayout.LayoutParams(-1, 1).apply { topMargin = c.dp(6); bottomMargin = c.dp(16) } })
    }
}
