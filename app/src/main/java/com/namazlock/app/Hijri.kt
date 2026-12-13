package com.namazlock.app

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.format.TextStyle
import java.time.temporal.ChronoField
import java.util.Locale

/** Islamic (Hijri) calendar helper. Uses Android's built-in Umm al-Qura calendar, plus a +-2 day adjustment you can set in Settings (moon sighting can differ by a day). */
object Hijri {
    val MONTHS = listOf("Muharram-ul-Haram", "Safar-ul-Muzaffar", "Rabi-ul-Awwal", "Rabi-ul-Aakhir", "Jamadi-ul-Awwal", "Jamadi-ul-Aakhir",
        "Rajab-ul-Murajjab", "Shaban-ul-Moazzam", "Ramadan-ul-Mubarak", "Shawwal-ul-Mukarram", "Zil-Qadah", "Zil-Hajjah")
    /** The four sacred months. */
    val SACRED = setOf(1, 7, 11, 12)

    data class Ev(val m: Int, val d: Int, val name: String, val big: Boolean = false)
    val EVENTS = listOf(
        Ev(1, 1, "Islamic New Year", true), Ev(1, 10, "Ashura"), Ev(3, 12, "Eid Milad-un-Nabi", true), Ev(4, 11, "Gyarvi Sharif"),
        Ev(7, 1, "Rajab begins"), Ev(7, 27, "Shab-e-Meraj"), Ev(8, 15, "Shab-e-Barat"), Ev(9, 1, "Ramadan begins (first roza)", true),
        Ev(9, 27, "Shab-e-Qadr (27th night)"), Ev(10, 1, "Eid-ul-Fitr", true), Ev(12, 1, "Zil-Hajjah begins (first 10 days)"),
        Ev(12, 9, "Day of Arafah"), Ev(12, 10, "Eid-ul-Adha", true))

    fun eventsOn(m: Int, d: Int): List<Ev> = EVENTS.filter { it.m == m && it.d == d }

    /** Hijri date for an English date, with the Settings adjustment applied. */
    fun of(g: LocalDate): HijrahDate = HijrahDate.from(g.plusDays(Store.hijriAdj.toLong()))

    /** English date of a Hijri day, with the Settings adjustment applied. */
    fun greg(y: Int, m: Int, d: Int): LocalDate = LocalDate.from(HijrahDate.of(y, m, d)).minusDays(Store.hijriAdj.toLong())

    fun today(): HijrahDate = of(LocalDate.now())
    fun year(h: HijrahDate) = h.get(ChronoField.YEAR)
    fun month(h: HijrahDate) = h.get(ChronoField.MONTH_OF_YEAR)
    fun day(h: HijrahDate) = h.get(ChronoField.DAY_OF_MONTH)

    /** "2 Rajab-ul-Murajjab 1448 Sat" */
    fun todayLine(): String = try {
        val h = today()
        "${day(h)} ${MONTHS[month(h) - 1]} ${year(h)} " + LocalDate.now().dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
    } catch (e: Exception) { "" }

    /** The next Islamic event from today (today counts), and how many days away it is. */
    fun nextEvent(bigOnly: Boolean = false): Pair<Ev, Int>? {
        val start = LocalDate.now()
        for (i in 0..400) {
            val h = of(start.plusDays(i.toLong()))
            val ev = eventsOn(month(h), day(h)).firstOrNull { !bigOnly || it.big }
            if (ev != null) return ev to i
        }
        return null
    }

    fun isFriday(g: LocalDate) = g.dayOfWeek == DayOfWeek.FRIDAY
}
