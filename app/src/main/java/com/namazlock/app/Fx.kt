package com.namazlock.app

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.os.SystemClock
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.*
import kotlin.random.Random


class Theme(val sky: IntArray, val pos: FloatArray, val starAlpha: Float, val sun: Boolean, val bx: Float, val by: Float,
            val body: Int, val glow: Int, val skyline: Int, val clouds: Boolean)

/** One sky per prayer: Fajr dawn, Dhuhr day, Asr golden, Maghrib sunset, Isha night. */
fun themeFor(name: String): Theme = when (name) {
    "Fajr" -> Theme(intArrayOf(0xFF1B1F4B.toInt(), 0xFF5B3F7A.toInt(), 0xFFE58F6B.toInt()), floatArrayOf(0f, 0.55f, 1f), 0.4f, true, 0.28f, 0.80f, 0xFFFFD79A.toInt(), 0x66FFB36B, 0xFF140F2B.toInt(), false)
    "Dhuhr" -> Theme(intArrayOf(0xFF1B6FA8.toInt(), 0xFF4FA3D6.toInt(), 0xFF9AD5EE.toInt()), floatArrayOf(0f, 0.55f, 1f), 0f, true, 0.80f, 0.12f, 0xFFFFE9A0.toInt(), 0x66FFF2B0, 0xFF0E3B33.toInt(), true)
    "Asr" -> Theme(intArrayOf(0xFF3A6F8F.toInt(), 0xFFD9A15B.toInt(), 0xFFF0C27A.toInt()), floatArrayOf(0f, 0.6f, 1f), 0f, true, 0.78f, 0.24f, 0xFFFFF0B8.toInt(), 0x66FFD27A, 0xFF18301F.toInt(), true)
    "Maghrib" -> Theme(intArrayOf(0xFF1D1B4A.toInt(), 0xFFC4476B.toInt(), 0xFFF29B4B.toInt()), floatArrayOf(0f, 0.6f, 1f), 0.25f, true, 0.70f, 0.72f, 0xFFFFC27A.toInt(), 0x77FF8A4B, 0xFF1A0F1E.toInt(), false)
    else -> Theme(intArrayOf(0xFF050B1A.toInt(), 0xFF0B1B33.toInt(), 0xFF1A3A5A.toInt()), floatArrayOf(0f, 0.6f, 1f), 1f, false, 0.80f, 0.13f, 0xFFF5DC9A.toInt(), 0x55F5DC9A, 0xFF08111A.toInt(), false)
}

/** Animated night-sky prayer scene: twinkling stars, glowing moon, swinging lanterns, mosque skyline, celebration burst. */
class LockScene(c: Context, prayer: String = "Isha", private val calm: Boolean = false, private val arc: Float = -1f, private val skylineColor: Int = 0, private val lanterns: Boolean = true) : View(c) {
    private val th = themeFor(prayer)
    private class P(var x: Float, var y: Float, var vx: Float, var vy: Float, var life: Float, val color: Int, val size: Float)
    private val rnd = Random(7)
    private val n = 70
    private val sx = FloatArray(n) { rnd.nextFloat() }
    private val sy = FloatArray(n) { rnd.nextFloat() * 0.62f }
    private val sr = FloatArray(n) { 0.6f + rnd.nextFloat() * 1.6f }
    private val sf = FloatArray(n) { 0.6f + rnd.nextFloat() * 1.8f }
    private val sph = FloatArray(n) { rnd.nextFloat() * 6.28f }
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val parts = mutableListOf<P>()
    private val d = resources.displayMetrics.density
    private var last = SystemClock.uptimeMillis()
    private var bg: Shader? = null
    private val anim = ValueAnimator.ofFloat(0f, 1f).apply { duration = 1000; repeatCount = ValueAnimator.INFINITE; interpolator = LinearInterpolator(); addUpdateListener { invalidate() } }
    private val lx = floatArrayOf(0.10f, 0.26f, 0.93f); private val ll = floatArrayOf(0.12f, 0.07f, 0.30f)

