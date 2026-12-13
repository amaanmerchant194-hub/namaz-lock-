package com.namazlock.app

import android.content.Context
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.*
import kotlin.math.cos
import kotlin.math.sin

object C {
    // Light theme: soft grey page, white cards, deep green accent, dark navy text
    const val BG = 0xFFF4F5F3.toInt(); const val BG2 = 0xFFECEEEA.toInt()
    const val CARD = 0xFFFFFFFF.toInt(); const val CARD2 = 0xFFFFFFFF.toInt()
    const val ACCENT = 0xFF2F7D4F.toInt(); const val ACCENT2 = 0xFF4E9F6D.toInt(); const val SOFT = 0xFFE3EEE5.toInt()
    const val TEXT = 0xFF1B2A41.toInt(); const val SUB = 0xFF8A9099.toInt()
    const val RED = 0xFFB5483F.toInt(); const val GREEN = 0xFF2F9E62.toInt()
    const val ON = 0xFFFFFFFF.toInt()            // text on a green button
    const val LTEXT = 0xFFF3EEE0.toInt(); const val LSUB = 0xFFB8C4CC.toInt()   // light text over the dark lock-screen sky
}

fun Context.dp(n: Int) = (n * resources.displayMetrics.density).toInt()
fun round(color: Int, r: Int) = GradientDrawable().apply { setColor(color); cornerRadius = r.toFloat() }

/** Hand-drawn icon set (24x24 grid). No emoji anywhere. */
class IconView(c: Context, private val kind: String, startColor: Int = C.ACCENT) : View(c) {
    var color: Int = startColor
        set(v) { field = v; invalidate() }
    private val f = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val l = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 1.9f; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private fun poly(c: Canvas, vararg p: Float) { val path = Path(); path.moveTo(p[0], p[1]); for (i in 2 until p.size step 2) path.lineTo(p[i], p[i + 1]); path.close(); c.drawPath(path, f) }

