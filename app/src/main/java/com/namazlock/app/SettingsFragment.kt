package com.namazlock.app

import android.content.Intent
import android.text.InputType
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AlertDialog

class SettingsFragment : BaseFragment() {
    override val title = "Settings"
    override fun subtitle() = "Make Namaz Lock yours."

    override fun build(root: LinearLayout) {
        val c = requireContext()

        // ---- profile ----
        root.addView(c.heroCard(
            LinearLayout(c).apply { gravity = Gravity.CENTER_VERTICAL
                addView(c.avatar(Store.displayName, 56))
                addView(LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; setPadding(c.dp(14), 0, 0, 0)
                    addView(c.text(Store.displayName, 20f, C.TEXT, true))
                    addView(c.text(listOf(Store.city, Store.about).filter { it.isNotEmpty() }.joinToString("  |  ").ifEmpty { "Add your details" }, 13f, C.SUB)) }) },
            c.button("Edit profile", false) { editProfile() }.apply { (layoutParams as LinearLayout.LayoutParams).topMargin = c.dp(12) },
            c.settingRow("lock", "Change PIN", "Your login PIN. Stored only on this phone") { pinDialog() },
            c.divider(), c.settingRow("user", "Log out", "You will need your PIN to come back") {
                (requireActivity().application as NamazApp).loggedIn = false
                startActivity(Intent(c, AuthActivity::class.java)); requireActivity().finish() }))

        root.addView(c.card(c.label("lock", "LOCK"),
            c.stepper("Proof photo allowed after", Store.minWait, 1, 30, 1, "min") { Store.minWait = it },
            c.text("The lock starts at each prayer you switched on and stays on until you unlock it with a proof photo. There is no time limit. The clock on top shows how much prayer time is left. If the prayer time ends before you pray, ${Game.MISS_PENALTY} ${Game.unit} are cut. Changing the phone date or time costs 20 ${Game.unit}.", 12f, C.SUB)))

        val loc = if (Store.hasLocation) "%.2f, %.2f".format(Store.lat, Store.lon) else "Not set"
        root.addView(c.card(c.label("clock", "PRAYER TIMES"),
            c.settingRow("clock", "Calculation method", Scheduler.METHODS[Store.method]) { pickMethod() },
            c.divider(),
            c.settingRow("pin", "Location", "$loc  (tap to update)") {
                Toast.makeText(c, "Finding your location...", Toast.LENGTH_SHORT).show()
                Loc.refresh(c) { ok -> if (isAdded) { Toast.makeText(c, if (ok) "Location updated" else "Turn on Location (GPS) and allow permission", Toast.LENGTH_LONG).show(); refresh() } } },
            c.divider(), c.stepper("Hijri date adjust", Store.hijriAdj, -2, 2, 1, "day") { Store.hijriAdj = it },
            c.divider(), c.text("Asr always follows the Hanafi rule. Use Hijri date adjust (+1 or -1) if your local moon sighting differs from the built-in calendar.", 12f, C.SUB)))

        root.addView(c.card(c.label("font", "LOOK AND SOUND"),
            c.settingRow("font", "App font", Fonts.CHOICES[Store.uiFont]) { pick("App font", Fonts.CHOICES.values.toList(), Fonts.CHOICES.keys.indexOf(Store.uiFont)) { Store.uiFont = Fonts.CHOICES.keys.toList()[it]; refresh() } },
            c.divider(),
            c.toggle("Sound effects", "Chimes, popups and beads", Store.sound) { Store.sound = it },
            c.toggle("Vibration", "Small buzz on taps", Store.haptics) { Store.haptics = it },
            c.toggle("Calm animations", "Slower, softer motion", Store.calm) { Store.calm = it },
            c.toggle("Kids mode", "Stars instead of points", Store.kids) { Store.kids = it }))

        val trNames = listOf("Hindi", "Urdu", "Roman Urdu", "None")
        val trKeys = listOf("hi", "ur", "ru", "off")
        root.addView(c.card(c.label("book", "QURAN"),
            c.toggle("Roman reading", "Arabic in English letters, under every ayah", Store.roman) { Store.roman = it },
            c.settingRow("book", "Reader theme", if (Store.readerTheme == "paper") "Paper (light)" else "Classic light") { pick("Reader theme", listOf("Classic light", "Paper (light)"), if (Store.readerTheme == "paper") 1 else 0) { Store.readerTheme = if (it == 1) "paper" else "dark"; refresh() } },
            c.divider(),
            c.settingRow("book", "Translation", trNames[trKeys.indexOf(Store.translation).coerceAtLeast(0)]) { pick("Translation", trNames, trKeys.indexOf(Store.translation)) { Store.translation = trKeys[it]; refresh() } },
            c.divider(),
            c.settingRow("speaker", "Reciter", QuranRepo.RECITERS[Store.reciter]) { pick("Reciter", QuranRepo.RECITERS.values.toList(), QuranRepo.RECITERS.keys.indexOf(Store.reciter)) { Store.reciter = QuranRepo.RECITERS.keys.toList()[it]; refresh() } },
            c.divider(),
            c.stepper("Arabic text size", Store.quranSize, 22, 48, 2, "") { Store.quranSize = it },
            c.text("Indo-Pak (Nastaleeq) script as printed in South Asia. Audio streams from the internet.", 12f, C.SUB)))

