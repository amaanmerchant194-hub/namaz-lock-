package com.namazlock.app

import android.animation.ObjectAnimator
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.animation.OvershootInterpolator
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

/** First screen of the app: create a local account (name + PIN) or log in. Everything is saved on this phone only. */
class AuthActivity : AppCompatActivity() {
    private var kids = false
    private var fails = 0

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val register = !Store.hasAccount
        val logo = FrameLayout(this@AuthActivity).apply { layoutParams = LinearLayout.LayoutParams(dp(112), dp(112)).apply { gravity = Gravity.CENTER_HORIZONTAL; bottomMargin = dp(14) }
            background = android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TL_BR, intArrayOf(0x552F7D4F, 0x112F7D4F)).apply { shape = android.graphics.drawable.GradientDrawable.OVAL; setStroke(dp(2), 0x882F7D4F.toInt()) }
            addView(if (register) icon("mosque", 60, C.ACCENT) else avatar(Store.displayName, 84), FrameLayout.LayoutParams(dp(if (register) 60 else 84), dp(if (register) 60 else 84), Gravity.CENTER)) }
        val col = LinearLayout(this@AuthActivity).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(24), dp(56), dp(24), dp(32)) }
        col.addView(logo)
        if (register) buildRegister(col) else buildLogin(col)
        setContentView(FrameLayout(this@AuthActivity).apply { addView(PatternBg(context), FrameLayout.LayoutParams(-1, -1))
            addView(ScrollView(context).apply { isVerticalScrollBarEnabled = false; isFillViewport = true; addView(col) }, FrameLayout.LayoutParams(-1, -1)) })
        logo.scaleX = 0.4f; logo.scaleY = 0.4f; logo.alpha = 0f; logo.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(700).setInterpolator(OvershootInterpolator(1.8f)).start()
        for (i in 1 until col.childCount) col.getChildAt(i).apply { alpha = 0f; translationY = dp(30).toFloat(); animate().alpha(1f).translationY(0f).setStartDelay(150L + i * 70L).setDuration(450).start() }
    }

    private fun shake(v: View) { ObjectAnimator.ofFloat(v, "translationX", 0f, -dp(14).toFloat(), dp(14).toFloat(), -dp(8).toFloat(), dp(8).toFloat(), 0f).setDuration(400).start() }
    private fun pinField(hintText: String) = input(hintText).apply { inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD; filters = arrayOf(android.text.InputFilter.LengthFilter(6)) }

    private fun enter() {
        (application as NamazApp).loggedIn = true
        startActivity(Intent(this@AuthActivity, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)); finish()
    }

    // ---------------- create account ----------------
    private fun buildRegister(col: LinearLayout) {
        col.addView(text("Welcome to Namaz Lock", 28f, C.TEXT, true).apply { gravity = Gravity.CENTER })
        col.addView(text("Create your account. It stays only on this phone.", 14f, C.SUB).apply { gravity = Gravity.CENTER; setPadding(0, dp(4), 0, dp(20)) })
        val name = input("Your name"); val city = input("City (optional)"); val pin = pinField("Create a PIN (4 to 6 digits)"); val pin2 = pinField("Confirm PIN")
        val adult = chipChoice("Adult", true); val kid = chipChoice("Kids", false)
        fun pick(k: Boolean) { kids = k; paintChip(adult, !k); paintChip(kid, k); Sfx.play("tap") }
        adult.setOnClickListener { pick(false) }; kid.setOnClickListener { pick(true) }
        val err = text("", 13f, C.RED).apply { gravity = Gravity.CENTER; setPadding(0, 0, 0, dp(8)) }
        col.addView(card(name, city, pin, pin2, section("Who will use this?"), LinearLayout(this@AuthActivity).apply { addView(adult); addView(kid) }))
        col.addView(err)
        col.addView(button("Create account") {
            val n = name.text.toString().trim(); val p1 = pin.text.toString(); val p2 = pin2.text.toString()
            when {
                n.length < 2 -> fail(err, name, "Please enter your name")
                p1.length !in 4..6 -> fail(err, pin, "PIN must be 4 to 6 digits")
                p1 != p2 -> fail(err, pin2, "The two PINs do not match")
                else -> { Store.name = n.take(20); Store.city = city.text.toString().take(30); Store.setPin(p1); Store.kids = kids; Store.hasAccount = true; Sfx.play("success"); Sfx.buzz(60); enter() }
            } })
        col.addView(text("Your PIN opens the app every time. Do not forget it.", 12f, C.SUB).apply { gravity = Gravity.CENTER })
    }

    private fun fail(err: TextView, field: View, msg: String) { err.text = msg; Sfx.play("error"); Sfx.buzz(100); shake(field) }
    private fun chipChoice(t: String, on: Boolean) = text(t, 15f, C.ACCENT, true).apply { gravity = Gravity.CENTER; setPadding(dp(26), dp(11), dp(26), dp(11)); layoutParams = LinearLayout.LayoutParams(-2, -2).apply { marginEnd = dp(8) }; paintChip(this, on) }
    private fun paintChip(v: TextView, on: Boolean) { v.setTextColor(if (on) C.ON else C.ACCENT); v.background = round(if (on) C.ACCENT else 0x222F7D4F, dp(20)) }

    // ---------------- log in ----------------
    private fun buildLogin(col: LinearLayout) {
        col.addView(text("Assalamu Alaikum", 15f, C.SUB).apply { gravity = Gravity.CENTER })
        col.addView(text(Store.displayName, 32f, C.ACCENT, true).apply { gravity = Gravity.CENTER })
        val msg = text("Enter your PIN to continue", 14f, C.SUB).apply { gravity = Gravity.CENTER; setPadding(0, dp(6), 0, dp(16)) }
        col.addView(msg)
        val pin: EditText = pinField("PIN").apply { gravity = Gravity.CENTER; textSize = 24f }
        col.addView(pin)
        var blockUntil = 0L
        col.addView(button("Log in") {
            val left = blockUntil - SystemClock.elapsedRealtime()
            if (left > 0) { msg.text = "Too many tries. Wait ${left / 1000 + 1}s"; msg.setTextColor(C.RED); Sfx.play("error"); return@button }
            if (Store.checkPin(pin.text.toString())) { Sfx.play("success"); enter() }
            else { fails++; Sfx.play("error"); Sfx.buzz(150); pin.setText(""); shake(pin); msg.setTextColor(C.RED)
                if (fails >= 5) { fails = 0; blockUntil = SystemClock.elapsedRealtime() + 30_000; msg.text = "Too many tries. Wait 30s" } else msg.text = "Wrong PIN. Try again." } })
        col.addView(button("Forgot PIN?", false) {
            Pop.show(this@AuthActivity, "warn", "Reset account?", "Without the PIN the account cannot be opened. Resetting erases your points, bookmarks and settings from this phone, and you start fresh.", "Reset everything", "bad", "Cancel", null, {
                Store.sp.edit().clear().apply(); (application as NamazApp).loggedIn = false
                startActivity(Intent(this@AuthActivity, MainActivity::class.java)); finish() }) })
    }

    @Deprecated("login") override fun onBackPressed() { finishAffinity() }
}
