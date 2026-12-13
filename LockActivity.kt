package com.namazlock.app

import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.animation.ValueAnimator
import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.animation.*
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import java.io.File

class LockActivity : AppCompatActivity() {
    private var player: MediaPlayer? = null
    private var pulse: ObjectAnimator? = null
    private var preview = false
    private var prayerName = ""
    private var winStart = 0L
    private var winEnd = 0L
    private var shotStart = 0L
    private var ended = false
    private var busy = false
    private val ui = Handler(Looper.getMainLooper())
    private lateinit var status: TextView
    private lateinit var proofBtn: Button
    private lateinit var scene: LockScene
    private lateinit var ring: RingView
    private lateinit var ringBox: FrameLayout
    private lateinit var clock: TextView
    private lateinit var sub: TextView
    private val READY = "Take proof photo"
    private val photo by lazy { File(File(cacheDir, "proof").apply { mkdirs() }, "proof.jpg") }

    private val camera = registerForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        Store.sp.edit().putLong("verifying_until", 0).apply()
        busy = false
        if (!saved || !photo.exists() || photo.length() < 5_000) return@registerForActivityResult
        // The photo must have been taken right now (not an old file)
        if (photo.lastModified() < shotStart - 3_000) { fail("That photo is old. Take a fresh live photo."); return@registerForActivityResult }
        status.text = "Checking photo..."; proofBtn.isEnabled = false
        val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
        val bmp = BitmapFactory.decodeFile(photo.absolutePath, opts)
        if (bmp == null) { fail("Could not read the photo. Try again."); return@registerForActivityResult }
        val img = try { InputImage.fromFilePath(this@LockActivity, FileProvider.getUriForFile(this@LockActivity, "$packageName.files", photo)) } catch (e: Exception) { InputImage.fromBitmap(bmp, 0) }
        val labeler = ImageLabeling.getClient(ImageLabelerOptions.Builder().setConfidenceThreshold(0.4f).build())
        labeler.process(img).addOnSuccessListener { ls ->
            val v = Proof.check(bmp, ls.map { it.text.lowercase() to it.confidence })
            photo.delete()
            if (v.ok) success() else fail(v.msg)
        }.addOnFailureListener { photo.delete(); fail("Could not check the photo. Try again.") }
    }

    private fun fail(msg: String) {
        Sfx.play("error"); Sfx.buzz(120)
        val sp = Store.sp; val n = sp.getInt("proof_fails", 0) + 1
        status.text = msg; shake(ringBox); shake(status)
        if (n >= 3 && !preview) {
            sp.edit().putInt("proof_fails", 0).putLong("proof_block", SystemClock.elapsedRealtime() + 2 * 60_000L).apply()
            Pop.show(this@LockActivity, "warn", "Too many tries", "3 photos were rejected. Wait 2 minutes, then take a real photo of your janamaz or tasbeeh.", "OK", "bad")
        } else sp.edit().putInt("proof_fails", n).apply()
    }

    private fun shake(v: View) { ObjectAnimator.ofFloat(v, "translationX", 0f, -dp(14).toFloat(), dp(14).toFloat(), -dp(10).toFloat(), dp(10).toFloat(), -dp(5).toFloat(), 0f).setDuration(500).start() }

    private fun enter(v: View, delay: Long, dy: Float, overshoot: Boolean = false) {
        v.alpha = 0f; v.translationY = dy
        if (overshoot) { v.scaleX = 0.5f; v.scaleY = 0.5f }
        v.animate().alpha(1f).translationY(0f).scaleX(1f).scaleY(1f).setStartDelay(delay).setDuration(700)
            .setInterpolator(if (overshoot) OvershootInterpolator(1.6f) else DecelerateInterpolator()).start()
    }

    private fun success() {
        ended = true; stopAzaan(); pulse?.cancel()
        if (!preview) Lock.release()
        val res = if (preview) Game.Result(0, emptyList(), null, false, true, 0) else Game.award(this@LockActivity, prayerName, winStart, winEnd)
        status.text = "Maa shaa Allah, ${Store.displayName}"
        ring.animateTo(1f, 600)
        ringBox.animate().scaleX(1.1f).scaleY(1.1f).setDuration(350).setInterpolator(OvershootInterpolator(3f)).start()
        val a = IntArray(2); val b = IntArray(2); ringBox.getLocationOnScreen(a); scene.getLocationOnScreen(b)
        val cx = a[0] - b[0] + ringBox.width / 2f; val cy = a[1] - b[1] + ringBox.height / 2f
        ui.postDelayed({ scene.burst(cx, cy) }, 500); ui.postDelayed({ scene.burst(cx, cy) }, 850)
        ui.postDelayed({ Game.celebrate(this@LockActivity, res) { finish() } }, 1500)
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        @Suppress("DEPRECATION") window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        val sp = Store.sp
        preview = intent.getBooleanExtra("preview", false)
        if (!preview && !Store.lockActive) { finish(); return }
        prayerName = if (preview) intent.getStringExtra("name") ?: "Isha" else Store.lockName
        winStart = if (preview) System.currentTimeMillis() else Store.lockWinStart
        winEnd = if (preview) System.currentTimeMillis() + 120_000 else Store.lockEnd
        val total = (winEnd - winStart).coerceAtLeast(1)
        val minWaitMs = if (preview) 5_000L else Store.minWait * 60_000L
        val previewStart = SystemClock.elapsedRealtime()

        scene = LockScene(this@LockActivity, prayerName, Store.calm); ring = RingView(this@LockActivity).apply { calm = Store.calm }
        clock = text("", 44f, C.LTEXT, true).apply { gravity = Gravity.CENTER; setShadowLayer(8f, 0f, 3f, 0x99000000.toInt()) }
        sub = text("prayer time left", 12f, C.LSUB).apply { gravity = Gravity.CENTER }
        ringBox = FrameLayout(this@LockActivity).apply {
            layoutParams = LinearLayout.LayoutParams(dp(270), dp(270))
            addView(ring, FrameLayout.LayoutParams(-1, -1))
            addView(LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; addView(clock); addView(sub) }, FrameLayout.LayoutParams(-1, -1))
        }
        status = text("${Store.displayName}, pray first. Then show your janamaz or tasbeeh.", 15f, C.LTEXT).apply { gravity = Gravity.CENTER; setPadding(0, dp(8), 0, dp(14)); setShadowLayer(8f, 0f, 3f, 0x99000000.toInt()) }
        proofBtn = button(READY) {
            val blockLeft = Store.sp.getLong("proof_block", 0) - SystemClock.elapsedRealtime()
            if (blockLeft > 0) { status.text = "Please wait ${blockLeft / 1000 + 1}s before the next try."; Sfx.play("error"); return@button }
            if (busy) return@button
            busy = true; shotStart = System.currentTimeMillis(); photo.delete()
            Store.sp.edit().putLong("verifying_until", System.currentTimeMillis() + 120_000).apply()
            try { camera.launch(FileProvider.getUriForFile(this@LockActivity, "$packageName.files", photo)) } catch (e: Exception) { busy = false; Store.sp.edit().putLong("verifying_until", 0).apply(); status.text = "No camera app found." }
        }
        val azaanBtn = button("Stop azaan", false) { stopAzaan() }
        val panel = card(label("camera", "PROOF OF PRAYER"), proofBtn, azaanBtn).apply { background = round(0xF5FFFFFF.toInt(), dp(22)) }
        val emergency = text("Emergency unlock (costs 30 ${Game.unit})", 13f, C.LSUB).apply {
            gravity = Gravity.CENTER; setPadding(0, dp(10), 0, dp(6))
            setOnClickListener { emergencyUnlock() }
        }
        val title = LinearLayout(this@LockActivity).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            addView(text(Scheduler.ARABIC[prayerName] ?: "", 38f, 0xFF8FD6A8.toInt(), true).apply { gravity = Gravity.CENTER; typeface = Fonts.arabicTitle() })
            addView(text("$prayerName time", 24f, C.LTEXT, true).apply { gravity = Gravity.CENTER }) }
        val content = LinearLayout(this@LockActivity).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL; setPadding(dp(24), dp(52), dp(24), dp(20))
            addView(title); addView(ringBox); addView(status)
            addView(panel, LinearLayout.LayoutParams(-1, -2)); addView(emergency)
        }
        setContentView(FrameLayout(this@LockActivity).apply { setBackgroundColor(C.BG); addView(scene, FrameLayout.LayoutParams(-1, -1)); addView(ScrollView(context).apply { isFillViewport = true; addView(content) }) })
        enter(title, 100, -dp(30).toFloat()); enter(ringBox, 250, 0f, true); enter(status, 600, dp(20).toFloat()); enter(panel, 750, dp(90).toFloat()); enter(emergency, 1000, 0f)

        if (!preview && sp.getLong("azaan_for", 0) != Store.lockStart) { sp.edit().putLong("azaan_for", Store.lockStart).apply(); playAzaan() }

        pulse = ObjectAnimator.ofPropertyValuesHolder(proofBtn, PropertyValuesHolder.ofFloat("scaleX", 1f, 1.04f), PropertyValuesHolder.ofFloat("scaleY", 1f, 1.04f))
            .apply { duration = 700; repeatCount = ValueAnimator.INFINITE; repeatMode = ValueAnimator.REVERSE }

        // One tick per second. The lock has NO end time: it stays until the proof is accepted.
        val tick = object : Runnable { override fun run() {
            if (ended || isFinishing) return
            if (!preview) Lock.checkClock(this@LockActivity)
            val left = if (preview) winEnd - System.currentTimeMillis() else Lock.windowLeft()
            if (left > 0) {
                val s = left / 1000
                clock.text = "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60); sub.text = "$prayerName time left"
                ring.animateTo((left / total.toFloat()).coerceIn(0f, 1f), 1000)
            } else {
                val late = -left / 1000
                clock.text = "%d:%02d:%02d".format(late / 3600, late / 60 % 60, late % 60); clock.setTextColor(C.RED); sub.text = "time is over | qaza | late by"
                ring.animateTo(0f, 300)
                if (!preview && !shownOver) { shownOver = true; onWindowOver() }
            }
            val since = if (preview) SystemClock.elapsedRealtime() - previewStart else Lock.sinceStart()
            val wait = minWaitMs - since; val ready = wait <= 0 && !busy
            proofBtn.isEnabled = ready; proofBtn.alpha = if (ready) 1f else 0.4f
            proofBtn.text = if (ready) READY else if (busy) "Camera open..." else "Proof photo in %02d:%02d".format(wait / 60000, wait / 1000 % 60)
            if (ready && pulse?.isRunning == false) pulse?.start()
            ui.postDelayed(this, 1000)
        } }
        ui.post(tick)
    }

    private var shownOver = false

    private fun onWindowOver() {
        val hit = Game.settleMissed(this@LockActivity)
        status.text = "Time is over. You can still pray qaza and unlock."
        if (prayerName in hit) Pop.show(this@LockActivity, "warn", "Waqt khatam", "${Store.displayName}, $prayerName time ended. -${Game.MISS_PENALTY} ${Game.unit}. Pray qaza now and unlock your phone.", "OK, I will pray", "bad")
    }

    private fun emergencyUnlock() {
        if (preview) { finish(); return }
        val key = "emerg:" + Game.today()
        if (Store.sp.getBoolean(key, false)) { Pop.show(this@LockActivity, "lock", "Already used today", "Emergency unlock can be used once a day. Take a proof photo to unlock.", "OK", "info"); return }
        Pop.show(this@LockActivity, "warn", "Emergency unlock?", "Only for a real emergency. It costs 30 ${Game.unit}, and this prayer still counts as missed.", "Unlock", "bad", "Cancel", null, {
            Store.sp.edit().putBoolean(key, true).apply(); Game.penalty(this@LockActivity, 30, "Emergency unlock"); Lock.release(); ended = true; stopAzaan(); finish() }, false)
    }

    private fun playAzaan() {
        if (prayerName in (Store.sp.getStringSet("azaan_off", emptySet()) ?: emptySet())) return
        val res = resources.getIdentifier("azaan", "raw", packageName)
        player = if (res != 0) MediaPlayer.create(this@LockActivity, res) else MediaPlayer.create(this@LockActivity, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM))
        player?.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build())
        player?.start()
    }
    private fun stopAzaan() { try { player?.stop(); player?.release() } catch (_: Exception) {}; player = null }
    @Deprecated("lock screen") override fun onBackPressed() {}
    override fun onDestroy() { pulse?.cancel(); ui.removeCallbacksAndMessages(null); stopAzaan(); super.onDestroy() }
}
