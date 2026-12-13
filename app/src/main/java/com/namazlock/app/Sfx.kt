package com.namazlock.app

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.content.Context
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/** Sound effects made from pure tones in code: no audio files needed. */
object Sfx {
    private const val RATE = 22050
    private var appCtx: Context? = null
    fun init(c: Context) { appCtx = c.applicationContext }

    private val cache = HashMap<String, ShortArray>()

    private fun tone(freqs: List<Pair<Double, Int>>, vol: Double = 0.5, bell: Boolean = true): ShortArray {
        val total = freqs.sumOf { it.second } * RATE / 1000
        val out = ShortArray(total.toInt()); var pos = 0
        for ((f, ms) in freqs) {
            val n = ms * RATE / 1000
            for (i in 0 until n) {
                val t = i.toDouble() / RATE
                val env = if (bell) exp(-5.0 * i / n) * minOf(1.0, i / 120.0) else minOf(1.0, i / 120.0) * minOf(1.0, (n - i) / 200.0)
                val s = (sin(2 * PI * f * t) + 0.35 * sin(2 * PI * f * 2 * t)) * env * vol
                if (pos < out.size) out[pos++] = (s * 12000).toInt().coerceIn(-32000, 32000).toShort()
            }
        }
        return out
    }

    private fun data(kind: String) = cache.getOrPut(kind) {
        when (kind) {
            "tap" -> tone(listOf(880.0 to 45), 0.35)
            "bead" -> tone(listOf(660.0 to 60), 0.45)
            "pop" -> tone(listOf(523.0 to 70, 784.0 to 90), 0.4)
            "success" -> tone(listOf(523.0 to 120, 659.0 to 120, 784.0 to 120, 1047.0 to 360), 0.55)
            "level" -> tone(listOf(523.0 to 110, 659.0 to 110, 784.0 to 110, 1047.0 to 110, 1319.0 to 110, 1568.0 to 450), 0.6)
            "error" -> tone(listOf(220.0 to 160, 165.0 to 260), 0.5, false)
            "penalty" -> tone(listOf(392.0 to 150, 330.0 to 150, 262.0 to 150, 196.0 to 380), 0.5, false)
            "coin" -> tone(listOf(988.0 to 70, 1319.0 to 260), 0.5)
            else -> tone(listOf(660.0 to 60))
        }
    }

    fun play(kind: String) {
        if (!Store.sound) return
        try {
            val d = data(kind)
            val track = AudioTrack.Builder()
                .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setBufferSizeInBytes(d.size * 2).setTransferMode(AudioTrack.MODE_STATIC).build()
            track.write(d, 0, d.size)
            track.setNotificationMarkerPosition(d.size - 1)
            track.setPlaybackPositionUpdateListener(object : AudioTrack.OnPlaybackPositionUpdateListener {
                override fun onMarkerReached(t: AudioTrack) { try { t.release() } catch (_: Exception) {} }
                override fun onPeriodicNotification(t: AudioTrack) {}
            })
            track.play()
        } catch (_: Exception) {}
    }

    @Suppress("DEPRECATION")
    fun buzz(ms: Long = 30) {
        if (!Store.haptics) return
        try {
            val v = appCtx?.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
            if (Build.VERSION.SDK_INT >= 26) v.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE)) else v.vibrate(ms)
        } catch (_: Exception) {}
    }
}
