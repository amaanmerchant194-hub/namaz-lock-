package com.namazlock.app

import android.app.Activity
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.appcompat.app.AlertDialog

/** Pretty popups and top banners used everywhere. */
object Pop {
    /** tone: "good", "bad" or "info". */
    fun show(a: Activity, iconKind: String, title: String, msg: String, primary: String = "OK", tone: String = "info",
             secondary: String? = null, onSecondary: (() -> Unit)? = null, onPrimary: (() -> Unit)? = null, sound: Boolean = true) {
        if (a.isFinishing || a.isDestroyed) return
        val accent = when (tone) { "good" -> C.GREEN; "bad" -> C.RED; else -> C.ACCENT }
        val lay = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
            setPadding(a.dp(24), a.dp(26), a.dp(24), a.dp(18)); background = cardBg(a, true) }
        val ic = a.icon(iconKind, 56, accent); lay.addView(ic)
        lay.addView(a.text(title, 22f, C.TEXT, true).apply { gravity = Gravity.CENTER; setPadding(0, a.dp(12), 0, a.dp(6)) })
        lay.addView(a.text(msg, 15f, C.SUB).apply { gravity = Gravity.CENTER; setLineSpacing(0f, 1.15f) })
        val d = AlertDialog.Builder(a).setView(lay).setCancelable(false).create()
        lay.addView(a.button(primary) { d.dismiss(); onPrimary?.invoke() }.apply { (layoutParams as LinearLayout.LayoutParams).topMargin = a.dp(18) })
        if (secondary != null) lay.addView(a.button(secondary, false) { d.dismiss(); onSecondary?.invoke() })
        d.window?.setBackgroundDrawableResource(android.R.color.transparent)
        d.show()
        if (sound) Sfx.play(when (tone) { "good" -> "success"; "bad" -> "penalty"; else -> "pop" })
        ic.scaleX = 0f; ic.scaleY = 0f; ic.animate().scaleX(1f).scaleY(1f).setDuration(520).setInterpolator(OvershootInterpolator(2.4f)).start()
        lay.alpha = 0f; lay.translationY = a.dp(30).toFloat(); lay.animate().alpha(1f).translationY(0f).setDuration(300).start()
    }

    /** Slide-down banner at the top of the screen. */
    fun banner(a: Activity, msg: String, tone: String = "good", iconKind: String = "star") {
        if (a.isFinishing || a.isDestroyed) return
        val accent = when (tone) { "good" -> C.GREEN; "bad" -> C.RED; else -> C.ACCENT }
        val b = LinearLayout(a).apply { gravity = Gravity.CENTER_VERTICAL; setPadding(a.dp(16), a.dp(12), a.dp(16), a.dp(12))
            background = round(0xFFFFFFFF.toInt(), a.dp(18)).apply { setStroke(a.dp(1), accent) }
            addView(a.icon(iconKind, 22, accent)); addView(a.text(msg, 14f, C.TEXT).apply { setPadding(a.dp(10), 0, 0, 0) }) }
        val lp = FrameLayout.LayoutParams(-1, -2, Gravity.TOP).apply { setMargins(a.dp(14), a.dp(40), a.dp(14), 0) }
        val root = a.window.decorView as ViewGroup
        root.addView(b, lp); b.translationY = -a.dp(140).toFloat(); b.alpha = 0f
        b.animate().translationY(0f).alpha(1f).setDuration(350).setInterpolator(OvershootInterpolator(1.2f)).start()
        Sfx.play(if (tone == "bad") "error" else "pop")
        b.postDelayed({ b.animate().translationY(-a.dp(140).toFloat()).alpha(0f).setDuration(300).withEndAction { root.removeView(b) }.start() }, 2600)
    }
}
