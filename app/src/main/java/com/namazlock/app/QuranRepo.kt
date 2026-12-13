package com.namazlock.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Quran text from assets/quran (Indo-Pak script + Hindi + Urdu), loaded one surah at a time. Bookmarks are saved on this phone. */
object QuranRepo {
    class Surah(val n: Int, val en: String, val ar: String, val tr: String, val place: String, val count: Int)
    class Data(val ar: List<String>, val hi: List<String>, val ur: List<String>, val roman: List<String>, val ru: List<String>)

    val RECITERS = linkedMapOf(
        "Alafasy_128kbps" to "Mishary Alafasy (sweet, clear)",
        "Abdul_Basit_Murattal_192kbps" to "Abdul Basit (Murattal)",
        "Abdurrahmaan_As-Sudais_192kbps" to "Abdur Rahman As-Sudais",
        "Husary_128kbps" to "Mahmoud Khalil Al-Husary",
        "Minshawy_Murattal_128kbps" to "Al-Minshawi (Murattal)",
        "Maher_AlMuaiqly_128kbps" to "Maher Al-Muaiqly"
    )

    private var meta: List<Surah>? = null
    private val cache = HashMap<Int, Data>()

    fun surahs(c: Context): List<Surah> = meta ?: run {
        val arr = JSONArray(c.assets.open("quran/meta.json").bufferedReader(Charsets.UTF_8).use { it.readText() })
        (0 until arr.length()).map { val o = arr.getJSONObject(it); Surah(o.getInt("n"), o.getString("en"), o.getString("ar"), o.getString("tr"), o.getString("pl"), o.getInt("c")) }.also { meta = it }
    }

    fun load(c: Context, n: Int): Data = cache.getOrPut(n) {
        val o = JSONObject(c.assets.open("quran/q$n.json").bufferedReader(Charsets.UTF_8).use { it.readText() })
        fun l(k: String) = o.getJSONArray(k).let { a -> (0 until a.length()).map { a.getString(it) } }
        Data(l("a"), l("h"), l("u"), l("r"), l("ru"))
    }

    fun audioUrl(surah: Int, ayah: Int) = "https://everyayah.com/data/${Store.reciter}/%03d%03d.mp3".format(surah, ayah)

    /** A short list of well-known ayahs; one is shown each day. */
    private val DAILY = listOf(2 to 255, 94 to 5, 2 to 286, 3 to 139, 13 to 28, 65 to 3, 39 to 53, 2 to 152, 20 to 114, 55 to 13,
        112 to 1, 59 to 22, 29 to 45, 2 to 186, 40 to 60, 2 to 153, 93 to 3, 3 to 173, 94 to 6, 2 to 45)
    fun ayahOfTheDay(): Pair<Int, Int> = DAILY[java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_YEAR) % DAILY.size]

    /** Text for the "translation" line under an ayah, following the user's choice in Settings. */
    fun translationOf(d: Data, i: Int): String = when (Store.translation) { "hi" -> d.hi[i]; "ur" -> d.ur[i]; "ru" -> d.ru[i]; else -> "" }

    // ---- last read (automatic bookmark) ----
    fun setLast(surah: Int, ayah: Int) { Store.sp.edit().putInt("q_last_s", surah).putInt("q_last_a", ayah).apply() }
    fun lastSurah() = Store.sp.getInt("q_last_s", 0)
    fun lastAyah() = Store.sp.getInt("q_last_a", 1)

    // ---- manual bookmarks: "surah:ayah" ----
    fun bookmarks(): List<Pair<Int, Int>> = (Store.sp.getStringSet("q_marks", emptySet()) ?: emptySet()).mapNotNull {
        val p = it.split(":"); if (p.size == 2) (p[0].toIntOrNull() ?: return@mapNotNull null) to (p[1].toIntOrNull() ?: return@mapNotNull null) else null
    }.sortedWith(compareBy({ it.first }, { it.second }))
    fun isMarked(s: Int, a: Int) = (Store.sp.getStringSet("q_marks", emptySet()) ?: emptySet()).contains("$s:$a")
    fun toggleMark(s: Int, a: Int): Boolean {
        val set = (Store.sp.getStringSet("q_marks", emptySet()) ?: emptySet()).toMutableSet()
        val on = set.add("$s:$a"); if (!on) set.remove("$s:$a")
        Store.sp.edit().putStringSet("q_marks", set).apply(); return on
    }
}
