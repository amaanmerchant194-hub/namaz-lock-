package com.namazlock.app

import android.content.Context
import android.content.SharedPreferences
import java.security.MessageDigest

/** Single place for all saved settings. Everything lives on this phone (local storage). */
object Store {
    lateinit var sp: SharedPreferences
        private set

    fun init(c: Context) { sp = c.applicationContext.getSharedPreferences("namaz", Context.MODE_PRIVATE) }

    private fun b(k: String, d: Boolean) = sp.getBoolean(k, d)
    private fun s(k: String, d: String) = sp.getString(k, d) ?: d

    var onboarded: Boolean
        get() = b("onboarded", false)
        set(v) = sp.edit().putBoolean("onboarded", v).apply()
    var kids: Boolean
        get() = b("kids", false)
        set(v) = sp.edit().putBoolean("kids", v).apply()
    var calm: Boolean
        get() = b("calm", false)
        set(v) = sp.edit().putBoolean("calm", v).apply()
    var sound: Boolean
        get() = b("sound", true)
        set(v) = sp.edit().putBoolean("sound", v).apply()
    var haptics: Boolean
        get() = b("haptics", true)
        set(v) = sp.edit().putBoolean("haptics", v).apply()
    var minWait: Int
        get() = sp.getInt("min_wait", 5)
        set(v) = sp.edit().putInt("min_wait", v).apply()
    var method: String
        get() = s("method", "KARACHI")
        set(v) = sp.edit().putString("method", v).apply()
    var enabled: Set<String>
        get() = sp.getStringSet("enabled", Scheduler.NAMES.toSet()) ?: Scheduler.NAMES.toSet()
        set(v) = sp.edit().putStringSet("enabled", v).apply()

    // ---- look & feel ----
    var uiFont: String                      // poppins | amiri | system
        get() = s("ui_font", "poppins")
        set(v) = sp.edit().putString("ui_font", v).apply()
    var quranSize: Int
        get() = sp.getInt("quran_size", 30)
        set(v) = sp.edit().putInt("quran_size", v).apply()
    var roman: Boolean                      // show Roman (English letters) reading under each Arabic ayah
        get() = b("roman", true)
        set(v) = sp.edit().putBoolean("roman", v).apply()
    var readerTheme: String                 // dark | paper
        get() = s("reader_theme", "dark")
        set(v) = sp.edit().putString("reader_theme", v).apply()
    var translation: String                 // hi | ur | ru (Roman Urdu) | off
        get() = s("translation", "hi")
        set(v) = sp.edit().putString("translation", v).apply()
    var reciter: String
        get() = s("reciter", "Alafasy_128kbps")
        set(v) = sp.edit().putString("reciter", v).apply()

    // ---- Hijri calendar and Home shortcuts ----
    var hijriAdj: Int                       // -2..+2 days, for local moon sighting
        get() = sp.getInt("hijri_adj", 0)
        set(v) = sp.edit().putInt("hijri_adj", v.coerceIn(-2, 2)).apply()
    var shortcuts: List<String>
        get() = s("shortcuts", "quran,qibla,hijri").split(",").filter { it.isNotBlank() }
        set(v) = sp.edit().putString("shortcuts", v.joinToString(",")).apply()

    // ---- local profile / login (no Firebase) ----
    var name: String
        get() = s("p_name", "")
        set(v) = sp.edit().putString("p_name", v.trim()).apply()
    var city: String
        get() = s("p_city", "")
        set(v) = sp.edit().putString("p_city", v.trim()).apply()
    var about: String
        get() = s("p_about", "")
        set(v) = sp.edit().putString("p_about", v.trim()).apply()
    /** True once the person has created a local account (name + PIN). */
    var hasAccount: Boolean
        get() = b("acct", false)
        set(v) = sp.edit().putBoolean("acct", v).apply()
    var welcomed: Boolean
        get() = b("welcomed", false)
        set(v) = sp.edit().putBoolean("welcomed", v).apply()
    val hasPin: Boolean get() = s("p_pin", "").isNotEmpty()
    fun setPin(pin: String?) {
        if (pin.isNullOrEmpty()) { sp.edit().remove("p_pin").remove("p_salt").apply(); return }
        val salt = java.util.UUID.randomUUID().toString()
        sp.edit().putString("p_salt", salt).putString("p_pin", hash(pin, salt)).apply()
    }
    fun checkPin(pin: String) = hasPin && hash(pin, s("p_salt", "")) == s("p_pin", "")
    private fun hash(p: String, salt: String) = MessageDigest.getInstance("SHA-256").digest((salt + p).toByteArray()).joinToString("") { "%02x".format(it) }
    val displayName: String get() = name.ifEmpty { "Friend" }

    val hasLocation: Boolean get() = sp.contains("lat")
    var lat: Double
        get() = Double.fromBits(sp.getLong("lat", 0))
        set(v) = sp.edit().putLong("lat", v.toBits()).apply()
    var lon: Double
        get() = Double.fromBits(sp.getLong("lon", 0))
        set(v) = sp.edit().putLong("lon", v.toBits()).apply()

    // ---- lock state: stays on until the prayer is unlocked with proof ----
    var lockActive: Boolean
        get() = b("lock_active", false)
        set(v) = sp.edit().putBoolean("lock_active", v).apply()
    var lockName: String
        get() = s("lock_name", "Namaz")
        set(v) = sp.edit().putString("lock_name", v).apply()
    var lockStart: Long                     // wall clock, ms
        get() = sp.getLong("lock_start", 0)
        set(v) = sp.edit().putLong("lock_start", v).apply()
    var lockEnd: Long                       // end of the prayer time window, wall clock ms
        get() = sp.getLong("lock_end", 0)
        set(v) = sp.edit().putLong("lock_end", v).apply()
    var lockWinStart: Long
        get() = sp.getLong("lock_win_start", 0)
        set(v) = sp.edit().putLong("lock_win_start", v).apply()
    var lockElapsed: Long                   // SystemClock.elapsedRealtime() at lock start (clock-change proof)
        get() = sp.getLong("lock_elapsed", 0)
        set(v) = sp.edit().putLong("lock_elapsed", v).apply()
}
