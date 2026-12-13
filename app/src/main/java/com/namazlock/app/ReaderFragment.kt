package com.namazlock.app

import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment

/** Quran reader: Indo-Pak script, Roman reading, translation, audio with auto-advance, bookmarks, themes. */
class ReaderFragment : Fragment() {
    private var surah = 1
    private var startAyah = 1
    private lateinit var scroll: ScrollView
    private lateinit var list: LinearLayout
    private lateinit var playBtn: TextView
    private lateinit var nowTv: TextView
    private lateinit var root: FrameLayout
    private lateinit var bg: PatternBg
    private val rows = HashMap<Int, LinearLayout>()
    private lateinit var data: QuranRepo.Data

    companion object { fun make(s: Int, a: Int) = ReaderFragment().apply { arguments = Bundle().apply { putInt("s", s); putInt("a", a) } } }

    // theme colours
    private val paper get() = Store.readerTheme == "paper"
    private val tText get() = if (paper) 0xFF1C2B24.toInt() else C.TEXT
    private val tSub get() = if (paper) 0xFF5A6B62.toInt() else C.SUB
    private val tAccent get() = if (paper) 0xFF9A6B14.toInt() else C.ACCENT
    private val tRoman get() = if (paper) 0xFF2F6B54.toInt() else C.ACCENT2
    private fun cardFor(c: android.content.Context, active: Boolean): GradientDrawable =
        if (paper) GradientDrawable().apply { setColor(0xFFFFFBEF.toInt()); cornerRadius = c.dp(20).toFloat(); setStroke(c.dp(if (active) 2 else 1), if (active) tAccent else 0x22000000) }
        else (cardBg(c, active) as GradientDrawable).also { if (active) it.setStroke(c.dp(2), C.ACCENT) }

    override fun onCreateView(i: android.view.LayoutInflater, p: ViewGroup?, b: Bundle?): View {
        val c = requireContext()
        surah = arguments?.getInt("s", 1) ?: 1; startAyah = arguments?.getInt("a", 1) ?: 1
        data = QuranRepo.load(c, surah)
        list = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; setPadding(c.dp(14), c.dp(4), c.dp(14), c.dp(120)) }
        scroll = ScrollView(c).apply { isVerticalScrollBarEnabled = false; addView(list) }
        scroll.viewTreeObserver.addOnScrollChangedListener { markVisible() }

        nowTv = c.text("", 13f, C.SUB).apply { layoutParams = LinearLayout.LayoutParams(0, -2, 1f) }
        playBtn = c.text("Play surah", 14f, C.ON, true).apply { gravity = Gravity.CENTER; background = round(C.ACCENT, c.dp(20)); setPadding(c.dp(18), c.dp(10), c.dp(18), c.dp(10))
            setOnClickListener { Sfx.play("tap"); if (QuranPlayer.surah == surah && QuranPlayer.ayah > 0) QuranPlayer.togglePause() else play(startAyah.coerceAtLeast(1)) } }
        val dock = LinearLayout(c).apply { gravity = Gravity.CENTER_VERTICAL; setPadding(c.dp(16), c.dp(10), c.dp(16), c.dp(10)); background = round(0xFFFFFFFF.toInt(), c.dp(24)).apply { setStroke(c.dp(1), 0x552F7D4F) }
            addView(nowTv); addView(playBtn) }

