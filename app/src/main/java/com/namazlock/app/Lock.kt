package com.namazlock.app

import android.content.Context
import android.os.SystemClock

/** Lock state and clock-tamper guard. The lock stays on until the prayer is unlocked with proof (no time limit). */
object Lock {
    fun begin(name: String, winStart: Long, winEnd: Long) {
        Store.lockName = name; Store.lockWinStart = winStart; Store.lockEnd = winEnd
        Store.lockStart = System.currentTimeMillis(); Store.lockElapsed = SystemClock.elapsedRealtime()
        Store.lockActive = true
        Store.sp.edit().putLong("guard_wall", System.currentTimeMillis()).putLong("guard_el", SystemClock.elapsedRealtime()).apply()
    }

    fun release() { Store.lockActive = false }

    /** Milliseconds since the lock began, measured with the monotonic clock so changing the phone's date/time does not help. */
    fun sinceStart(): Long {
        val el = SystemClock.elapsedRealtime()
        return if (Store.lockElapsed in 1..el) el - Store.lockElapsed else (System.currentTimeMillis() - Store.lockStart).coerceAtLeast(0)
    }

    /** Time left in the prayer window. Negative = window is over (qaza time). */
    fun windowLeft(): Long = Store.lockEnd - System.currentTimeMillis()

    /** True when the wall clock jumped away from the monotonic clock (someone changed date/time). Applies a penalty once per jump. */
    fun checkClock(c: Context): Boolean {
        val sp = Store.sp; val w = System.currentTimeMillis(); val e = SystemClock.elapsedRealtime()
        val lw = sp.getLong("guard_wall", 0); val le = sp.getLong("guard_el", 0)
        sp.edit().putLong("guard_wall", w).putLong("guard_el", e).apply()
        if (lw == 0L || le == 0L || e < le) return false          // first run or phone rebooted
        val drift = Math.abs((w - lw) - (e - le))
        if (drift < 3 * 60_000L) return false
        if (Store.lockActive) { Game.penalty(c, 20, "Date/time was changed"); Store.lockElapsed = e }   // restart the wait
        return true
    }
}