    override fun onDraw(c: Canvas) {
        val s = minOf(width, height) / 24f; c.scale(s, s)
        f.color = color; l.color = color
        when (kind) {
            "mosque" -> {
                val d = Path(); d.moveTo(7f, 13f); d.arcTo(RectF(7f, 8f, 17f, 18f), 180f, 180f); d.close(); c.drawPath(d, f)
                c.drawRect(5f, 13f, 19f, 21f, f); c.drawRect(2f, 10f, 4.5f, 21f, f); c.drawRect(19.5f, 10f, 22f, 21f, f)
                poly(c, 2f, 10f, 3.25f, 6.5f, 4.5f, 10f); poly(c, 19.5f, 10f, 20.75f, 6.5f, 22f, 10f); c.drawLine(12f, 4f, 12f, 8f, l)
            }
            "star" -> { val p = Path(); for (i in 0 until 10) { val r = if (i % 2 == 0) 10.5f else 4.6f; val a = Math.PI / 5 * i - Math.PI / 2
                val x = (12 + r * cos(a)).toFloat(); val y = (12.5 + r * sin(a)).toFloat(); if (i == 0) p.moveTo(x, y) else p.lineTo(x, y) }; p.close(); c.drawPath(p, f) }
            "moon" -> { val a = Path().apply { addCircle(12f, 12f, 9f, Path.Direction.CW) }; val b = Path().apply { addCircle(16.5f, 9f, 7.5f, Path.Direction.CW) }
                a.op(b, Path.Op.DIFFERENCE); c.drawPath(a, f) }
            "lantern" -> { c.drawLine(12f, 1.5f, 12f, 5f, l); c.drawRect(9f, 4.5f, 15f, 6.5f, f); c.drawRoundRect(RectF(6.5f, 6.5f, 17.5f, 19f), 3f, 3f, f); c.drawRect(9f, 19f, 15f, 21.5f, f) }
            "shield" -> { val p = Path(); p.moveTo(12f, 2.5f); p.lineTo(20f, 5.5f); p.lineTo(20f, 11.5f); p.quadTo(20f, 18f, 12f, 21.5f); p.quadTo(4f, 18f, 4f, 11.5f); p.lineTo(4f, 5.5f); p.close(); c.drawPath(p, f) }
            "crown" -> poly(c, 3f, 19f, 3f, 7f, 8f, 12f, 12f, 5f, 16f, 12f, 21f, 7f, 21f, 19f)
            "seed" -> { c.drawLine(12f, 21f, 12f, 11f, l)
                val a = Path(); a.moveTo(12f, 13f); a.quadTo(4f, 13f, 4f, 5f); a.quadTo(12f, 5f, 12f, 13f); c.drawPath(a, f)
                val b = Path(); b.moveTo(12f, 15f); b.quadTo(20f, 15f, 20f, 8f); b.quadTo(12f, 8f, 12f, 15f); c.drawPath(b, f) }
            "flame" -> { val p = Path(); p.moveTo(12f, 2f); p.cubicTo(14f, 7f, 19f, 9f, 19f, 15f); p.cubicTo(19f, 19f, 16f, 22f, 12f, 22f); p.cubicTo(8f, 22f, 5f, 19f, 5f, 15f)
                p.cubicTo(5f, 12f, 7f, 10f, 8f, 8f); p.cubicTo(9.5f, 10f, 10.5f, 10.5f, 11f, 10f); p.cubicTo(10.5f, 7f, 11f, 4f, 12f, 2f); p.close(); c.drawPath(p, f) }
            "check" -> { c.drawCircle(12f, 12f, 10f, f); l.color = C.ON; l.strokeWidth = 2.4f; val p = Path(); p.moveTo(7f, 12.5f); p.lineTo(10.5f, 16f); p.lineTo(17f, 8.5f); c.drawPath(p, l) }
            "empty" -> { l.strokeWidth = 1.6f; c.drawCircle(12f, 12f, 9f, l) }
            "lock" -> { c.drawRoundRect(RectF(5f, 11f, 19f, 21f), 2.5f, 2.5f, f); val p = Path(); p.moveTo(8f, 11f); p.lineTo(8f, 8f); p.quadTo(8f, 3f, 12f, 3f); p.quadTo(16f, 3f, 16f, 8f); p.lineTo(16f, 11f); c.drawPath(p, l) }
            "sunrise" -> { val d = Path(); d.moveTo(6f, 16f); d.arcTo(RectF(6f, 10f, 18f, 22f), 180f, 180f); d.close(); c.drawPath(d, f)
                c.drawLine(12f, 3f, 12f, 6.5f, l); c.drawLine(4f, 7.5f, 6.5f, 10f, l); c.drawLine(20f, 7.5f, 17.5f, 10f, l); c.drawLine(2f, 18.5f, 22f, 18.5f, l) }
            "rocket" -> { val p = Path(); p.moveTo(12f, 2f); p.cubicTo(17f, 6f, 17f, 13f, 15f, 18f); p.lineTo(9f, 18f); p.cubicTo(7f, 13f, 7f, 6f, 12f, 2f); p.close(); c.drawPath(p, f)
                poly(c, 9f, 13f, 4.5f, 19f, 9f, 18f); poly(c, 15f, 13f, 19.5f, 19f, 15f, 18f); poly(c, 10.5f, 19f, 13.5f, 19f, 12f, 23f)
                f.color = C.ON; c.drawCircle(12f, 9f, 2f, f) }
            "trophy" -> { val p = Path(); p.moveTo(7f, 3f); p.lineTo(17f, 3f); p.lineTo(17f, 9f); p.quadTo(17f, 14f, 12f, 14f); p.quadTo(7f, 14f, 7f, 9f); p.close(); c.drawPath(p, f)
                val a = Path(); a.moveTo(7f, 5f); a.quadTo(2.5f, 5f, 4f, 8.5f); a.quadTo(5f, 10.5f, 7.5f, 11f); c.drawPath(a, l)
                val b = Path(); b.moveTo(17f, 5f); b.quadTo(21.5f, 5f, 20f, 8.5f); b.quadTo(19f, 10.5f, 16.5f, 11f); c.drawPath(b, l)
                c.drawRect(11f, 14f, 13f, 18f, f); c.drawRoundRect(RectF(7.5f, 18f, 16.5f, 21f), 1f, 1f, f) }
            "rainbow" -> { l.strokeWidth = 2.2f; for (i in 0..2) c.drawArc(RectF(2f + i * 3.2f, 6f + i * 3.2f, 22f - i * 3.2f, 26f - i * 3.2f), 180f, 180f, false, l) }
            "beads" -> { for (k in 0..6) { val a = Math.toRadians(25.0 + k * 21.7); c.drawCircle((12 + 10 * cos(a)).toFloat(), (4 + 10 * sin(a)).toFloat(), 2f, f) }
                c.drawLine(12f, 15f, 12f, 19f, l); c.drawCircle(12f, 20.5f, 1.8f, f) }
            "bulb" -> { c.drawCircle(12f, 9.5f, 6.5f, f); c.drawRoundRect(RectF(9.5f, 16f, 14.5f, 19f), 1f, 1f, f); c.drawRoundRect(RectF(10.5f, 20f, 13.5f, 21.8f), 1f, 1f, f) }
            "camera" -> { c.drawRect(8f, 4f, 16f, 8f, f); c.drawRoundRect(RectF(2f, 7f, 22f, 20f), 3f, 3f, f); f.color = C.ON; c.drawCircle(12f, 13.5f, 4.2f, f); f.color = color; c.drawCircle(12f, 13.5f, 2.2f, f) }
            "pin" -> { c.drawCircle(12f, 9f, 7f, f); poly(c, 6.2f, 12.5f, 17.8f, 12.5f, 12f, 22f); f.color = C.ON; c.drawCircle(12f, 9f, 2.8f, f) }
            "home" -> { poly(c, 2f, 12f, 12f, 3f, 22f, 12f); c.drawRect(5f, 11f, 19f, 21f, f); f.color = C.ON; c.drawRect(10f, 14.5f, 14f, 21f, f) }
            "clock" -> { l.strokeWidth = 2f; c.drawCircle(12f, 12f, 9.5f, l); c.drawLine(12f, 12f, 12f, 6.5f, l); c.drawLine(12f, 12f, 16f, 14f, l) }
            "gear" -> { for (k in 0..7) { c.save(); c.rotate(k * 45f, 12f, 12f); c.drawRoundRect(RectF(10f, 1.5f, 14f, 6f), 1f, 1f, f); c.restore() }
                c.drawCircle(12f, 12f, 7.5f, f); f.color = C.ON; c.drawCircle(12f, 12f, 3f, f) }
            "sun" -> { c.drawCircle(12f, 12f, 5f, f); for (k in 0..7) { c.save(); c.rotate(k * 45f, 12f, 12f); c.drawLine(12f, 2.5f, 12f, 5f, l); c.restore() } }
            "chevron" -> { val p = Path(); p.moveTo(15f, 5f); p.lineTo(8f, 12f); p.lineTo(15f, 19f); c.drawPath(p, l) }
            "book" -> { c.drawRoundRect(RectF(3f, 4f, 21f, 21f), 2f, 2f, f); f.color = C.ON; c.drawRect(11.4f, 4f, 12.6f, 21f, f); f.color = color; l.strokeWidth = 1.6f; c.drawLine(12f, 4f, 12f, 21f, l) }
            "bookmark" -> poly(c, 6f, 3f, 18f, 3f, 18f, 21f, 12f, 16f, 6f, 21f)
            "play" -> poly(c, 7f, 4f, 20f, 12f, 7f, 20f)
            "pause" -> { c.drawRoundRect(RectF(6f, 4f, 10.5f, 20f), 1.5f, 1.5f, f); c.drawRoundRect(RectF(13.5f, 4f, 18f, 20f), 1.5f, 1.5f, f) }
            "speaker" -> { poly(c, 3f, 9f, 8f, 9f, 13f, 4f, 13f, 20f, 8f, 15f, 3f, 15f); l.strokeWidth = 1.8f; c.drawArc(RectF(10f, 7f, 18f, 17f), -60f, 120f, false, l); c.drawArc(RectF(12f, 3.5f, 22f, 20.5f), -55f, 110f, false, l) }
            "bell" -> { val p = Path(); p.moveTo(5f, 17f); p.quadTo(7f, 15f, 7f, 10f); p.quadTo(7f, 4.5f, 12f, 4.5f); p.quadTo(17f, 4.5f, 17f, 10f); p.quadTo(17f, 15f, 19f, 17f); p.close(); c.drawPath(p, f); c.drawCircle(12f, 19.5f, 2f, f) }
            "user" -> { c.drawCircle(12f, 8f, 4.5f, f); val a = Path(); a.moveTo(3.5f, 21f); a.quadTo(3.5f, 13f, 12f, 13f); a.quadTo(20.5f, 13f, 20.5f, 21f); a.close(); c.drawPath(a, f) }
            "warn" -> { poly(c, 12f, 2.5f, 22.5f, 20.5f, 1.5f, 20.5f); f.color = C.ON; c.drawRect(11f, 8.5f, 13f, 14.5f, f); c.drawCircle(12f, 17.3f, 1.2f, f) }
            "search" -> { l.strokeWidth = 2.2f; c.drawCircle(10f, 10f, 6.5f, l); c.drawLine(15f, 15f, 21f, 21f, l) }
            "heart" -> { val p = Path(); p.moveTo(12f, 21f); p.cubicTo(2f, 13f, 3f, 5f, 8f, 5f); p.cubicTo(10f, 5f, 11.5f, 6.5f, 12f, 8f); p.cubicTo(12.5f, 6.5f, 14f, 5f, 16f, 5f); p.cubicTo(21f, 5f, 22f, 13f, 12f, 21f); p.close(); c.drawPath(p, f) }
            "share" -> { c.drawCircle(18f, 5f, 3f, f); c.drawCircle(6f, 12f, 3f, f); c.drawCircle(18f, 19f, 3f, f); l.strokeWidth = 1.7f; c.drawLine(8.6f, 10.6f, 15.4f, 6.4f, l); c.drawLine(8.6f, 13.4f, 15.4f, 17.6f, l) }
            "refresh" -> { l.strokeWidth = 2.1f; c.drawArc(RectF(4f, 4f, 20f, 20f), -40f, 280f, false, l); poly(c, 17f, 2f, 21.5f, 8.5f, 14f, 8f) }
            "calendar" -> { l.strokeWidth = 2f; c.drawRoundRect(RectF(3f, 5f, 21f, 21f), 3.5f, 3.5f, l); c.drawLine(3f, 10f, 21f, 10f, l); c.drawLine(8f, 3f, 8f, 7f, l); c.drawLine(16f, 3f, 16f, 7f, l); c.drawCircle(12f, 15.5f, 2.2f, f) }
            "pencil" -> { l.strokeWidth = 2f; c.drawLine(4f, 20f, 5f, 16f, l); c.drawLine(5f, 16f, 16f, 5f, l); c.drawLine(16f, 5f, 19f, 8f, l); c.drawLine(19f, 8f, 8f, 19f, l); c.drawLine(8f, 19f, 4f, 20f, l) }
            "plus" -> { l.strokeWidth = 2.4f; c.drawLine(12f, 5f, 12f, 19f, l); c.drawLine(5f, 12f, 19f, 12f, l) }
            "font" -> { l.strokeWidth = 2.4f; c.drawLine(5f, 20f, 11f, 4f, l); c.drawLine(11f, 4f, 17f, 20f, l); c.drawLine(7.5f, 14f, 14.5f, 14f, l) }
            "compass" -> { l.strokeWidth = 1.8f; c.drawCircle(12f, 12f, 9.5f, l); poly(c, 12f, 4.5f, 15f, 12f, 9f, 12f); f.alpha = 110; poly(c, 12f, 19.5f, 15f, 12f, 9f, 12f); f.alpha = 255 }
            "family" -> { c.drawCircle(8f, 7.5f, 3.2f, f); c.drawCircle(16.5f, 9f, 2.6f, f)
                val a = Path(); a.moveTo(2f, 20f); a.quadTo(2f, 12.5f, 8f, 12.5f); a.quadTo(14f, 12.5f, 14f, 20f); a.close(); c.drawPath(a, f)
                val b = Path(); b.moveTo(14.5f, 20f); b.quadTo(14.5f, 13.5f, 16.5f, 13.5f); b.quadTo(22f, 13.5f, 22f, 20f); b.close(); c.drawPath(b, f) }
        }
    }
}