        val perms = Perms.STEPS.map { s ->
            val ok = Perms.granted(c, s.id)
            c.settingRow(if (ok) "check" else "empty", s.title, if (ok) "Allowed" else if (s.required) "Needed. Tap to fix" else "Recommended. Tap to fix") {
                if (!ok) startActivity(Intent(c, OnboardingActivity::class.java).putExtra("only", s.id)) }
        }
        root.addView(c.card(*(listOf(c.label("shield", "PERMISSIONS")) + perms).toTypedArray()))

        val prev = LinearLayout(c).apply { Scheduler.NAMES.forEach { n -> addView(c.button(n, false) {
            startActivity(Intent(c, LockActivity::class.java).putExtra("preview", true).putExtra("name", n)) }.apply {
            textSize = 10f; setPadding(0, 0, 0, 0); layoutParams = LinearLayout.LayoutParams(0, c.dp(44), 1f).apply { marginEnd = c.dp(4) } }) } }
        root.addView(c.card(c.label("moon", "PREVIEW LOCK SCREENS"), prev))

        root.addView(c.card(c.label("bulb", "ABOUT"),
            c.text("Namaz Lock 2.0", 16f), c.text("Hanafi prayer times, prayer-first phone lock, Quran, rewards and family leaderboard.", 12f, C.SUB).apply { setPadding(0, 0, 0, c.dp(12)) },
            c.button("Reset progress", false) {
                AlertDialog.Builder(c).setTitle("Reset progress?").setMessage("Points, streaks, badges and bookmarks on this phone will be erased. Settings and profile stay.")
                    .setPositiveButton("Reset") { _, _ -> Game.resetProgress(); Store.sp.edit().remove("q_marks").remove("q_last_s").apply(); refresh() }.setNegativeButton("Cancel", null).show() }))
    }

    private fun pick(title: String, items: List<String>, sel: Int, onPick: (Int) -> Unit) {
        AlertDialog.Builder(requireContext()).setTitle(title).setSingleChoiceItems(items.toTypedArray(), sel) { d, i -> onPick(i); d.dismiss() }.show()
    }

    private fun editProfile() {
        val c = requireContext()
        val n = c.input("Your name", Store.name); val city = c.input("City", Store.city); val about = c.input("About you (optional)", Store.about)
        val box = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; setPadding(c.dp(20), c.dp(16), c.dp(20), c.dp(4)); addView(n); addView(city); addView(about) }
        AlertDialog.Builder(c).setTitle("Your profile").setView(box).setPositiveButton("Save") { _, _ ->
            if (n.text.toString().isBlank()) Toast.makeText(c, "Please enter a name", Toast.LENGTH_SHORT).show()
            else { Store.name = n.text.toString().take(20); Store.city = city.text.toString().take(30); Store.about = about.text.toString().take(40); Family.push(c, true); refresh() }
        }.setNegativeButton("Cancel", null).show()
    }

    private fun pinDialog() {
        val c = requireContext()
        val p = c.input("New PIN (4 to 6 digits)").apply { inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD }
        val box = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; setPadding(c.dp(20), c.dp(16), c.dp(20), c.dp(4)); addView(p) }
        val b = AlertDialog.Builder(c).setTitle("Change PIN").setView(box).setPositiveButton("Save") { _, _ ->
            val v = p.text.toString()
            if (v.length in 4..6) { Store.setPin(v); (requireActivity().application as NamazApp).loggedIn = true; refresh() } else Toast.makeText(c, "PIN must be 4 to 6 digits", Toast.LENGTH_SHORT).show()
        }.setNegativeButton("Cancel", null)
        b.show()
    }

    private fun pickMethod() {
        val keys = Scheduler.METHODS.keys.toList()
        AlertDialog.Builder(requireContext()).setTitle("Calculation method")
            .setSingleChoiceItems(Scheduler.METHODS.values.toTypedArray(), keys.indexOf(Store.method)) { d, i ->
                Store.method = keys[i]; Scheduler.scheduleAll(requireContext()); d.dismiss(); refresh() }.show()
    }
}
