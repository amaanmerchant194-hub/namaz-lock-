package com.namazlock.app

import android.Manifest
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.animation.OvershootInterpolator
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity

/** First-run setup. Also reused (extra "fix" / "only") to repair a missing permission later. Remembers completion. */
class OnboardingActivity : AppCompatActivity() {
    private class Pg(val icon: String, val title: String, val body: String, val primary: String, val secondary: String?)

    private val pg = mapOf(
        "intro1" to Pg("mosque", "Pray on time", "Namaz Lock pauses your phone at every prayer and opens again only after you pray.", "Next", "Skip"),
        "intro2" to Pg("book", "Quran, Durood and Tasbeeh", "Read the Quran in Indo-Pak script with Roman and translation, listen to beautiful recitation, and count your durood.", "Next", "Skip"),
        "intro3" to Pg("family", "Grow together", "Earn points, build streaks and see how your family is doing.", "Get started", null),
        "welcome" to Pg("mosque", "Welcome to Namaz Lock", "Pray on time, build streaks and inspire your family. Setup takes under a minute.", "Get started", null),
        "profile" to Pg("user", "Who are you?", "Your name is used to greet you. A PIN is optional and keeps your progress private. Everything stays on this phone.", "Continue", null),
        "perms" to Pg("shield", "Allow permissions", "Namaz Lock needs a few permissions to work properly.", "Continue", "I will do this later"),
        "mode" to Pg("family", "Who is this for?", "Kids mode uses stars and simpler words. You can change this any time in Settings.", "Adult", "Kids"),
        "location" to Pg("pin", "Your location", "Used only to calculate accurate Hanafi prayer times for where you are. It stays on this phone.", "Allow location", "Do this later"),
        "accessibility" to Pg("lock", "Pause apps at prayer time", "Turn on Namaz Lock in Accessibility so it can pause other apps while you pray. It never reads your screen or messages.\\n\\nIf the switch is greyed out: open App info, tap the three dots, choose Allow restricted settings.", "Open settings", "Do this later"),
        "alarms" to Pg("clock", "Exact prayer alarms", "Lets the lock start at the exact minute of each prayer.", "Allow alarms", "Do this later"),
        "battery" to Pg("shield", "Keep it running", "Choose Unrestricted or Not optimised for Namaz Lock so Android never stops it before prayer time. Optional but recommended.", "Open settings", "Skip"),
        "done" to Pg("star", "You are ready", "Prayer times are set. Namaz Lock will pause your apps at each prayer and welcome you back after you pray.", "Start", null)
    )
    private val permPages = setOf("location", "accessibility", "alarms", "battery")
    private lateinit var pages: List<String>
    private var idx = 0
    private var fix = false

    private lateinit var holder: LinearLayout
    private lateinit var iconBox: FrameLayout
    private lateinit var titleTv: TextView
    private lateinit var bodyTv: TextView
    private lateinit var primary: Button
    private lateinit var secondary: Button
    private lateinit var dots: LinearLayout
    private lateinit var nameIn: EditText
    private lateinit var pinIn: EditText
    private lateinit var profBox: LinearLayout
    private lateinit var permBox: LinearLayout