fun Context.icon(kind: String, size: Int, color: Int = C.ACCENT) = IconView(this, kind, color).apply { layoutParams = LinearLayout.LayoutParams(dp(size), dp(size)) }

fun Context.text(t: String, size: Float, color: Int = C.TEXT, bold: Boolean = false) = TextView(this).apply {
    text = t; textSize = size; setTextColor(color); typeface = if (bold) Fonts.bold() else Fonts.regular()
}

fun Context.iconText(kind: String, t: String, iconDp: Int = 20, color: Int = C.ACCENT, size: Float = 16f, textColor: Int = C.TEXT) = LinearLayout(this).apply {
    gravity = Gravity.CENTER_VERTICAL; setPadding(0, dp(4), 0, dp(4))
    addView(icon(kind, iconDp, color)); addView(text(t, size, textColor).apply { setPadding(dp(10), 0, 0, 0) })
}

fun Context.label(kind: String, t: String) = LinearLayout(this).apply {
    gravity = Gravity.CENTER_VERTICAL; setPadding(0, 0, 0, dp(10))
    addView(icon(kind, 18, C.ACCENT)); addView(text(t.lowercase().replaceFirstChar { it.uppercase() }, 15f, C.TEXT, true).apply { setPadding(dp(8), 0, 0, 0) })
}

