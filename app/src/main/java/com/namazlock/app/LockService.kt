package com.namazlock.app

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent

class LockService : AccessibilityService() {
    companion object { var instance: LockService? = null }

    // Apps that stay usable during lock (calls + system UI)
    private val allowed = setOf("com.namazlock.app", "com.android.systemui",
        "com.google.android.dialer", "com.android.dialer", "com.samsung.android.dialer", "com.android.server.telecom")

    override fun onServiceConnected() { instance = this }
    override fun onUnbind(intent: Intent?): Boolean { instance = null; return super.onUnbind(intent) }

    private fun locked(): Boolean {
        return Store.lockActive && System.currentTimeMillis() > Store.sp.getLong("verifying_until", 0)
    }

    fun showLock() {
        startActivity(Intent(this, LockActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    override fun onAccessibilityEvent(e: AccessibilityEvent) {
        if (e.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = e.packageName?.toString() ?: return
        if (pkg == packageName) { Game.settleMissed(this); return }
        if (locked() && pkg !in allowed) { Lock.checkClock(this); showLock() }
    }
    override fun onInterrupt() {}
}