        bg = PatternBg(c)
        root = FrameLayout(c)
        val content = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; addView(topBar(c)); addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f)) }
        root.addView(bg, FrameLayout.LayoutParams(-1, -1)); root.addView(content, FrameLayout.LayoutParams(-1, -1))
        root.addView(dock, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM).apply { setMargins(c.dp(14), 0, c.dp(14), c.dp(14)) })
        buildRows()

        QuranPlayer.onChange = { activity?.runOnUiThread { refreshDock() } }
        QuranPlayer.onError = { m -> activity?.runOnUiThread { Pop.banner(requireActivity(), m, "bad", "warn") } }
        QuranPlayer.onAyahDone = { activity?.runOnUiThread { val pts = Game.quranAyahRead(requireContext()); if (pts > 0) Pop.banner(requireActivity(), "+$pts ${Game.unit} for reading Quran", "good", "book") } }
        return root
    }

    private fun topBar(c: android.content.Context) = LinearLayout(c).apply {
        gravity = Gravity.CENTER_VERTICAL; setPadding(c.dp(16), c.dp(30), c.dp(16), c.dp(6))
        addView(c.icon("chevron", 26, C.ACCENT).apply { setPadding(c.dp(6), c.dp(6), c.dp(6), c.dp(6)); setOnClickListener { requireActivity().onBackPressedDispatcher.onBackPressed() } })
        addView(View(c).apply { layoutParams = LinearLayout.LayoutParams(0, 1, 1f) })
        addView(c.icon("search", 24, C.ACCENT).apply { setPadding(c.dp(8), c.dp(8), c.dp(8), c.dp(8)); setOnClickListener { jumpDialog() } })
        addView(c.icon("font", 26, C.ACCENT).apply { setPadding(c.dp(8), c.dp(8), c.dp(8), c.dp(8)); setOnClickListener { Sfx.play("tap"); settingsDialog() } })
    }

    private fun applyTheme() {
        bg.visibility = if (paper) View.GONE else View.VISIBLE
        root.setBackgroundColor(if (paper) 0xFFF4EBD3.toInt() else C.BG)
    }

    private fun buildRows() {
        val c = requireContext(); applyTheme(); rows.clear(); list.removeAllViews()
        val info = QuranRepo.surahs(c)[surah - 1]
        // header banner
        list.addView(LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(c.dp(16), c.dp(22), c.dp(16), c.dp(20))
            background = if (paper) GradientDrawable().apply { setColor(0xFFF0E2B8.toInt()); cornerRadius = c.dp(26).toFloat(); setStroke(c.dp(2), tAccent) }
                else GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(0xFFF1F7F2.toInt(), 0xFFE7F1EA.toInt())).apply { cornerRadius = c.dp(26).toFloat(); setStroke(c.dp(2), 0x882F7D4F.toInt()) }
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = c.dp(14) }
            addView(c.text(info.ar, 44f, tAccent).apply { typeface = Fonts.quran(); gravity = Gravity.CENTER })
            addView(c.text("${info.n}. ${info.en}", 18f, tText, true).apply { gravity = Gravity.CENTER })
            addView(c.text(info.tr, 13f, tSub).apply { gravity = Gravity.CENTER; setPadding(0, 0, 0, c.dp(8)) })
            addView(LinearLayout(c).apply { gravity = Gravity.CENTER; addView(c.chip(info.place, tAccent)); addView(c.chip("${info.count} ayahs", tAccent)) })
            if (surah != 1 && surah != 9) addView(c.text("بِسْمِ اللّٰهِ الرَّحْمٰنِ الرَّحِیْمِ", 28f, tText).apply { typeface = Fonts.quran(); gravity = Gravity.CENTER; setPadding(0, c.dp(14), 0, 0) })
        })
        data.ar.forEachIndexed { idx, ar ->
            val n = idx + 1
            val row = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; setPadding(c.dp(16), c.dp(12), c.dp(16), c.dp(16)); background = cardFor(c, false)
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = c.dp(12) } }
            val bm = c.icon("bookmark", 22, if (QuranRepo.isMarked(surah, n)) tAccent else tSub)
            bm.setOnClickListener { val on = QuranRepo.toggleMark(surah, n); bm.color = if (on) tAccent else tSub; Sfx.play("pop"); Pop.banner(requireActivity(), if (on) "Bookmarked $surah:$n" else "Bookmark removed", "info", "bookmark") }
            val bar = LinearLayout(c).apply { gravity = Gravity.CENTER_VERTICAL
                addView(c.text(n.toString(), 12f, tAccent, true).apply { gravity = Gravity.CENTER; minWidth = c.dp(34); setPadding(c.dp(8), c.dp(4), c.dp(8), c.dp(4)); background = GradientDrawable().apply { setColor(0x00000000); cornerRadius = c.dp(14).toFloat(); setStroke(c.dp(1), tAccent) } })
                addView(View(c).apply { layoutParams = LinearLayout.LayoutParams(0, 1, 1f) })
                addView(c.icon("play", 22, tAccent).apply { setPadding(c.dp(8), c.dp(8), c.dp(8), c.dp(8)); setOnClickListener { Sfx.play("tap"); play(n) } })
                addView(c.icon("share", 20, tSub).apply { setPadding(c.dp(8), c.dp(8), c.dp(8), c.dp(8)); setOnClickListener { share(n) } })
                addView(bm.apply { setPadding(c.dp(8), c.dp(8), c.dp(8), c.dp(8)) }) }
            row.addView(bar)
            row.addView(c.text(ar, Store.quranSize.toFloat(), tText).apply { typeface = Fonts.quran(); gravity = Gravity.END; setLineSpacing(0f, 1.55f); setPadding(0, c.dp(10), 0, c.dp(8)); layoutDirection = View.LAYOUT_DIRECTION_RTL; textDirection = View.TEXT_DIRECTION_RTL })
            if (Store.roman && data.roman[idx].isNotBlank()) row.addView(c.text(data.roman[idx], 15f, tRoman).apply { setLineSpacing(0f, 1.2f); setPadding(0, c.dp(4), 0, c.dp(6)); typeface = android.graphics.Typeface.create(Fonts.regular(), android.graphics.Typeface.ITALIC) })
            val tr = QuranRepo.translationOf(data, idx)
            if (tr.isNotBlank()) { row.addView(View(c).apply { setBackgroundColor(if (paper) 0x22000000 else 0x22000000); layoutParams = LinearLayout.LayoutParams(-1, 1).apply { topMargin = c.dp(6); bottomMargin = c.dp(8) } })
                row.addView(c.text(tr, 15f, tSub).apply { setLineSpacing(0f, 1.25f) }) }
            row.setOnClickListener { QuranRepo.setLast(surah, n) }
            rows[n] = row; list.addView(row)
        }
        list.post { rows[startAyah]?.let { scroll.scrollTo(0, it.top - c.dp(8)) }; refreshDock() }
    }

    private fun share(n: Int) {
        val i = n - 1
        val t = buildString { append(data.ar[i]); if (data.roman[i].isNotBlank()) append("\n\n").append(data.roman[i]); val tr = QuranRepo.translationOf(data, i); if (tr.isNotBlank()) append("\n\n").append(tr); append("\n\n(Quran $surah:$n)") }
        startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, t), "Share ayah"))
    }

    private fun jumpDialog() {
        val c = requireContext()
        val e = c.input("Ayah number (1 to ${data.ar.size})").apply { inputType = InputType.TYPE_CLASS_NUMBER }
        val box = LinearLayout(c).apply { setPadding(c.dp(20), c.dp(16), c.dp(20), c.dp(4)); addView(e, LinearLayout.LayoutParams(-1, -2)) }
        AlertDialog.Builder(c).setTitle("Go to ayah").setView(box).setPositiveButton("Go") { _, _ ->
            val n = e.text.toString().toIntOrNull(); if (n != null && n in 1..data.ar.size) { startAyah = n; rows[n]?.let { scroll.smoothScrollTo(0, it.top - c.dp(8)) }; QuranRepo.setLast(surah, n) } }.setNegativeButton("Cancel", null).show()
    }

    private fun settingsDialog() {
        val c = requireContext()
        fun chips(names: List<String>, sel: Int, pick: (Int) -> Unit) = android.widget.HorizontalScrollView(c).apply { isHorizontalScrollBarEnabled = false
            addView(LinearLayout(c).apply { names.forEachIndexed { k, nm -> val on = k == sel
                addView(c.text(nm, 13f, if (on) C.ON else C.ACCENT, true).apply { gravity = Gravity.CENTER; setPadding(c.dp(14), c.dp(9), c.dp(14), c.dp(9)); background = round(if (on) C.ACCENT else 0x222F7D4F, c.dp(18))
                    layoutParams = LinearLayout.LayoutParams(-2, -2).apply { marginEnd = c.dp(6) }; setOnClickListener { Sfx.play("tap"); pick(k) } }) } }) }
        val trKeys = listOf("hi", "ur", "ru", "off")
        val box = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; setPadding(c.dp(22), c.dp(22), c.dp(22), c.dp(10)); background = cardBg(c, true) }
        lateinit var dlg: AlertDialog
        fun reopen() { dlg.dismiss(); buildRows(); settingsDialog() }
        box.addView(c.text("Reading settings", 20f, C.TEXT, true).apply { setPadding(0, 0, 0, c.dp(10)) })
        box.addView(c.stepper("Arabic size", Store.quranSize, 22, 52, 2, "") { Store.quranSize = it })
        box.addView(c.toggle("Roman reading", null, Store.roman) { Store.roman = it })
        box.addView(c.section("Translation")); box.addView(chips(listOf("Hindi", "Urdu", "Roman Urdu", "None"), trKeys.indexOf(Store.translation).coerceAtLeast(0)) { Store.translation = trKeys[it]; reopen() })
        box.addView(c.section("Theme")); box.addView(chips(listOf("Night green", "Paper"), if (paper) 1 else 0) { Store.readerTheme = if (it == 1) "paper" else "dark"; reopen() })
        box.addView(c.section("Reciter")); box.addView(chips(QuranRepo.RECITERS.values.map { it.substringBefore(" (") }, QuranRepo.RECITERS.keys.indexOf(Store.reciter).coerceAtLeast(0)) { Store.reciter = QuranRepo.RECITERS.keys.toList()[it]; reopen() })
        box.addView(c.button("Done") { dlg.dismiss(); buildRows() }.apply { (layoutParams as LinearLayout.LayoutParams).topMargin = c.dp(16) })
        dlg = AlertDialog.Builder(c).setView(box).create(); dlg.window?.setBackgroundDrawableResource(android.R.color.transparent); dlg.show()
    }

    private fun play(n: Int) { QuranPlayer.play(surah, n, data.ar.size) }

    private fun markVisible() {
        if (QuranPlayer.playing && QuranPlayer.surah == surah) return
        val y = scroll.scrollY; val first = rows.entries.filter { it.value.bottom > y + 40 }.minByOrNull { it.key }?.key ?: return
        QuranRepo.setLast(surah, first)          // automatic bookmark while reading
    }

    private fun refreshDock() {
        if (view == null) return
        val c = requireContext(); val mine = QuranPlayer.surah == surah
        playBtn.text = if (mine && QuranPlayer.loading) "Loading..." else if (mine && QuranPlayer.playing) "Pause" else if (mine && QuranPlayer.ayah > 0) "Resume" else "Play surah"
        nowTv.text = if (mine && QuranPlayer.ayah > 0) "Ayah ${QuranPlayer.ayah} of ${data.ar.size}" else "Tap play on any ayah"
        rows.forEach { (n, r) -> r.background = cardFor(c, mine && QuranPlayer.ayah == n && (QuranPlayer.playing || QuranPlayer.loading)) }
        if (mine && QuranPlayer.playing) rows[QuranPlayer.ayah]?.let { scroll.smoothScrollTo(0, it.top - c.dp(20)) }
    }

    override fun onDestroyView() {
        QuranPlayer.onChange = null; QuranPlayer.onError = null; QuranPlayer.onAyahDone = null
        if (QuranPlayer.surah == surah && QuranPlayer.ayah > 0) QuranRepo.setLast(surah, QuranPlayer.ayah)
        QuranPlayer.stop(); super.onDestroyView()
    }
}