fun cardBg(ctx: Context, hi: Boolean = false) = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(if (hi) 0xFFF1F7F2.toInt() else C.CARD, if (hi) 0xFFE7F1EA.toInt() else C.CARD2)).apply {
    cornerRadius = ctx.dp(if (hi) 28 else 24).toFloat(); setStroke(ctx.dp(1), if (hi) 0x332F7D4F else 0x12000000)
}

fun Context.card(vararg v: View) = LinearLayout(this).apply {
    orientation = LinearLayout.VERTICAL; setPadding(dp(18), dp(16), dp(18), dp(16)); background = cardBg(context)
    layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(14) }
    v.forEach { addView(it) }
}

fun Context.heroCard(vararg v: View) = LinearLayout(this).apply {
    orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(18), dp(20), dp(18)); background = cardBg(context, true)
    layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(14) }
    v.forEach { addView(it) }
}

/** Small rounded pill: "12 day streak", "Prayed" etc. */
fun Context.chip(t: String, color: Int = C.ACCENT, iconKind: String? = null) = LinearLayout(this).apply {
    gravity = Gravity.CENTER_VERTICAL; setPadding(dp(10), dp(5), dp(12), dp(5)); background = round((color and 0x00FFFFFF) or 0x2A000000, dp(14))
    layoutParams = LinearLayout.LayoutParams(-2, -2).apply { marginEnd = dp(6) }
    if (iconKind != null) addView(icon(iconKind, 14, color))
    addView(text(t, 12f, color, true).apply { setPadding(if (iconKind != null) dp(5) else 0, 0, 0, 0) })
}

