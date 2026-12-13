package com.namazlock.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.view.View

/**
 * The picture on top of Home: the Green Dome (Madina) in the daytime, the Kaaba (Makkah) at night.
 * If you add a picture called hero_gumbad or hero_kaaba (png/webp/jpg) to app/src/main/res/drawable, that picture is shown instead of this drawing.
 */
class LandmarkView(c: Context, private val kind: String) : View(c) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val pic: Drawable? = run {
        val id = resources.getIdentifier(if (kind == "kaaba") "hero_kaaba" else "hero_gumbad", "drawable", c.packageName)
        if (id != 0) androidx.core.content.ContextCompat.getDrawable(c, id) else null
    }

    override fun onDraw(cv: Canvas) {
        val d = pic
        if (d != null) { drawPhoto(cv, d); return }
        val s = minOf(width, height) / 100f
        cv.save(); cv.translate((width - 100 * s) / 2f, height - 100 * s); cv.scale(s, s)
        if (kind == "kaaba") kaaba(cv) else dome(cv)
        cv.restore()
    }


    private val mask = Paint(Paint.ANTI_ALIAS_FLAG).apply { xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.DST_IN) }

    /** Photo, centre-cropped, with soft faded edges so its sky melts into the Home background. */
    private fun drawPhoto(cv: Canvas, d: Drawable) {
        val w = width.toFloat(); val h = height.toFloat()
        val iw = d.intrinsicWidth.coerceAtLeast(1).toFloat(); val ih = d.intrinsicHeight.coerceAtLeast(1).toFloat()
        val sc = maxOf(w / iw, h / ih)
        val layer = cv.saveLayer(0f, 0f, w, h, null)
        cv.save(); cv.translate((w - iw * sc) / 2f, (h - ih * sc) / 2f); cv.scale(sc, sc)
        d.setBounds(0, 0, iw.toInt(), ih.toInt()); d.draw(cv); cv.restore()
        val r = maxOf(w, h) * 0.56f
        mask.shader = RadialGradient(w / 2f, h * 0.55f, r, intArrayOf(0xFF000000.toInt(), 0xFF000000.toInt(), 0x00000000), floatArrayOf(0f, 0.6f, 1f), Shader.TileMode.CLAMP)
        cv.drawRect(0f, 0f, w, h, mask)
        cv.restoreToCount(layer)
    }

    private fun poly(cv: Canvas, color: Int, vararg pts: Float) {
        val path = Path(); path.moveTo(pts[0], pts[1])
        var i = 2; while (i < pts.size) { path.lineTo(pts[i], pts[i + 1]); i += 2 }
        path.close(); p.style = Paint.Style.FILL; p.shader = null; p.color = color; cv.drawPath(path, p)
    }

    private fun kaaba(cv: Canvas) {
        p.style = Paint.Style.FILL; p.shader = null; p.color = 0x22000000; cv.drawOval(RectF(2f, 89f, 98f, 100f), p)
        poly(cv, 0xFF2A2A30.toInt(), 8f, 24f, 58f, 20f, 58f, 92f, 8f, 92f)          // front
        poly(cv, 0xFF15151A.toInt(), 58f, 20f, 90f, 28f, 90f, 86f, 58f, 92f)         // side
        poly(cv, 0xFF3A3A42.toInt(), 8f, 24f, 58f, 20f, 90f, 28f, 40f, 33f)          // roof edge
        poly(cv, 0xFFE2B857.toInt(), 8f, 40f, 58f, 36f, 58f, 45f, 8f, 49f)           // gold belt, front
        poly(cv, 0xFFB98A2F.toInt(), 58f, 36f, 90f, 43f, 90f, 52f, 58f, 45f)         // gold belt, side
        p.color = 0x88E2B857.toInt(); cv.drawRect(14f, 55f, 52f, 57f, p); cv.drawRect(14f, 60f, 30f, 62f, p)
        poly(cv, 0xFFE2B857.toInt(), 36f, 62f, 49f, 61f, 49f, 92f, 36f, 92f)          // door
        poly(cv, 0xFF8A6420.toInt(), 39f, 66f, 46f, 65.5f, 46f, 92f, 39f, 92f)
    }

    private fun dome(cv: Canvas) {
        p.style = Paint.Style.FILL; p.shader = null; p.color = 0x22000000; cv.drawOval(RectF(2f, 90f, 98f, 100f), p)
        val stone = 0xFFEADFC4.toInt(); val shade = 0xFFC9B98F.toInt()
        // minarets
        for (x in floatArrayOf(4f, 89f)) {
            p.color = stone; cv.drawRect(x, 36f, x + 7f, 95f, p)
            p.color = shade; cv.drawRect(x - 1f, 52f, x + 8f, 54f, p); cv.drawRect(x - 1f, 74f, x + 8f, 76f, p)
            poly(cv, 0xFF2E8B5B.toInt(), x - 1f, 36f, x + 3.5f, 22f, x + 8f, 36f)
            p.color = 0xFFE2B857.toInt(); cv.drawCircle(x + 3.5f, 20.5f, 1.8f, p)
        }
        // hall
        p.color = stone; cv.drawRect(14f, 62f, 86f, 95f, p)
        p.color = shade; cv.drawRect(14f, 90f, 86f, 95f, p); cv.drawRect(14f, 62f, 86f, 64f, p)
        p.color = 0xFF9C8B63.toInt()
        for (x in floatArrayOf(21f, 37f, 53f, 69f)) cv.drawRoundRect(RectF(x, 70f, x + 9f, 88f), 4.5f, 4.5f, p)
        // green dome
        p.color = stone; cv.drawRect(29f, 56f, 71f, 63f, p)
        val path = Path(); path.moveTo(26f, 58f); path.lineTo(26f, 52f); path.arcTo(RectF(26f, 28f, 74f, 76f), 180f, 180f); path.lineTo(74f, 58f); path.close()
        p.shader = RadialGradient(44f, 38f, 34f, intArrayOf(0xFF63C795.toInt(), 0xFF2E8B5B.toInt(), 0xFF1D6A43.toInt()), null, Shader.TileMode.CLAMP)
        cv.drawPath(path, p); p.shader = null
        p.color = 0x33FFFFFF; cv.drawOval(RectF(33f, 33f, 49f, 46f), p)
        // finial
        p.color = 0xFFE2B857.toInt(); p.style = Paint.Style.STROKE; p.strokeWidth = 2f; cv.drawLine(50f, 29f, 50f, 15f, p)
        p.style = Paint.Style.FILL; cv.drawCircle(50f, 13f, 3f, p)
    }
}
