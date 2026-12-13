package com.namazlock.app

import android.content.Intent
import android.os.Bundle
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager

class MainActivity : AppCompatActivity() {
    private lateinit var nav: NavBar
    private val tabs = listOf(Triple("home", "Home", "home"), Triple("prayers", "Prayers", "clock"), Triple("quran", "Quran", "book"), Triple("rewards", "Rewards", "trophy"),
        Triple("family", "Family", "family"), Triple("settings", "Settings", "gear"))
    private var current = 0

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        // Order: intro -> login / create account -> permissions -> app
        val app = application as NamazApp
        if (!Store.welcomed) { startActivity(Intent(this@MainActivity, OnboardingActivity::class.java).putExtra("stage", "welcome")); finish(); return }
        if (!Store.hasAccount || !app.loggedIn) { startActivity(Intent(this@MainActivity, AuthActivity::class.java)); finish(); return }
        if (!Store.onboarded) { startActivity(Intent(this@MainActivity, OnboardingActivity::class.java).putExtra("stage", "perms")); finish(); return }
        // lock still on (phone restarted, app killed): bring the lock screen back
        if (Store.lockActive) startActivity(Intent(this@MainActivity, LockActivity::class.java))
        nav = NavBar(this@MainActivity, tabs) { select(it) }
        setContentView(LinearLayout(this@MainActivity).apply {
            orientation = LinearLayout.VERTICAL; setBackgroundColor(C.BG)
            addView(FrameLayout(context).apply { id = R.id.container; layoutParams = LinearLayout.LayoutParams(-1, 0, 1f) })
            addView(nav, LinearLayout.LayoutParams(-1, -2).apply { setMargins(dp(14), dp(2), dp(14), dp(12)) })
        })
        if (b == null) select(0) else { current = b.getInt("tab", 0); nav.select(current) }
        // missed-prayer summary popup
        val hit = Game.settleMissed(this@MainActivity)
        if (hit.isNotEmpty()) Pop.show(this@MainActivity, "warn", "Missed prayers", "${Store.displayName}, you missed ${hit.joinToString()}. -${hit.size * Game.MISS_PENALTY} ${Game.unit}. Try to pray on time today, insha Allah.", "OK", "bad")
    }

    override fun onSaveInstanceState(o: Bundle) { super.onSaveInstanceState(o); o.putInt("tab", current) }

    private fun fragmentFor(i: Int): Fragment = when (i) { 0 -> HomeFragment(); 1 -> PrayersFragment(); 2 -> QuranFragment(); 3 -> RewardsFragment(); 4 -> FamilyFragment(); else -> SettingsFragment() }

    fun select(i: Int) {
        QuranPlayer.stop()
        supportFragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)
        if (i == current && supportFragmentManager.findFragmentById(R.id.container) != null) { nav.select(i); return }
        current = i; nav.select(i)
        supportFragmentManager.beginTransaction().setReorderingAllowed(true).replace(R.id.container, fragmentFor(i)).commit()
    }

    fun openTasbeeh() {
        supportFragmentManager.beginTransaction().setReorderingAllowed(true).replace(R.id.container, TasbeehFragment()).addToBackStack("tasbeeh").commit()
    }
    fun openQibla() {
        supportFragmentManager.beginTransaction().setReorderingAllowed(true).replace(R.id.container, QiblaFragment()).addToBackStack("qibla").commit()
    }
    fun openHijri() {
        supportFragmentManager.beginTransaction().setReorderingAllowed(true).replace(R.id.container, HijriFragment()).addToBackStack("hijri").commit()
    }
    fun openDurood() {
        supportFragmentManager.beginTransaction().setReorderingAllowed(true).replace(R.id.container, DuroodFragment()).addToBackStack("durood").commit()
    }
    fun openReader(surah: Int, ayah: Int) {
        supportFragmentManager.beginTransaction().setReorderingAllowed(true).replace(R.id.container, ReaderFragment.make(surah, ayah)).addToBackStack("reader").commit()
    }
}