fun Context.button(label: String, filled: Boolean = true, onClick: () -> Unit) = Button(this).apply {
    text = label; isAllCaps = false; textSize = 16f; stateListAnimator = null; typeface = Fonts.bold()
    setTextColor(if (filled) C.ON else C.ACCENT)
    background = if (filled) GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(C.ACCENT2, C.ACCENT)).apply { cornerRadius = dp(16).toFloat() }
        else GradientDrawable().apply { setColor(0x0F2F7D4F); setStroke(dp(2), C.ACCENT); cornerRadius = dp(16).toFloat() }
    layoutParams = LinearLayout.LayoutParams(-1, dp(52)).apply { bottomMargin = dp(10) }
    setOnClickListener { Sfx.play("tap"); Sfx.buzz(15); onClick() }
    setOnTouchListener { v, e -> when (e.action) {
        android.view.MotionEvent.ACTION_DOWN -> v.animate().scaleX(0.95f).scaleY(0.95f).setDuration(90).start()
        android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL -> v.animate().scaleX(1f).scaleY(1f).setDuration(160).start() }; false }
}

fun Context.input(hintText: String, initial: String = "") = EditText(this).apply {
    hint = hintText; setText(initial); setTextColor(C.TEXT); setHintTextColor(C.SUB); textSize = 16f; typeface = Fonts.regular()
    setPadding(dp(16), dp(12), dp(16), dp(12)); background = GradientDrawable().apply { setColor(0xFFFFFFFF.toInt()); cornerRadius = dp(14).toFloat(); setStroke(dp(1), 0x26000000) }
    layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) }
}

fun Context.section(t: String) = text(t.replaceFirstChar { it.uppercase() }, 15f, C.TEXT, true).apply { setPadding(dp(4), dp(12), 0, dp(8)) }

fun Context.divider() = View(this).apply { setBackgroundColor(0x14000000); layoutParams = LinearLayout.LayoutParams(-1, 1).apply { topMargin = dp(4); bottomMargin = dp(4) } }

fun Context.progress(frac: Float, color: Int = C.ACCENT, h: Int = 8) = View(this).let { v ->
    val track = FrameLayout(this).apply { background = round(0x14000000, dp(h)); layoutParams = LinearLayout.LayoutParams(-1, dp(h)).apply { topMargin = dp(8); bottomMargin = dp(6) } }
    val fill = View(this).apply { background = round(color, dp(h)); layoutParams = FrameLayout.LayoutParams(0, -1) }
    track.addView(fill)
    track.post { val w = (track.width * frac.coerceIn(0f, 1f)).toInt(); android.animation.ValueAnimator.ofInt(0, w).setDuration(900).apply { addUpdateListener { fill.layoutParams = fill.layoutParams.also { lp -> lp.width = it.animatedValue as Int }; fill.requestLayout() } }.start() }
    track
}