    override fun onAttachedToWindow() { super.onAttachedToWindow(); anim.start() }
    override fun onDetachedFromWindow() { anim.cancel(); super.onDetachedFromWindow() }
    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
        bg = LinearGradient(0f, 0f, 0f, h.toFloat(), th.sky, th.pos, Shader.TileMode.CLAMP)
    }

    fun burst(cx: Float, cy: Float) {
        val cols = intArrayOf(0xFFE0B45A.toInt(), 0xFFF2D58A.toInt(), 0xFFFFFFFF.toInt(), 0xFF7FD6B0.toInt())
        repeat(if (calm) 45 else 90) { val a = rnd.nextFloat() * 6.283f; val s = (rnd.nextFloat() * 900f + 250f) * d / 2.5f
            parts.add(P(cx, cy, cos(a) * s, sin(a) * s - 300f * d / 2.5f, 1f, cols[rnd.nextInt(4)], (3f + rnd.nextFloat() * 5f) * d / 2.5f)) }
    }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat(); val now = SystemClock.uptimeMillis()
        val t = now / 1000f; val dt = min((now - last) / 1000f, 0.05f); last = now
        paint.style = Paint.Style.FILL; paint.shader = bg; c.drawRect(0f, 0f, w, h, paint); paint.shader = null

        if (th.starAlpha > 0f) for (i in 0 until n) { val a = th.starAlpha * (0.3f + 0.7f * (0.5f + 0.5f * sin(t * sf[i] * (if (calm) 0.5f else 1f) + sph[i])))
            paint.color = Color.argb((a * 255).toInt(), 255, 244, 214); c.drawCircle(sx[i] * w, sy[i] * h, sr[i] * d, paint) }

        // sun or moon with pulsing glow
        val mx = if (arc >= 0f) w * (0.14f + 0.72f * arc) else w * th.bx; val my = if (arc >= 0f) h * (0.40f - 0.22f * sin(Math.PI.toFloat() * arc)) else h * th.by; val mr = w * (if (th.sun) 0.09f else 0.075f); val pulse = 1f + (if (calm) 0.03f else 0.08f) * sin(t * 1.5f)
        paint.shader = RadialGradient(mx, my, mr * 3.4f * pulse, intArrayOf(th.glow, th.glow and 0x00FFFFFF), null, Shader.TileMode.CLAMP)
        c.drawCircle(mx, my, mr * 3.4f * pulse, paint); paint.shader = null
        if (th.sun) { paint.color = th.body; c.drawCircle(mx, my, mr, paint) } else {
            val cr = Path().apply { addCircle(mx, my, mr, Path.Direction.CW) }
            cr.op(Path().apply { addCircle(mx + mr * 0.55f, my - mr * 0.25f, mr * 0.85f, Path.Direction.CW) }, Path.Op.DIFFERENCE)
            paint.color = th.body; c.drawPath(cr, paint) }

        if (th.clouds) for (i in 0..2) {
            val x = (((t * (6f + i * 3f) * (if (calm) 0.5f else 1f) / 100f + i * 0.4f) % 1.5f) - 0.25f) * w; val y = h * (0.18f + i * 0.09f)
            paint.color = 0x55FFFFFF; c.drawRoundRect(RectF(x, y, x + 90 * d, y + 22 * d), 11 * d, 11 * d, paint)
            c.drawCircle(x + 30 * d, y, 16 * d, paint); c.drawCircle(x + 55 * d, y + 2 * d, 13 * d, paint) }

        // lanterns
        if (lanterns) for (i in lx.indices) {
            val x = lx[i] * w; val len = ll[i] * h
            c.save(); c.rotate((if (calm) 3f else 7f) * sin(t * 1.1f + i * 1.9f), x, 0f)
            paint.color = 0x88E0B45A.toInt(); paint.strokeWidth = d; c.drawLine(x, 0f, x, len, paint)
            paint.shader = RadialGradient(x, len + 13 * d, 34 * d, intArrayOf(0x55E0B45A, 0x00E0B45A), null, Shader.TileMode.CLAMP)
            c.drawCircle(x, len + 13 * d, 34 * d, paint); paint.shader = null
            paint.color = 0xFFB88A2E.toInt(); c.drawRect(x - 6 * d, len, x + 6 * d, len + 3 * d, paint); c.drawRect(x - 6 * d, len + 25 * d, x + 6 * d, len + 28 * d, paint)
            val flick = 0.75f + 0.25f * sin(t * 5f + i * 2f)
            paint.color = Color.argb((flick * 255).toInt(), 240, 200, 100); c.drawRoundRect(RectF(x - 8 * d, len + 3 * d, x + 8 * d, len + 25 * d), 6 * d, 6 * d, paint)
            c.restore()
        }

        // mosque skyline
        val u = w / 100f; val gy = h * 0.92f
        paint.color = if (skylineColor != 0) skylineColor else th.skyline
        c.drawRect(0f, gy, w, h, paint); c.drawRect(30 * u, gy - 9 * u, 70 * u, gy, paint)
        for (cx in floatArrayOf(33f, 67f)) { val p = Path(); p.moveTo((cx - 5) * u, gy - 9 * u); p.arcTo(RectF((cx - 5) * u, gy - 14 * u, (cx + 5) * u, gy - 4 * u), 180f, 180f); p.close(); c.drawPath(p, paint) }
        val dome = Path(); dome.moveTo(36 * u, gy - 9 * u); dome.arcTo(RectF(36 * u, gy - 23 * u, 64 * u, gy + 5 * u), 180f, 180f); dome.close(); c.drawPath(dome, paint)
        c.drawRect(49.6f * u, gy - 27 * u, 50.4f * u, gy - 22 * u, paint); c.drawCircle(50 * u, gy - 27.5f * u, 1.2f * u, paint)
        for ((mxp, hh) in listOf(20f to 30f, 80f to 30f, 9f to 22f, 91f to 22f)) {
            c.drawRect((mxp - 1.6f) * u, gy - hh * u, (mxp + 1.6f) * u, gy, paint)
            c.drawRect((mxp - 2.5f) * u, gy - (hh - 8) * u, (mxp + 2.5f) * u, gy - (hh - 9.5f) * u, paint)
            val tip = Path(); tip.moveTo((mxp - 2.2f) * u, gy - hh * u); tip.lineTo(mxp * u, gy - (hh + 6) * u); tip.lineTo((mxp + 2.2f) * u, gy - hh * u); tip.close(); c.drawPath(tip, paint)
        }
        c.drawRect(0f, gy - 5 * u, 5 * u, gy, paint); c.drawRect(95 * u, gy - 6 * u, 100 * u, gy, paint)
        for (k in 0..4) { val a = 0.35f + 0.65f * (0.5f + 0.5f * sin(t * 0.9f + k * 1.7f))
            paint.color = Color.argb((a * 255).toInt(), 240, 200, 100); c.drawRoundRect(RectF((33.5f + k * 7.5f) * u, gy - 7 * u, (35.5f + k * 7.5f) * u, gy - 3.5f * u), u, u, paint) }

        // celebration particles
        val it = parts.iterator()
        while (it.hasNext()) { val p = it.next()
            p.vy += 900f * d / 2.5f * dt; p.x += p.vx * dt; p.y += p.vy * dt; p.life -= dt * 0.9f
            if (p.life <= 0f) { it.remove(); continue }
            paint.color = Color.argb((p.life.coerceIn(0f, 1f) * 255).toInt(), Color.red(p.color), Color.green(p.color), Color.blue(p.color))
            c.drawCircle(p.x, p.y, p.size, paint) }
    }
}

