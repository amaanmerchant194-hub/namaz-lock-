package com.namazlock.app

import android.content.Context
import android.view.Gravity
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Family board. Uses Firebase as little as possible:
 *  - write: only when your numbers changed, and at most once every 10 minutes (prayer awards force a write)
 *  - read: ONE get() when you open the Family tab or tap Refresh. No live listeners.
 *  - the last board is cached on the phone and shown instantly, even offline.
 */
object Family {
    data class Member(val id: String, val name: String, val points: Int, val streak: Int, val today: Int, val missed: Int, val updated: Long)

    private fun ready(c: Context) = try { FirebaseApp.getApps(c).isNotEmpty() } catch (e: Exception) { false }
    private fun sp(c: Context) = Store.sp
    private fun deviceId(c: Context) = sp(c).getString("device_id", null) ?: UUID.randomUUID().toString().also { sp(c).edit().putString("device_id", it).apply() }
    private fun members(code: String) = FirebaseFirestore.getInstance().collection("families").document(code).collection("members")
    val code: String? get() = Store.sp.getString("fam_code", null)

    fun newCode(): String { val a = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"; return (1..6).map { a.random() }.joinToString("") }

    /** force = true skips the 10 minute wait (used after a prayer or a name change). Skips when nothing changed. */
    fun push(c: Context, force: Boolean = false) {
        val code = code ?: return; val name = Store.name.ifEmpty { return }
        if (!ready(c)) return
        val sig = "${Game.total()}|${Game.streak()}|${Game.doneToday().size}|${Game.missedTotal()}|$name"
        val last = sp(c).getLong("fam_pushed_at", 0); val now = System.currentTimeMillis()
        if (sp(c).getString("fam_sig", "") == sig) return
        if (!force && now - last < 10 * 60_000L) return
        try {
            members(code).document(deviceId(c)).set(mapOf("name" to name, "points" to Game.total(), "streak" to Game.streak(),
                "today" to Game.doneToday().size, "missed" to Game.missedTotal(), "updated" to now))
            sp(c).edit().putString("fam_sig", sig).putLong("fam_pushed_at", now).apply()
        } catch (_: Exception) {}
    }

    private fun cached(): Pair<Long, List<Member>> {
        val s = Store.sp.getString("fam_cache", null) ?: return 0L to emptyList()
        return try { val o = JSONObject(s); val a = o.getJSONArray("m")
            o.getLong("t") to (0 until a.length()).map { val m = a.getJSONObject(it); Member(m.getString("id"), m.getString("n"), m.getInt("p"), m.getInt("s"), m.getInt("d"), m.getInt("x"), m.getLong("u")) }
        } catch (e: Exception) { 0L to emptyList() }
    }
    private fun saveCache(list: List<Member>) {
        val a = JSONArray(); list.forEach { a.put(JSONObject().put("id", it.id).put("n", it.name).put("p", it.points).put("s", it.streak).put("d", it.today).put("x", it.missed).put("u", it.updated)) }
        Store.sp.edit().putString("fam_cache", JSONObject().put("t", System.currentTimeMillis()).put("m", a).toString()).apply()
    }

    fun addCard(a: AppCompatActivity, root: LinearLayout, onChange: () -> Unit) {
        val p = sp(a); val code = code
        val head = a.label("family", "FAMILY LEADERBOARD")
        if (!ready(a)) { root.addView(a.card(head, a.text("Online board is not set up yet. Add google-services.json to the app folder (see FIREBASE_SETUP.md). You can still share your progress below.", 14f, C.SUB))); return }
        if (code == null) {
            val name = a.input("Your name", Store.name); val fam = a.input("Family code (e.g. NOOR26)")
            root.addView(a.card(head, a.text("Share one code with your family. Everyone who joins it appears on the same board.", 14f, C.SUB).apply { setPadding(0, 0, 0, a.dp(12)) }, name, fam,
                a.button("Join family") {
                    val c = fam.text.toString().filter { it.isLetterOrDigit() }.uppercase(); val n = name.text.toString().trim().take(16)
                    if (c.length < 4 || n.isEmpty()) Pop.banner(a, "Enter a name and a code of 4+ letters or digits", "bad", "warn")
                    else { if (Store.name.isEmpty()) Store.name = n; p.edit().putString("fam_code", c).apply(); push(a, true); onChange() } },
                a.button("Create a new family", false) {
                    val n = name.text.toString().trim().take(16); if (n.isEmpty() && Store.name.isEmpty()) { Pop.banner(a, "Enter your name first", "bad", "warn"); return@button }
                    if (Store.name.isEmpty()) Store.name = n; p.edit().putString("fam_code", newCode()).apply(); push(a, true); onChange() }))
            return
        }
        val box = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL }
        val stamp = a.text("", 12f, C.SUB).apply { setPadding(0, a.dp(8), 0, 0) }
        fun render(list: List<Member>, t: Long) {
            box.removeAllViews()
            if (list.isEmpty()) box.addView(a.text("No one yet. Pray a namaz to appear here.", 14f, C.SUB))
            list.forEachIndexed { i, m -> box.addView(row(a, i + 1, m, m.id == deviceId(a))) }
            if (list.size > 1) { val top = list.first(); box.addView(a.text("${top.name} is leading with ${top.points} ${Game.unit}", 12f, C.ACCENT).apply { setPadding(0, a.dp(8), 0, 0) }) }
            stamp.text = if (t == 0L) "" else "Updated " + android.text.format.DateUtils.getRelativeTimeSpanString(t, System.currentTimeMillis(), android.text.format.DateUtils.MINUTE_IN_MILLIS)
        }
        val (ct, cl) = cached(); if (cl.isNotEmpty()) render(cl, ct) else box.addView(a.text("Loading...", 14f, C.SUB))
        fun load() {
            push(a)
            try {
                members(code).get().addOnSuccessListener { snap ->
                    val list = snap.documents.map { Member(it.id, it.getString("name") ?: "?", (it.getLong("points") ?: 0).toInt(), (it.getLong("streak") ?: 0).toInt(),
                        (it.getLong("today") ?: 0).toInt(), (it.getLong("missed") ?: 0).toInt(), it.getLong("updated") ?: 0) }.sortedByDescending { it.points }.take(50)
                    saveCache(list); render(list, System.currentTimeMillis())
                }.addOnFailureListener { if (cl.isEmpty()) { box.removeAllViews(); box.addView(a.text("Could not load. Check internet and Firestore rules.", 14f, C.SUB)) } }
            } catch (e: Exception) { if (cl.isEmpty()) { box.removeAllViews(); box.addView(a.text("Could not load.", 14f, C.SUB)) } }
        }
        val refreshAt = sp(a).getLong("fam_loaded_at", 0)
        if (System.currentTimeMillis() - refreshAt > 60_000L || cl.isEmpty()) { sp(a).edit().putLong("fam_loaded_at", System.currentTimeMillis()).apply(); load() }
        root.addView(a.card(head, a.chipRow(listOf("Code $code")), box, stamp,
            a.button("Refresh", false) { sp(a).edit().putLong("fam_loaded_at", System.currentTimeMillis()).apply(); load() }.apply { (layoutParams as LinearLayout.LayoutParams).topMargin = a.dp(10) },
            a.button("Leave family", false) {
                Pop.show(a, "family", "Leave family?", "You will be removed from the board of $code.", "Leave", "bad", "Stay", null, {
                    try { members(code).document(deviceId(a)).delete() } catch (_: Exception) {}
                    p.edit().remove("fam_code").remove("fam_cache").remove("fam_sig").apply(); onChange() })
            }))
    }

