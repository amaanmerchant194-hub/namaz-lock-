package com.namazlock.app

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.abs

/** Checks a proof photo. Nothing here needs the internet. */
object Proof {
    class Verdict(val ok: Boolean, val msg: String)

    private val GOOD = setOf("rug", "carpet", "prayer", "prayer rug", "textile", "pattern", "bead", "necklace", "rosary", "jewellery", "jewelry",
        "fashion accessory", "mosque", "place of worship", "flooring", "floor", "mat", "tapestry", "tasbih", "prayer beads", "linens", "woven fabric", "wool", "craft", "bedding")
    private val SCREEN = setOf("screen", "display device", "monitor", "computer monitor", "television", "laptop", "netbook", "mobile phone", "smartphone",
        "tablet computer", "electronic device", "gadget", "computer", "display", "photograph", "poster", "picture frame", "paper", "text", "document", "book")

    /** Small average-hash (8x8) so the same picture cannot be used twice. */
    fun hash(b: Bitmap): Long {
        val s = Bitmap.createScaledBitmap(b, 8, 8, true); val g = IntArray(64); var sum = 0
        for (i in 0 until 64) { val p = s.getPixel(i % 8, i / 8); g[i] = (Color.red(p) * 3 + Color.green(p) * 6 + Color.blue(p)) / 10; sum += g[i] }
        val avg = sum / 64; var h = 0L
        for (i in 0 until 64) if (g[i] >= avg) h = h or (1L shl i)
        return h
    }
    private fun lumaAndSharp(b: Bitmap): Pair<Double, Double> {
        val s = Bitmap.createScaledBitmap(b, 96, 96, true); val g = Array(96) { y -> IntArray(96) { x -> val p = s.getPixel(x, y); (Color.red(p) * 3 + Color.green(p) * 6 + Color.blue(p)) / 10 } }
        var sum = 0.0; for (y in 0 until 96) for (x in 0 until 96) sum += g[y][x]
        var m = 0.0; var m2 = 0.0; var n = 0
        for (y in 1 until 95) for (x in 1 until 95) { val l = (4 * g[y][x] - g[y - 1][x] - g[y + 1][x] - g[y][x - 1] - g[y][x + 1]).toDouble(); m += l; m2 += l * l; n++ }
        val mean = m / n
        return Pair(sum / (96 * 96), m2 / n - mean * mean)
    }

    private fun seen(): List<Long> = (Store.sp.getString("proof_hashes", "") ?: "").split(",").mapNotNull { it.toLongOrNull() }
    fun remember(h: Long) = Store.sp.edit().putString("proof_hashes", (listOf(h) + seen()).take(30).joinToString(",")).apply()

    fun check(bmp: Bitmap, labels: List<Pair<String, Float>>): Verdict {
        val (luma, sharp) = lumaAndSharp(bmp)
        if (luma < 28) return Verdict(false, "The photo is too dark. Switch on a light and try again.")
        if (sharp < 20) return Verdict(false, "The photo is blurry. Hold the phone steady.")
        val screen = labels.firstOrNull { it.first in SCREEN && it.second >= 0.65f }
        val good = labels.firstOrNull { it.first in GOOD && it.second >= 0.45f }
        if (screen != null && good == null) return Verdict(false, "This looks like a screen or a printed photo (${screen.first}). Take a live photo of your real janamaz or tasbeeh.")
        if (good == null) return Verdict(false, "I cannot see a janamaz or tasbeeh. Seen: " + labels.take(3).joinToString { it.first }.ifEmpty { "nothing clear" })
        val h = hash(bmp)
        if (seen().any { java.lang.Long.bitCount(it xor h) <= 3 }) return Verdict(false, "This looks the same as an earlier proof photo. Take a fresh photo.")
        remember(h)
        return Verdict(true, "Verified")
    }
}
