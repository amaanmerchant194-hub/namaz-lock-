package com.namazlock.app

import android.media.AudioAttributes
import android.media.MediaPlayer

/** Plays a surah ayah by ayah from the internet and moves to the next ayah on its own. */
object QuranPlayer {
    var surah = 0; private set
    var ayah = 0; private set
    var playing = false; private set
    var loading = false; private set
    private var mp: MediaPlayer? = null
    private var count = 0
    var onChange: (() -> Unit)? = null
    var onError: ((String) -> Unit)? = null
    var onAyahDone: (() -> Unit)? = null

    fun play(s: Int, a: Int, total: Int) {
        stopPlayer(); surah = s; ayah = a; count = total; playing = true; loading = true; onChange?.invoke()
        QuranRepo.setLast(s, a)
        try {
            val m = MediaPlayer()
            m.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            m.setDataSource(QuranRepo.audioUrl(s, a))
            m.setOnPreparedListener { loading = false; it.start(); onChange?.invoke() }
            m.setOnCompletionListener {
                onAyahDone?.invoke()
                if (ayah < count) play(s, ayah + 1, count) else { playing = false; onChange?.invoke() }
            }
            m.setOnErrorListener { _, _, _ -> playing = false; loading = false; onChange?.invoke(); onError?.invoke("Could not play audio. Check your internet."); true }
            mp = m; m.prepareAsync()
        } catch (e: Exception) { playing = false; loading = false; onChange?.invoke(); onError?.invoke("Could not play audio.") }
    }

    fun togglePause() {
        val m = mp ?: return
        try { if (m.isPlaying) { m.pause(); playing = false } else { m.start(); playing = true } } catch (_: Exception) {}
        onChange?.invoke()
    }

    private fun stopPlayer() { try { mp?.stop(); mp?.release() } catch (_: Exception) {}; mp = null }
    fun stop() { stopPlayer(); playing = false; loading = false; onChange?.invoke() }
}