    private fun Context.chipRow(items: List<String>) = LinearLayout(this).apply { setPadding(0, 0, 0, dp(8)); items.forEach { addView(chip(it)) } }

    private fun row(a: Context, rank: Int, m: Member, me: Boolean) = LinearLayout(a).apply {
        gravity = Gravity.CENTER_VERTICAL; setPadding(a.dp(8), a.dp(8), a.dp(8), a.dp(8))
        if (me) background = round(0x332F7D4F, a.dp(14))
        val medal = when (rank) { 1 -> 0xFFE0B45A.toInt(); 2 -> 0xFFC9D3D0.toInt(); 3 -> 0xFFCD8F5A.toInt(); else -> 0x1A000000 }
        addView(a.text(rank.toString(), 14f, if (rank <= 3) C.ON else C.TEXT, true).apply {
            gravity = Gravity.CENTER; background = round(medal, a.dp(15)); layoutParams = LinearLayout.LayoutParams(a.dp(30), a.dp(30)) })
        addView(a.avatar(m.name, 34).apply { (layoutParams as LinearLayout.LayoutParams).marginStart = a.dp(10) })
        addView(LinearLayout(a).apply { orientation = LinearLayout.VERTICAL; setPadding(a.dp(10), 0, 0, 0); layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
            addView(a.text(m.name + if (me) " (you)" else "", 16f, C.TEXT, true)); addView(a.text("${m.streak}-day streak  |  ${m.today}/5 today", 12f, C.SUB)) })
        addView(a.text(m.points.toString(), 18f, C.ACCENT, true))
    }
}
