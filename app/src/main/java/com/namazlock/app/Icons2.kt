package com.namazlock.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.View
import android.widget.LinearLayout

/** Extra line-style icons: Quran, Kaaba, Hijri calendar and the five prayer symbols. */
class Icon2View(ctx: Context, private val kind: String, startColor: Int = C.ACCENT) : View(ctx) {
    var color: Int = startColor
        set(v) { field = v; invalidate() }
    private val f = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val l = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }

    private fun moon(c: Canvas, cx: Float, cy: Float, r: Float) {
        val a = Path().apply { addCircle(cx, cy, r, Path.Direction.CW) }
        val b = Path().apply { addCircle(cx + r * 0.45f, cy - r * 0.35f, r * 0.85f, Path.Direction.CW) }
        a.op(b, Path.Op.DIFFERENCE); c.drawPath(a, f)
    }

    /** Circle outline with the part below fromY filled (sun going down). */
    private fun phase(c: Canvas, fromY: Float) {
        c.drawCircle(12f, 12f, 8.5f, l)
        c.save()
        c.clipPath(Path().apply { addCircle(12f, 12f, 8.5f, Path.Direction.CW) })
        c.drawRect(0f, fromY, 24f, 24f, f)
        c.restore()
    }

    override fun onDraw(c: Canvas) {
        val s = minOf(width, height) / 24f; c.scale(s, s)
        f.color = color; l.color = color
        when (kind) {
            "quran" -> {
                l.strokeWidth = 2.6f
                val a = Path(); a.moveTo(3f, 5.5f); a.lineTo(12f, 13f); a.lineTo(21f, 5.5f); c.drawPath(a, l)
                val b = Path(); b.moveTo(3f, 11.5f); b.lineTo(12f, 19f); b.lineTo(21f, 11.5f); c.drawPath(b, l)
                c.drawLine(3f, 5.5f, 3f, 11.5f, l); c.drawLine(21f, 5.5f, 21f, 11.5f, l)
            }
            "kaaba" -> {
                l.strokeWidth = 2.2f
                c.drawRect(4.5f, 3.5f, 19.5f, 21f, l)
                c.drawLine(4.5f, 8f, 19.5f, 8f, l)
                for (k in 0..3) c.drawRect(7f + k * 3.2f, 10.2f, 8.6f + k * 3.2f, 11.4f, f)
                c.drawRect(9.5f, 14f, 14.5f, 21f, l)
            }
            "hijri" -> {
                l.strokeWidth = 2f
                c.drawRoundRect(RectF(3f, 5f, 21f, 21f), 4f, 4f, l)
                c.drawLine(8f, 3f, 8f, 7f, l); c.drawLine(16f, 3f, 16f, 7f, l)
                moon(c, 12f, 14.2f, 4f)
            }
            "p_fajr" -> { l.strokeWidth = 2f; phase(c, 15.5f) }
            "p_zuhr" -> {
                l.strokeWidth = 2f; c.drawCircle(12f, 12f, 4.8f, f)
                for (k in 0..7) { c.save(); c.rotate(k * 45f, 12f, 12f); c.drawLine(12f, 2.5f, 12f, 5.3f, l); c.restore() }
            }
            "p_asr" -> { l.strokeWidth = 2f; phase(c, 12f) }
            "p_maghrib" -> { l.strokeWidth = 2f; phase(c, 8.8f) }
            "p_isha" -> { moon(c, 12f, 12.5f, 8.5f); c.drawCircle(18.8f, 5.5f, 1.4f, f) }
        }
    }
}

private val NEW_ICONS = setOf("quran", "kaaba", "hijri", "p_fajr", "p_zuhr", "p_asr", "p_maghrib", "p_isha")

/** Same as icon(), but also knows the extra icons above. */
fun Context.icon2(kind: String, size: Int, color: Int = C.ACCENT): View =
    if (kind in NEW_ICONS) Icon2View(this, kind, color).apply { layoutParams = LinearLayout.LayoutParams(dp(size), dp(size)) }
    else icon(kind, size, color)