/** Glowing countdown ring with a rotating dashed halo. */
class RingView(c: Context) : View(c) {
    var calm = false
    var progress = 1f
        set(v) { field = v; invalidate() }
    private val d = resources.displayMetrics.density
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val anim = ValueAnimator.ofFloat(0f, 1f).apply { duration = 1000; repeatCount = ValueAnimator.INFINITE; interpolator = LinearInterpolator(); addUpdateListener { invalidate() } }
    override fun onAttachedToWindow() { super.onAttachedToWindow(); anim.start() }
    override fun onDetachedFromWindow() { anim.cancel(); super.onDetachedFromWindow() }
    fun animateTo(v: Float, ms: Long) { ObjectAnimator.ofFloat(this, "progress", progress, v).apply { duration = ms; interpolator = LinearInterpolator() }.start() }

    override fun onDraw(c: Canvas) {
        val t = SystemClock.uptimeMillis() / 1000f
        val cx = width / 2f; val cy = height / 2f; val r = min(width, height) / 2f - 24 * d
        p.shader = null; p.pathEffect = DashPathEffect(floatArrayOf(2 * d, 10 * d), t * (if (calm) 12 else 30) * d); p.strokeWidth = 2 * d; p.color = 0x666FCF97
        c.drawCircle(cx, cy, r + 14 * d, p); p.pathEffect = null
        p.strokeWidth = 10 * d; p.color = 0x22FFFFFF; c.drawCircle(cx, cy, r, p)
        val rect = RectF(cx - r, cy - r, cx + r, cy + r); val sweep = 360f * progress.coerceIn(0f, 1f)
        p.strokeWidth = 20 * d; p.color = 0x1F6FCF97; c.drawArc(rect, -90f, sweep, false, p)
        p.strokeWidth = 15 * d; p.color = 0x336FCF97; c.drawArc(rect, -90f, sweep, false, p)
        p.strokeWidth = 10 * d; p.color = 0xFF6FCF97.toInt(); c.drawArc(rect, -90f, sweep, false, p)
        if (progress > 0.001f) {
            val a = Math.toRadians((-90f + sweep).toDouble()); val hx = cx + r * cos(a).toFloat(); val hy = cy + r * sin(a).toFloat()
            val hr = 7 * d * (1f + (if (calm) 0.06f else 0.18f) * sin(t * 4f))
            p.style = Paint.Style.FILL; p.color = 0x55A8E6C1; c.drawCircle(hx, hy, hr * 2.2f, p)
            p.color = 0xFFE8FFF0.toInt(); c.drawCircle(hx, hy, hr, p); p.style = Paint.Style.STROKE
        }
    }
}

