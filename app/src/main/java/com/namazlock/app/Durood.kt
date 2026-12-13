package com.namazlock.app

/** A few well-known durood / salawat texts. Counts are saved on this phone. */
object Durood {
    class Item(val id: String, val name: String, val arabic: String, val roman: String, val meaning: String)

    val ALL = listOf(
        Item("ibrahim", "Durood-e-Ibrahim",
            "اَللّٰهُمَّ صَلِّ عَلٰى مُحَمَّدٍ وَّعَلٰى اٰلِ مُحَمَّدٍ كَمَا صَلَّيْتَ عَلٰى اِبْرَاهِيْمَ وَعَلٰى اٰلِ اِبْرَاهِيْمَ اِنَّكَ حَمِيْدٌ مَّجِيْدٌ اَللّٰهُمَّ بَارِكْ عَلٰى مُحَمَّدٍ وَّعَلٰى اٰلِ مُحَمَّدٍ كَمَا بَارَكْتَ عَلٰى اِبْرَاهِيْمَ وَعَلٰى اٰلِ اِبْرَاهِيْمَ اِنَّكَ حَمِيْدٌ مَّجِيْدٌ",
            "Allahumma salli 'ala Muhammadin wa 'ala aali Muhammad, kama sallayta 'ala Ibrahima wa 'ala aali Ibrahim, innaka Hameedun Majeed. Allahumma barik 'ala Muhammadin wa 'ala aali Muhammad, kama barakta 'ala Ibrahima wa 'ala aali Ibrahim, innaka Hameedun Majeed.",
            "O Allah, send blessings on Muhammad and the family of Muhammad, as You sent blessings on Ibrahim and the family of Ibrahim. You are Praiseworthy and Glorious. O Allah, bless Muhammad and the family of Muhammad, as You blessed Ibrahim and the family of Ibrahim. You are Praiseworthy and Glorious."),
        Item("short", "Short Durood",
            "اَللّٰهُمَّ صَلِّ عَلٰى سَيِّدِنَا مُحَمَّدٍ وَّعَلٰى اٰلِهٖ وَصَحْبِهٖ وَسَلِّمْ",
            "Allahumma salli 'ala Sayyidina Muhammadin wa 'ala aalihi wa sahbihi wa sallim.",
            "O Allah, send blessings and peace on our master Muhammad, and on his family and companions."),
        Item("salallahu", "Sallallahu alayhi wasallam",
            "صَلَّى اللّٰهُ عَلَيْهِ وَسَلَّمَ",
            "Sallallahu 'alayhi wa sallam.",
            "May Allah send blessings and peace on him."),
        Item("salam", "Salat-o-Salam",
            "اَلصَّلٰوةُ وَالسَّلَامُ عَلَيْكَ يَا رَسُوْلَ اللّٰهِ",
            "As-salatu was-salamu 'alayka ya Rasulallah.",
            "Blessings and peace be upon you, O Messenger of Allah.")
    )

    val TARGETS = listOf(11, 33, 100, 313, 500, 1000, 0)     // 0 = free counting, no target

    fun item(id: String) = ALL.firstOrNull { it.id == id } ?: ALL[0]

    private val sp get() = Store.sp
    var selected: String
        get() = sp.getString("d_sel", "ibrahim") ?: "ibrahim"
        set(v) = sp.edit().putString("d_sel", v).apply()
    var target: Int
        get() = sp.getInt("d_target", 100)
        set(v) = sp.edit().putInt("d_target", v).apply()

    fun total() = sp.getLong("d_total", 0)
    fun today() = sp.getInt("d_day:" + Game.today(), 0)

    /** Called for every tap. */
    fun add() { sp.edit().putLong("d_total", total() + 1).putInt("d_day:" + Game.today(), today() + 1).apply() }

    /** A round reached its target: 2 points, up to 3 times a day. Returns the points given. */
    fun roundDone(c: android.content.Context): Int {
        val key = "d_pts:" + Game.today(); val n = sp.getInt(key, 0)
        if (n >= 3) return 0
        sp.edit().putInt(key, n + 1).apply(); Game.addPoints(c, 2, "Durood"); return 2
    }
}