    private val locPerm = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r ->
        if (r.values.any { it }) findLocation()
        else if (!shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION)) startActivity(Perms.appDetails(this@OnboardingActivity))
        else Toast.makeText(this@OnboardingActivity, "Location is needed for prayer times", Toast.LENGTH_LONG).show()
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        fix = intent.getBooleanExtra("fix", false)
        val only = intent.getStringExtra("only")
        val stage = intent.getStringExtra("stage")
        pages = when {
            stage == "welcome" -> listOf("intro1", "intro2", "intro3")
            stage == "perms" -> listOf("perms", "done")
            only != null -> listOf(only, "done")
            fix -> Perms.missing(this@OnboardingActivity).map { it.id } + "done"
            else -> listOf("welcome", "profile", "mode", "perms", "done")
        }
        buildUi(); bind(false)
    }

    private fun buildUi() {
        iconBox = FrameLayout(this@OnboardingActivity).apply { layoutParams = LinearLayout.LayoutParams(dp(130), dp(130)).apply { gravity = Gravity.CENTER_HORIZONTAL; bottomMargin = dp(28) }
            background = round(0x332F7D4F, dp(65)) }
        titleTv = text("", 28f, C.TEXT, true).apply { gravity = Gravity.CENTER }
        bodyTv = text("", 16f, C.SUB).apply { gravity = Gravity.CENTER; setPadding(dp(8), dp(14), dp(8), 0); setLineSpacing(0f, 1.15f) }
        nameIn = input("Your name"); pinIn = input("PIN (optional, 4 to 6 digits)").apply { inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD }
        profBox = LinearLayout(this@OnboardingActivity).apply { orientation = LinearLayout.VERTICAL; setPadding(0, dp(18), 0, 0); visibility = View.GONE; addView(nameIn); addView(pinIn) }
        permBox = LinearLayout(this@OnboardingActivity).apply { orientation = LinearLayout.VERTICAL; visibility = View.GONE }
        holder = LinearLayout(this@OnboardingActivity).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; layoutParams = LinearLayout.LayoutParams(-1, 0, 1f)
            addView(iconBox); addView(titleTv); addView(bodyTv); addView(profBox); addView(ScrollView(this@OnboardingActivity).apply { isVerticalScrollBarEnabled = false; addView(permBox) }, LinearLayout.LayoutParams(-1, -2)) }
        primary = button("") { onPrimary() }
        secondary = button("", false) { onSecondary() }
        dots = LinearLayout(this@OnboardingActivity).apply { gravity = Gravity.CENTER }
        val col = LinearLayout(this@OnboardingActivity).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(28), dp(56), dp(28), dp(28))
            addView(dots); addView(holder); addView(primary); addView(secondary) }
        setContentView(FrameLayout(this@OnboardingActivity).apply { setBackgroundColor(C.BG)
            addView(PatternBg(context), FrameLayout.LayoutParams(-1, -1)); addView(col, FrameLayout.LayoutParams(-1, -1)) })
    }

    private val WHY = mapOf(
        "location" to "To work out exact Hanafi prayer times for your city. Stays on this phone.",
        "accessibility" to "To pause other apps at prayer time. It never reads your screen or messages.",
        "alarms" to "So the lock starts at the exact minute of each prayer.",
        "battery" to "So Android does not stop Namaz Lock before prayer time. Recommended.")

    private fun request(id: String) {
        if (id == "location") { if (Perms.hasLocationPermission(this@OnboardingActivity)) findLocation() else locPerm.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)) }
        else Perms.intent(this@OnboardingActivity, id)?.let { startActivity(it) }
    }

    /** One screen with every permission: what it is for, a status tick and an Allow button. */
    private fun renderPerms() {
        permBox.removeAllViews()
        val done = Perms.STEPS.count { Perms.granted(this@OnboardingActivity, it.id) }
        permBox.addView(text("$done of ${Perms.STEPS.size} ready", 13f, C.ACCENT, true).apply { gravity = Gravity.CENTER; setPadding(0, dp(10), 0, 0) })
        permBox.addView(progress(done / Perms.STEPS.size.toFloat()))
        Perms.STEPS.forEach { st ->
            val ok = Perms.granted(this@OnboardingActivity, st.id)
            permBox.addView(LinearLayout(this@OnboardingActivity).apply {
                gravity = Gravity.CENTER_VERTICAL; setPadding(dp(14), dp(12), dp(14), dp(12)); background = cardBg(context, ok)
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) }
                addView(FrameLayout(context).apply { background = round(0x332F7D4F, dp(22)); layoutParams = LinearLayout.LayoutParams(dp(44), dp(44))
                    addView(icon(st.icon, 24, C.ACCENT), FrameLayout.LayoutParams(dp(24), dp(24), Gravity.CENTER)) })
                addView(LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12), 0, dp(8), 0); layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
                    addView(text(st.title + if (st.required) "" else "  (optional)", 15f, C.TEXT, true)); addView(text(WHY[st.id] ?: "", 12f, C.SUB)) })
                if (ok) addView(icon("check", 26, C.GREEN))
                else addView(text("Allow", 13f, C.ON, true).apply { gravity = Gravity.CENTER; background = round(C.ACCENT, dp(16)); setPadding(dp(16), dp(8), dp(16), dp(8))
                    setOnClickListener { Sfx.play("tap"); request(st.id) } })
            })
        }
        val miss = Perms.missing(this@OnboardingActivity)
        primary.text = if (miss.isEmpty()) "Continue" else "Allow ${miss.first().title.lowercase()}"
    }

    private fun page() = pg.getValue(pages[idx])

    private fun bind(animate: Boolean = true) {
        val id = pages[idx]; val p = page()
        iconBox.removeAllViews(); iconBox.addView(icon(p.icon, 64), FrameLayout.LayoutParams(dp(64), dp(64), Gravity.CENTER))
        titleTv.text = p.title; bodyTv.text = p.body.replace("\\n", "\n")
        primary.text = if (id == "location" && Perms.hasLocationPermission(this@OnboardingActivity)) "Get my location" else p.primary
        if (id == "perms") bodyTv.setPadding(dp(8), dp(6), dp(8), 0)
        secondary.visibility = if (p.secondary == null) View.GONE else View.VISIBLE; secondary.text = p.secondary ?: ""
        profBox.visibility = if (id == "profile") View.VISIBLE else View.GONE
        iconBox.visibility = if (id == "perms") View.GONE else View.VISIBLE
        permBox.visibility = if (id == "perms") View.VISIBLE else View.GONE
        if (id == "perms") renderPerms()
        dots.removeAllViews()
        pages.indices.forEach { i -> dots.addView(View(this@OnboardingActivity).apply { background = round(if (i == idx) C.ACCENT else 0x26000000, dp(4))
            layoutParams = LinearLayout.LayoutParams(dp(if (i == idx) 22 else 8), dp(8)).apply { marginStart = dp(4); marginEnd = dp(4) } }) }
        if (animate) {
            holder.alpha = 0f; holder.translationX = dp(40).toFloat(); holder.animate().alpha(1f).translationX(0f).setDuration(380).start()
            iconBox.scaleX = 0.6f; iconBox.scaleY = 0.6f; iconBox.animate().scaleX(1f).scaleY(1f).setDuration(600).setInterpolator(OvershootInterpolator(2f)).start()
        }
    }

    private fun go(to: Int) { idx = to.coerceIn(0, pages.size - 1); bind() }

    /** Move forward, skipping steps that are already granted. */
    private fun next() {
        var i = idx + 1
        while (i < pages.size - 1 && pages[i] in permPages && Perms.granted(this@OnboardingActivity, pages[i])) i++
        go(i)
    }

    private fun findLocation() {
        Toast.makeText(this@OnboardingActivity, "Finding your location...", Toast.LENGTH_SHORT).show()
        Loc.refresh(this@OnboardingActivity) { ok -> if (ok) { if (pages[idx] == "perms") renderPerms() else next() } else Toast.makeText(this@OnboardingActivity, "Turn on Location (GPS) and try again", Toast.LENGTH_LONG).show() }
    }

    private fun onPrimary() {
        when (val id = pages[idx]) {
            "welcome" -> next()
            "profile" -> {
                val n = nameIn.text.toString().trim(); val pin = pinIn.text.toString()
                if (n.isEmpty()) { Sfx.play("error"); Toast.makeText(this@OnboardingActivity, "Please enter your name", Toast.LENGTH_SHORT).show(); return }
                if (pin.isNotEmpty() && pin.length !in 4..6) { Sfx.play("error"); Toast.makeText(this@OnboardingActivity, "PIN must be 4 to 6 digits", Toast.LENGTH_SHORT).show(); return }
                Store.name = n.take(20); if (pin.isNotEmpty()) Store.setPin(pin)
                (application as NamazApp).loggedIn = true; next() }
            "perms" -> { val m = Perms.missing(this@OnboardingActivity); if (m.isEmpty()) next() else request(m.first().id) }
            "intro1", "intro2" -> next()
            "intro3" -> finishIntro()
            "mode" -> { Store.kids = false; next() }
            "location" -> if (Perms.hasLocationPermission(this@OnboardingActivity)) findLocation()
                          else locPerm.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
            "accessibility", "alarms", "battery" -> Perms.intent(this@OnboardingActivity, id)?.let { startActivity(it) } ?: next()
            "done" -> finishSetup()
        }
    }

    private fun finishIntro() { Store.welcomed = true; startActivity(android.content.Intent(this@OnboardingActivity, MainActivity::class.java)); finish() }

    private fun onSecondary() {
        if (pages[idx] == "intro1" || pages[idx] == "intro2") { finishIntro(); return }
        if (pages[idx] == "mode") Store.kids = true
        if (pages[idx] == "perms" && Perms.missing(this@OnboardingActivity).isNotEmpty()) {
            Pop.show(this@OnboardingActivity, "warn", "Without these, the lock cannot work", "You can allow them later from Settings, but prayer times and the lock will not work until then.", "Skip anyway", "info", "Go back", null, { next() }, false); return }
        next() }

    private fun finishSetup() {
        if (!Store.onboarded) Store.sp.edit().putLong("penalty_since", System.currentTimeMillis()).apply()
        Store.onboarded = true; Scheduler.scheduleAll(this@OnboardingActivity)
        (application as NamazApp).loggedIn = true
        if (!fix && intent.getStringExtra("only") == null) startActivity(android.content.Intent(this@OnboardingActivity, MainActivity::class.java))
        finish()
    }

    /** Coming back from a settings screen: advance automatically if it was granted. */
    override fun onResume() {
        super.onResume()
        val id = pages[idx]
        if (id in permPages && Perms.granted(this@OnboardingActivity, id)) next()
        else if (id == "perms") renderPerms()
        else if (id == "battery" || id == "alarms") bind(false)
    }

    override fun onBackPressed() { if (idx > 0 && Store.onboarded.not()) go(idx - 1) else finish() }
}
