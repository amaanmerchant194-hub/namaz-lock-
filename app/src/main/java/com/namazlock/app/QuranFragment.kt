package com.namazlock.app

import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.widget.LinearLayout

/** Surah list with search, "continue reading" and bookmarks. */
class QuranFragment : BaseFragment() {
    override val title = "Quran"
    override fun subtitle() = "Indo-Pak script. Read, listen, bookmark."
    private var query = ""

    override fun build(root: LinearLayout) {
        val c = requireContext(); val main = requireActivity() as MainActivity
        val all = QuranRepo.surahs(c)

        val (ds, da) = QuranRepo.ayahOfTheDay(); val dd = QuranRepo.load(c, ds)
        root.addView(c.heroCard(c.label("star", "AYAH OF THE DAY  ${ds}:${da}"),
            c.text(dd.ar[da - 1], 26f, C.TEXT).apply { typeface = Fonts.quran(); gravity = Gravity.END; setLineSpacing(0f, 1.5f); layoutDirection = android.view.View.LAYOUT_DIRECTION_RTL; textDirection = android.view.View.TEXT_DIRECTION_RTL },
            c.text(dd.roman[da - 1], 14f, C.ACCENT2).apply { setPadding(0, c.dp(10), 0, c.dp(4)) },
            c.text(dd.hi[da - 1], 14f, C.SUB).apply { setLineSpacing(0f, 1.2f); setPadding(0, 0, 0, c.dp(12)) },
            c.button("Read and listen", false) { main.openReader(ds, da) }))

        val ls = QuranRepo.lastSurah()
        if (ls > 0) {
            val s = all[ls - 1]
            root.addView(c.heroCard(c.label("book", "CONTINUE READING"),
                c.text(s.ar, 30f, C.ACCENT).apply { typeface = Fonts.quran(); gravity = Gravity.CENTER },
                c.text("${s.n}. ${s.en}  |  ayah ${QuranRepo.lastAyah()}", 15f, C.TEXT, true).apply { gravity = Gravity.CENTER; setPadding(0, c.dp(4), 0, c.dp(12)) },
                c.button("Continue") { main.openReader(s.n, QuranRepo.lastAyah()) }))
        }
        val marks = QuranRepo.bookmarks()
        if (marks.isNotEmpty()) {
            val box = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
            marks.forEach { (s, a) -> box.addView(c.settingRow("bookmark", "${all[s - 1].en}  ${s}:${a}", all[s - 1].ar) { main.openReader(s, a) }) }
            root.addView(c.card(c.label("bookmark", "BOOKMARKS  ${marks.size}"), box))
        }
        root.addView(c.statRow(listOf(Triple("book", "${Game.quranAyahs()}", "Ayahs read"), Triple("bookmark", "${marks.size}", "Bookmarks"))))

        val search = c.input("Search surah (name or number)", query)
        root.addView(search)
        val list = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        fun fill() {
            list.removeAllViews()
            val q = query.trim().lowercase()
            val rows = all.filter { q.isEmpty() || it.en.lowercase().contains(q) || it.tr.lowercase().contains(q) || it.n.toString() == q || it.ar.contains(q) }
            rows.forEach { s ->
                list.addView(c.card(LinearLayout(c).apply {
                    gravity = Gravity.CENTER_VERTICAL
                    addView(c.text(s.n.toString(), 14f, C.ON, true).apply { gravity = Gravity.CENTER; background = round(C.ACCENT, c.dp(18)); layoutParams = LinearLayout.LayoutParams(c.dp(36), c.dp(36)) })
                    addView(LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; setPadding(c.dp(14), 0, 0, 0); layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
                        addView(c.text(s.en, 16f, C.TEXT, true)); addView(c.text("${s.tr}  |  ${s.count} ayahs  |  ${s.place}", 12f, C.SUB)) })
                    addView(c.text(s.ar, 24f, C.ACCENT).apply { typeface = Fonts.quran() })
                    setOnClickListener { Sfx.play("tap"); main.openReader(s.n, 1) }
                }).apply { (layoutParams as LinearLayout.LayoutParams).bottomMargin = c.dp(8) })
            }
        }
        fill()
        search.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) { query = s?.toString() ?: ""; fill() }
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c2: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c2: Int) {}
        })
        root.addView(list)
    }
}