fun Context.toggle(label: String, sub: String? = null, checked: Boolean, onChange: (Boolean) -> Unit) = LinearLayout(this).apply {
    gravity = Gravity.CENTER_VERTICAL; setPadding(0, dp(8), 0, dp(8))
    addView(LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
        addView(text(label, 16f)); if (sub != null) addView(text(sub, 12f, C.SUB)) })
    addView(Switch(context).apply {
        isChecked = checked
        val states = arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf())
        thumbTintList = android.content.res.ColorStateList(states, intArrayOf(C.ACCENT, 0xFFBBBBBB.toInt()))
        trackTintList = android.content.res.ColorStateList(states, intArrayOf(0x662F7D4F, 0x33000000))
        setOnCheckedChangeListener { _, on -> Sfx.play("tap"); Sfx.buzz(10); onChange(on) } })
}

fun Context.stepper(label: String, value: Int, min: Int, max: Int, step: Int, unit: String, onChange: (Int) -> Unit): View {
    var v = value
    val num = text("$v $unit", 16f, C.ACCENT, true).apply { gravity = Gravity.CENTER; minWidth = dp(76) }
    fun btn(sym: String, dir: Int) = text(sym, 20f, C.ON, true).apply {
        gravity = Gravity.CENTER; background = round(C.ACCENT, dp(18)); layoutParams = LinearLayout.LayoutParams(dp(36), dp(36))
        setOnClickListener { Sfx.play("tap"); v = (v + dir * step).coerceIn(min, max); num.text = "$v $unit"; onChange(v) } }
    return LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; setPadding(0, dp(8), 0, dp(8))
        addView(text(label, 16f).apply { layoutParams = LinearLayout.LayoutParams(0, -2, 1f) }); addView(btn("-", -1)); addView(num); addView(btn("+", 1)) }
}

fun Context.settingRow(iconKind: String, title: String, value: String? = null, onClick: () -> Unit) = LinearLayout(this).apply {
    gravity = Gravity.CENTER_VERTICAL; setPadding(0, dp(10), 0, dp(10))
    addView(icon(iconKind, 22, C.ACCENT))
    addView(LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(14), 0, 0, 0); layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
        addView(text(title, 16f)); if (value != null) addView(text(value, 12f, C.SUB)) })
    addView(icon("chevron", 16, C.SUB).apply { rotation = 180f })
    setOnClickListener { Sfx.play("tap"); onClick() }
}

fun Context.statCard(iconKind: String, value: String, caption: String) = LinearLayout(this).apply {
    orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL; setPadding(dp(10), dp(16), dp(10), dp(16)); background = cardBg(context)
    layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(4); marginEnd = dp(4); bottomMargin = dp(14) }
    addView(icon(iconKind, 26)); addView(text(value, 24f, C.TEXT, true).apply { setPadding(0, dp(6), 0, 0) }); addView(text(caption, 12f, C.SUB))
}

/** Soft green gradient with a faint eight-point-star pattern, drawn behind every page. */
/** Calm page background: a soft vertical glow, no busy pattern. The sky on Home is the one bold thing. */
class PatternBg(c: Context) : View(c) {
    private var shader: Shader? = null
    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) { shader = LinearGradient(0f, 0f, 0f, h.toFloat(), intArrayOf(0xFFF8F8F6.toInt(), C.BG, C.BG2), floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP) }
    override fun onDraw(c: Canvas) { val f = Paint().apply { shader = this@PatternBg.shader }; c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), f) }
}

fun Context.statRow(items: List<Triple<String, String, String>>) = LinearLayout(this).apply {
    items.forEach { addView(statCard(it.first, it.second, it.third)) }
}

fun Context.avatar(name: String, size: Int = 44) = TextView(this).apply {
    text = (name.trim().firstOrNull() ?: '?').uppercaseChar().toString(); textSize = size * 0.4f; setTextColor(C.ON); typeface = Fonts.bold(); gravity = Gravity.CENTER
    background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(C.ACCENT2, C.ACCENT)).apply { shape = GradientDrawable.OVAL }
    layoutParams = LinearLayout.LayoutParams(dp(size), dp(size))
}
