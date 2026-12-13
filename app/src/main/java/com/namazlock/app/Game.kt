package com.namazlock.app

import android.content.Context
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.*

object Game {
    data class Badge(val id: String, val icon: String, val name: String, val desc: String)
    data class Level(val at: Int, val icon: String, val name: String)
    data class Result(val points: Int, val newBadges: List<Badge>, val levelUp: String?, val dayComplete: Boolean, val duplicate: Boolean, val streak: Int, val qaza: Boolean = false, val early: Boolean = false)

    val BADGES = listOf(
        Badge("first", "star", "First Step", "Verify your first prayer"),
        Badge("perfect", "rainbow", "Perfect Day", "Complete all prayers in one day"),
        Badge("streak3", "flame", "On Fire", "3-day streak"),
        Badge("streak7", "rocket", "Rocket Week", "7-day streak"),
        Badge("streak30", "trophy", "Champion", "30-day streak"),
        Badge("fajr7", "sunrise", "Fajr Hero", "Pray Fajr 7 times"),
        Badge("p50", "mosque", "Mosque Builder", "Verify 50 prayers"),
        Badge("tasbeeh10", "beads", "Tasbeeh Star", "Finish 10 tasbeeh rounds"),
        Badge("q100", "book", "Reader", "Read 100 ayahs of the Quran"),
        Badge("q1000", "bookmark", "Quran Lover", "Read 1000 ayahs of the Quran"),
        Badge("early10", "bell", "Always Early", "Pray on time, early in the window, 10 times")
    )
    val LEVELS = listOf(Level(0, "seed", "Seedling"), Level(100, "star", "Star"), Level(300, "moon", "Moon"),
        Level(700, "lantern", "Lantern"), Level(1500, "shield", "Guardian"), Level(3000, "crown", "Noor Master"))
    val TIPS = listOf(
        "After prayer, say SubhanAllah 33, Alhamdulillah 33, Allahu Akbar 34.",
        "Fajr means dawn, the quiet start of your day.",
        "The Quran says remembering Allah gives hearts peace.",
        "Pray on time. It is among the most loved deeds to Allah.",
        "Say Bismillah before you begin anything.",
        "Muslims face the Qibla, towards the Kaaba in Makkah, when praying.",
        "There are 5 daily prayers: Fajr, Dhuhr, Asr, Maghrib, Isha.",
        "In Hanafi fiqh, Asr begins when a shadow is twice the object's length.",
        "A small smile is charity too. Start your day kindly.",
        "Make wudu calmly. Take your time before you meet Allah."
    )

