package com.namazlock.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.Madhab
import com.batoulapps.adhan.PrayerTimes
import com.batoulapps.adhan.data.DateComponents
import java.util.Date

object Scheduler {
    val NAMES = listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha")
    val ARABIC = mapOf("Fajr" to "الفجر", "Dhuhr" to "الظهر", "Asr" to "العصر", "Maghrib" to "المغرب", "Isha" to "العشاء")
    val ICON = mapOf("Fajr" to "sunrise", "Dhuhr" to "sun", "Asr" to "sun", "Maghrib" to "sunrise", "Isha" to "moon")
    val METHODS = linkedMapOf(
        "KARACHI" to "Karachi (common for Hanafi)",
        "MUSLIM_WORLD_LEAGUE" to "Muslim World League",
        "EGYPTIAN" to "Egyptian General Authority",
        "UMM_AL_QURA" to "Umm al-Qura (Makkah)",
        "NORTH_AMERICA" to "ISNA (North America)"
    )

    fun prefs(c: Context) = Store.sp

    /** Five prayer times for a day. Asr always uses the Hanafi rule (shadow = 2x). */
    fun timesFor(lat: Double, lon: Double, day: Date): List<Date> {
        val p = CalculationMethod.valueOf(Store.method).parameters
        p.madhab = Madhab.HANAFI
        val t = PrayerTimes(Coordinates(lat, lon), DateComponents.from(day), p)
        return listOf(t.fajr, t.dhuhr, t.asr, t.maghrib, t.isha)
    }

    data class Win(val name: String, val start: Long, val end: Long)

    /** Prayer time windows: Fajr to sunrise, Dhuhr to Asr, Asr to Maghrib, Maghrib to Isha, Isha to next Fajr. */
    fun windowsFor(day: Date): List<Win> {
        val p = CalculationMethod.valueOf(Store.method).parameters; p.madhab = Madhab.HANAFI
        val t = PrayerTimes(Coordinates(Store.lat, Store.lon), DateComponents.from(day), p)
        val nextFajr = PrayerTimes(Coordinates(Store.lat, Store.lon), DateComponents.from(Date(day.time + 86_400_000L)), p).fajr
        return listOf(Win("Fajr", t.fajr.time, t.sunrise.time), Win("Dhuhr", t.dhuhr.time, t.asr.time), Win("Asr", t.asr.time, t.maghrib.time),
            Win("Maghrib", t.maghrib.time, t.isha.time), Win("Isha", t.isha.time, nextFajr.time))
    }
    /** All windows from yesterday to tomorrow, oldest first. */
    fun allWindows(): List<Win> {
        if (!Store.hasLocation) return emptyList()
        val now = System.currentTimeMillis()
        return (-1..1).flatMap { windowsFor(Date(now + it * 86_400_000L)) }.sortedBy { it.start }
    }
    fun dayKey(ms: Long) = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(Date(ms))

    data class Next(val name: String, val time: Date, val prev: Date)

    fun next(): Next? {
        if (!Store.hasLocation) return null
        val now = System.currentTimeMillis()
        val all = ArrayList<Pair<String, Date>>()
        for (d in -1..1) timesFor(Store.lat, Store.lon, Date(now + d * 86_400_000L)).forEachIndexed { i, t -> all.add(NAMES[i] to t) }
        val idx = all.indexOfFirst { it.second.time > now }
        return if (idx > 0) Next(all[idx].first, all[idx].second, all[idx - 1].second) else null
    }

    fun scheduleAll(c: Context) {
        if (!Store.hasLocation) return
        val am = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val now = System.currentTimeMillis()
        for (d in 0..1) timesFor(Store.lat, Store.lon, Date(now + d * 86_400_000L)).forEachIndexed { i, t ->
            if (t.time > now) {
                val pi = PendingIntent.getBroadcast(c, d * 10 + i, Intent(c, AlarmReceiver::class.java).putExtra("name", NAMES[i]),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                if (android.os.Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t.time, pi)
                else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t.time, pi)
            }
        }
        // second alarm at the end of every prayer window: settles missed prayers even if the phone is idle
        allWindows().forEachIndexed { k, w ->
            if (w.end > now) {
                val pi = PendingIntent.getBroadcast(c, 100 + k, Intent(c, AlarmReceiver::class.java).putExtra("name", w.name).putExtra("end", true),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                if (android.os.Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, w.end, pi)
                else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, w.end, pi)
            }
        }
    }
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val name = i.getStringExtra("name") ?: return
        Scheduler.scheduleAll(c)
        if (i.getBooleanExtra("end", false)) { Game.settleMissed(c); return }
        Game.settleMissed(c)                       // a new prayer starting means the old one is over
        if (name !in Store.enabled) return
        val now = System.currentTimeMillis()
        val w = Scheduler.allWindows().lastOrNull { it.name == name && it.start <= now + 60_000 }
        Lock.begin(name, w?.start ?: now, w?.end ?: (now + 60 * 60_000L))
        LockService.instance?.showLock()
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) = Scheduler.scheduleAll(c)
}