/** Seven animated bars: prayers completed per day. */
class WeekChart(c: Context, private val data: List<Pair<String, Int>>, private val maxV: Int) : View(c) {
    private val d = resources.displayMetrics.density
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private var grow = 0f
    init { layoutParams = android.widget.LinearLayout.LayoutParams(-1, (150 * d).toInt())
        ValueAnimator.ofFloat(0f, 1f).apply { duration = 900; startDelay = 250; interpolator = android.view.animation.DecelerateInterpolator(); addUpdateListener { grow = it.animatedValue as Float; invalidate() } }.start() }
    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val chartH = height - 26 * d; val slot = w / data.size; val bw = slot * 0.46f
        p.textAlign = Paint.Align.CENTER; p.textSize = 11 * d
        data.forEachIndexed { i, (label, v) ->
            val cx = slot * i + slot / 2; val left = cx - bw / 2; val last = i == data.lastIndex
            p.color = 0x14000000; c.drawRoundRect(RectF(left, 0f, left + bw, chartH), bw / 2, bw / 2, p)
            val frac = (v.toFloat() / maxV).coerceIn(0f, 1f) * grow
            if (frac > 0f) { p.color = if (last) 0xFF4E9F6D.toInt() else 0xFF2F7D4F.toInt(); c.drawRoundRect(RectF(left, chartH * (1 - frac), left + bw, chartH), bw / 2, bw / 2, p) }
            p.color = if (last) C.TEXT else C.SUB; c.drawText(label, cx, height - 6 * d, p)
        }
    }
}