    private val sp get() = Store.sp
    private fun fmt(off: Int) = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(System.currentTimeMillis() + off * 86_400_000L))
    fun today() = fmt(0)
    val unit get() = if (Store.kids) "stars" else "points"

    fun doneToday(c: Context? = null): Set<String> = doneOn(today())
    fun doneOn(day: String): Set<String> = sp.getStringSet("done:" + day, emptySet())!!
    fun total(c: Context? = null) = sp.getInt("total", 0)
    fun streak(c: Context? = null): Int { val d = sp.getString("streak_day", ""); return if (d == today() || d == fmt(-1)) sp.getInt("streak", 0) else 0 }
    fun bestStreak() = maxOf(sp.getInt("best", 0), streak())
    fun totalPrayers() = sp.getInt("prayers", 0)
    fun perfectDays() = sp.getInt("perfect", 0)
    fun earned(c: Context? = null): Set<String> = sp.getStringSet("badges", emptySet())!!
    fun level(t: Int) = LEVELS.last { t >= it.at }
    fun nextLevelAt(t: Int) = LEVELS.firstOrNull { it.at > t }?.at ?: LEVELS.last().at

    /** (day label, prayers done) for the last n days, oldest first. */
    fun lastDays(n: Int): List<Pair<String, Int>> {
        val df = SimpleDateFormat("yyyy-MM-dd", Locale.US); val lf = SimpleDateFormat("EEE", Locale.getDefault())
        return (n - 1 downTo 0).map { off -> val d = Date(System.currentTimeMillis() - off * 86_400_000L)
            lf.format(d).take(3) to (sp.getStringSet("done:" + df.format(d), emptySet())?.size ?: 0) }
    }

    private fun log(delta: Int, reason: String) {
        val old = sp.getString("plog", "") ?: ""
        val lines = (listOf("${System.currentTimeMillis()}|$delta|$reason") + old.split("\n").filter { it.isNotBlank() }).take(40)
        sp.edit().putString("plog", lines.joinToString("\n")).apply()
    }
    data class Entry(val time: Long, val delta: Int, val reason: String)
    fun history(): List<Entry> = (sp.getString("plog", "") ?: "").split("\n").filter { it.isNotBlank() }.mapNotNull {
        val p = it.split("|", limit = 3); if (p.size < 3) null else Entry(p[0].toLongOrNull() ?: 0, p[1].toIntOrNull() ?: 0, p[2]) }

    fun addPoints(c: Context, pts: Int, reason: String = ""): String? {
        val old = level(total()); val t = maxOf(0, total() + pts); sp.edit().putInt("total", t).apply()
        if (reason.isNotEmpty()) log(pts, reason)
        Family.push(c)
        return if (level(t) != old && pts > 0) level(t).name else null
    }

    /** Takes points away (missed prayer, cheating). Never goes below 0. */
    fun penalty(c: Context, pts: Int, reason: String) { addPoints(c, -pts, reason) }

    /** Every enabled prayer whose time window is over and was not prayed loses points and breaks the streak. Runs once per missed prayer. */
    fun settleMissed(c: Context): List<String> {
        if (!Store.hasLocation) return emptyList()
        val since = sp.getLong("penalty_since", 0); if (since == 0L) return emptyList()
        val now = System.currentTimeMillis(); val hit = ArrayList<String>()
        for (w in Scheduler.allWindows()) {
            if (w.end > now || w.start < since || w.name !in Store.enabled) continue
            val day = Scheduler.dayKey(w.start); val key = "missed:$day:${w.name}"
            if (w.name in doneOn(day) || sp.getBoolean(key, false)) continue
            sp.edit().putBoolean(key, true).putInt("missed_total", sp.getInt("missed_total", 0) + 1).putInt("streak", 0).putString("streak_day", "").apply()
            penalty(c, MISS_PENALTY, "Missed ${w.name}"); hit.add(w.name)
        }
        return hit
    }
    const val MISS_PENALTY = 10
    fun missedTotal() = sp.getInt("missed_total", 0)

    fun award(c: Context, name: String, winStart: Long = System.currentTimeMillis(), winEnd: Long = 0L): Result {
        val now = System.currentTimeMillis(); val day = Scheduler.dayKey(winStart)
        val late = winEnd in 1 until now
        val done = doneOn(day).toMutableSet()
        if (name in done) return Result(0, emptyList(), null, false, true, streak())
        if (late) {                                  // qaza: prayed after the time. Small reward, penalty stays, no streak.
            sp.edit().putInt("prayers", totalPrayers() + 1).apply()
            val lv = addPoints(c, 5, "Qaza $name"); return Result(5, emptyList(), lv, false, false, streak(), qaza = true)
        }
        done.add(name)
        var pts = 10 + if (name == "Fajr") 5 else 0
        val early = winEnd > winStart && (now - winStart) <= (winEnd - winStart) * 0.3
        if (early) { pts += 3; sp.edit().putInt("early", sp.getInt("early", 0) + 1).apply() }
        val complete = done.containsAll(Store.enabled)
        var st = streak()
        val e = sp.edit().putStringSet("done:$day", done).putInt("prayers", totalPrayers() + 1)
        if (name == "Fajr") e.putInt("fajr", sp.getInt("fajr", 0) + 1)
        if (complete) {
            st = if (sp.getString("streak_day", "") == fmt(-1)) sp.getInt("streak", 0) + 1 else 1
            pts += 20 + 2 * minOf(st, 10)
            e.putInt("streak", st).putString("streak_day", today()).putInt("perfect", perfectDays() + 1).putInt("best", maxOf(st, sp.getInt("best", 0)))
        }
        e.apply()
        val lv = addPoints(c, pts, "Prayed $name" + if (early) " (early)" else "")
        val have = earned()
        val ids = buildList {
            add("first"); if (complete) add("perfect"); if (st >= 3) add("streak3"); if (st >= 7) add("streak7"); if (st >= 30) add("streak30")
            if (sp.getInt("fajr", 0) >= 7) add("fajr7"); if (totalPrayers() >= 50) add("p50"); if (sp.getInt("early", 0) >= 10) add("early10")
        }.filter { it !in have }
        sp.edit().putStringSet("badges", have + ids).apply()
        return Result(pts, BADGES.filter { it.id in ids }, lv, complete, false, st, early = early)
    }

    /** Quran reading reward: 2 points for every 10 ayahs read, max 10 points a day. */
    fun quranAyahRead(c: Context): Int {
        val n = sp.getInt("q_ayahs", 0) + 1
        sp.edit().putInt("q_ayahs", n).apply()
        val have = earned(); val add = ArrayList<String>()
        if (n >= 100 && "q100" !in have) add.add("q100"); if (n >= 1000 && "q1000" !in have) add.add("q1000")
        if (add.isNotEmpty()) sp.edit().putStringSet("badges", have + add).apply()
        if (n % 10 != 0) return 0
        val key = "q_pts:" + today(); val d = sp.getInt(key, 0)
        if (d >= 5) return 0
        sp.edit().putInt(key, d + 1).apply(); addPoints(c, 2, "Quran reading"); return 2
    }
    fun quranAyahs() = sp.getInt("q_ayahs", 0)

    /** Called when one 33/33/34 tasbeeh phase is finished. Returns points given (max 5 phases a day). */
    fun tasbeehPhaseDone(c: Context): Int {
        val key = "tasbeeh:" + today(); val r = sp.getInt(key, 0)
        if (r >= 5) return 0
        val rounds = sp.getInt("tasbeeh_rounds", 0) + 1
        sp.edit().putInt(key, r + 1).putInt("tasbeeh_rounds", rounds).apply()
        addPoints(c, 3, "Tasbeeh")
        if (rounds >= 10) sp.edit().putStringSet("badges", earned() + "tasbeeh10").apply()
        return 3
    }

    fun resetProgress() {
        val e = sp.edit()
        val fixed = setOf("total", "streak", "streak_day", "best", "prayers", "fajr", "perfect", "badges", "tasbeeh_rounds", "plog", "missed_total", "early", "q_ayahs")
        sp.all.keys.filter { it in fixed || it.startsWith("done:") || it.startsWith("tasbeeh:") || it.startsWith("missed:") || it.startsWith("q_pts:") }.forEach { e.remove(it) }
        e.apply()
    }

    fun todayRow(c: Context): View = LinearLayout(c).apply {
        val done = doneToday()
        Scheduler.NAMES.forEach { n -> addView(LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
            addView(c.icon(if (n in done) "check" else "empty", 30, if (n in done) C.ACCENT else C.SUB)); addView(c.text(n, 12f, C.SUB).apply { gravity = Gravity.CENTER }) }) }
    }

    fun celebrate(a: AppCompatActivity, r: Result, onClose: () -> Unit) {
        val lay = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL; setPadding(a.dp(24), a.dp(28), a.dp(24), a.dp(20)); background = round(C.BG, a.dp(24)) }
        Sfx.play(if (r.levelUp != null) "level" else "success"); Sfx.buzz(60)
        val star = a.icon("star", 72); lay.addView(star); lay.addView(a.text(if (Store.name.isNotEmpty()) "Maa shaa Allah, ${Store.name}" else "Maa shaa Allah", 24f, C.TEXT, true).apply { setPadding(0, a.dp(10), 0, a.dp(4)) })
        var ptsTv: TextView? = null
        if (r.duplicate) lay.addView(a.text("Phone unlocked.", 15f, C.SUB))
        else {
            ptsTv = a.text("+0 $unit", 34f, C.ACCENT, true); lay.addView(ptsTv)
            lay.addView(a.iconText("flame", "${r.streak}-day streak"))
            if (r.qaza) lay.addView(a.iconText("clock", "Qaza prayer. The missed-prayer penalty stays.", 20, C.SUB))
            if (r.early) lay.addView(a.iconText("bell", "Early bonus +3"))
            if (r.dayComplete) lay.addView(a.iconText("rainbow", "Perfect Day bonus"))
            r.levelUp?.let { lay.addView(a.iconText("crown", "Level up: $it")) }
            r.newBadges.forEach { lay.addView(a.iconText(it.icon, "New badge: ${it.name}")) }
        }
        val d = AlertDialog.Builder(a).setView(lay).setCancelable(false).create()
        lay.addView(a.button("Alhamdulillah") { d.dismiss(); onClose() }.apply { (layoutParams as LinearLayout.LayoutParams).topMargin = a.dp(18) })
        d.window?.setBackgroundDrawableResource(android.R.color.transparent); d.show()
        star.scaleX = 0f; star.scaleY = 0f; star.rotation = -120f
        star.animate().scaleX(1f).scaleY(1f).rotation(0f).setDuration(800).setInterpolator(android.view.animation.OvershootInterpolator(2.5f)).start()
        if (!r.duplicate) android.animation.ValueAnimator.ofInt(0, r.points).setDuration(1000).apply { addUpdateListener { ptsTv?.text = "+${it.animatedValue} $unit" } }.start()
    }
}
