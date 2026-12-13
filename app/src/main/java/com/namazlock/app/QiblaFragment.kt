package com.namazlock.app

import android.content.Context
import android.graphics.*
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.fragment.app.Fragment
import kotlin.math.*

/**
 * Qibla compass: points to the Kaaba.
 * Works with the phone flat or held upright, corrects for magnetic declination,
 * falls back to accelerometer + magnetometer if the phone has no rotation sensor,
 * and asks you to calibrate when the compass is not accurate.
 */
class QiblaFragment : Fragment(), SensorEventListener {
    private lateinit var dial: Dial
    private lateinit var info: TextView
    private lateinit var status: TextView
    private lateinit var warn: TextView
    private lateinit var findBtn: View
    private var bearing = 0.0            // true-north bearing from you to the Kaaba
    private var declination = 0f         // magnetic north -> true north
    private var smooth = 0f
    private var first = true
    private var buzzed = false
    private var sm: SensorManager? = null
    private var viaRotation = true
    private val grav = FloatArray(3)
    private val geo = FloatArray(3)
    private var haveGrav = false
    private var haveGeo = false

    private class Dial(c: Context) : View(c) {
        var azimuth = 0f; var bearing = 0f; var aligned = false; var hasQibla = false
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        override fun onDraw(cv: Canvas) {
            val d = resources.displayMetrics.density; val cx = width / 2f; val cy = height / 2f; val r = min(width, height) / 2f - 20 * d
            p.style = Paint.Style.FILL; p.color = 0x0D000000; cv.drawCircle(cx, cy, r, p)
            p.style = Paint.Style.STROKE; p.strokeWidth = 3 * d; p.color = if (aligned) C.GREEN else 0x662F7D4F; cv.drawCircle(cx, cy, r, p)
            cv.save(); cv.rotate(-azimuth, cx, cy)
            p.strokeWidth = 1.5f * d
            for (k in 0 until 72) { cv.save(); cv.rotate(k * 5f, cx, cy); p.color = if (k % 18 == 0) C.ACCENT else 0x44000000; cv.drawLine(cx, cy - r, cx, cy - r + (if (k % 6 == 0) 14 else 7) * d, p); cv.restore() }
            p.style = Paint.Style.FILL; p.textAlign = Paint.Align.CENTER; p.textSize = 16 * d; p.typeface = Fonts.bold()
            val lbl = listOf("N" to 0f, "E" to 90f, "S" to 180f, "W" to 270f)
            for ((t, a) in lbl) { cv.save(); cv.rotate(a, cx, cy); p.color = if (t == "N") C.RED else C.TEXT; cv.drawText(t, cx, cy - r + 36 * d, p); cv.restore() }
            if (hasQibla) {
                // Kaaba marker at the Qibla bearing
                cv.save(); cv.rotate(bearing, cx, cy)
                p.style = Paint.Style.FILL; p.color = C.ACCENT; val path = Path(); path.moveTo(cx, cy - r + 50 * d); path.lineTo(cx - 14 * d, cy - r + 82 * d); path.lineTo(cx + 14 * d, cy - r + 82 * d); path.close(); cv.drawPath(path, p)
                p.color = 0xFF111111.toInt(); cv.drawRoundRect(RectF(cx - 18 * d, cy - r + 8 * d, cx + 18 * d, cy - r + 44 * d), 5 * d, 5 * d, p)
                p.color = 0xFFE2B857.toInt(); cv.drawRect(cx - 18 * d, cy - r + 18 * d, cx + 18 * d, cy - r + 23 * d, p)
                p.strokeWidth = 2.5f * d; p.style = Paint.Style.STROKE; p.color = 0x882F7D4F.toInt(); cv.drawLine(cx, cy - r + 84 * d, cx, cy, p)
                cv.restore()
            }
            cv.restore()
            p.style = Paint.Style.FILL; p.color = if (aligned) C.GREEN else C.TEXT; cv.drawCircle(cx, cy, 7 * d, p)
            val tip = Path(); tip.moveTo(cx, cy - r - 4 * d); tip.lineTo(cx - 9 * d, cy - r - 22 * d); tip.lineTo(cx + 9 * d, cy - r - 22 * d); tip.close(); p.color = if (aligned) C.GREEN else C.TEXT; cv.drawPath(tip, p)
        }
    }

    override fun onCreateView(i: android.view.LayoutInflater, pa: ViewGroup?, b: Bundle?): View {
        val c = requireContext()
        dial = Dial(c)
        status = c.text("Hold the phone flat and turn until the Kaaba is at the top.", 14f, C.SUB).apply { gravity = Gravity.CENTER; setPadding(c.dp(20), c.dp(10), c.dp(20), 0) }
        warn = c.text("Compass is not accurate. Move the phone in a figure 8 a few times.", 13f, C.RED, true).apply { gravity = Gravity.CENTER; setPadding(c.dp(20), c.dp(8), c.dp(20), 0); visibility = View.GONE }
        info = c.text("", 13f, C.ACCENT, true).apply { gravity = Gravity.CENTER; setPadding(0, c.dp(14), 0, 0) }
        findBtn = c.button("Find my location") {
            Loc.refresh(c) { ok ->
                if (isAdded && view != null) {
                    if (ok) loadPosition() else status.text = "Could not get your location. Turn on Location (GPS), allow the permission and try again."
                }
            }
        }
        val col = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; setPadding(c.dp(20), c.dp(28), c.dp(20), c.dp(20))
            addView(c.iconText("chevron", "Back", 18, C.ACCENT, 14f, C.ACCENT).apply { setOnClickListener { requireActivity().onBackPressedDispatcher.onBackPressed() } })
            addView(c.text("Qibla", 30f, C.TEXT, true).apply { setPadding(0, c.dp(8), 0, 0) })
            addView(c.text("Direction of the Kaaba from where you are", 14f, C.SUB).apply { setPadding(0, c.dp(4), 0, c.dp(12)) })
            addView(dial, LinearLayout.LayoutParams(-1, c.dp(340))); addView(info); addView(status); addView(warn); addView(findBtn) }
        sm = c.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        loadPosition()
        val sv = ScrollView(c).apply { isVerticalScrollBarEnabled = false; addView(col) }
        return FrameLayout(c).apply { addView(PatternBg(c), FrameLayout.LayoutParams(-1, -1)); addView(sv, FrameLayout.LayoutParams(-1, -1)) }
    }

    /** Works out the Qibla bearing from the saved location. */
    private fun loadPosition() {
        if (!Store.hasLocation) {
            dial.hasQibla = false
            info.text = "Your location is not set yet"
            status.text = "Tap the button below so the compass knows where you are."
            findBtn.visibility = View.VISIBLE
            dial.invalidate(); return
        }
        findBtn.visibility = View.GONE
        val lat1 = Math.toRadians(Store.lat); val lon1 = Math.toRadians(Store.lon); val lat2 = Math.toRadians(21.4225); val lon2 = Math.toRadians(39.8262)
        val dl = lon2 - lon1
        bearing = (Math.toDegrees(atan2(sin(dl) * cos(lat2), cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dl))) + 360) % 360
        val dist = 6371 * 2 * asin(sqrt(sin((lat2 - lat1) / 2).pow(2) + cos(lat1) * cos(lat2) * sin(dl / 2).pow(2)))
        declination = try { GeomagneticField(Store.lat.toFloat(), Store.lon.toFloat(), 0f, System.currentTimeMillis()).declination } catch (e: Exception) { 0f }
        dial.bearing = bearing.toFloat(); dial.hasQibla = true
        info.text = "Qibla %.0f degrees from North  |  %,d km to the Kaaba".format(bearing, dist.toInt())
        status.text = "Hold the phone flat and turn until the Kaaba is at the top."
        dial.invalidate()
    }

    override fun onResume() {
        super.onResume()
        val m = sm ?: return
        first = true; haveGrav = false; haveGeo = false
        val rot = m.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        if (rot != null) {
            viaRotation = true
            m.registerListener(this, rot, SensorManager.SENSOR_DELAY_GAME)
        } else {
            val a = m.getDefaultSensor(Sensor.TYPE_ACCELEROMETER); val g = m.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
            if (a == null || g == null) { status.text = "This phone has no compass sensor. Face ${"%.0f".format(bearing)} degrees from North (use any compass)."; return }
            viaRotation = false
            m.registerListener(this, a, SensorManager.SENSOR_DELAY_GAME)
            m.registerListener(this, g, SensorManager.SENSOR_DELAY_GAME)
        }
    }

    override fun onPause() { super.onPause(); sm?.unregisterListener(this) }

    private fun filter(dst: FloatArray, src: FloatArray, have: Boolean) {
        for (k in 0..2) dst[k] = if (have) dst[k] + 0.15f * (src[k] - dst[k]) else src[k]
    }

    override fun onSensorChanged(e: SensorEvent) {
        val r = FloatArray(9)
        if (viaRotation) {
            val v = if (e.values.size > 4) e.values.copyOf(4) else e.values
            SensorManager.getRotationMatrixFromVector(r, v)
        } else {
            if (e.sensor.type == Sensor.TYPE_ACCELEROMETER) { filter(grav, e.values, haveGrav); haveGrav = true }
            else if (e.sensor.type == Sensor.TYPE_MAGNETIC_FIELD) { filter(geo, e.values, haveGeo); haveGeo = true }
            else return
            if (!haveGrav || !haveGeo) return
            if (!SensorManager.getRotationMatrix(r, null, grav, geo)) return
        }
        // Phone flat: use as it is. Phone held upright: use the direction the back of the phone points to.
        val out = FloatArray(9)
        if (abs(r[8]) < 0.6f) SensorManager.remapCoordinateSystem(r, SensorManager.AXIS_X, SensorManager.AXIS_Z, out) else System.arraycopy(r, 0, out, 0, 9)
        val o = FloatArray(3); SensorManager.getOrientation(out, o)
        var az = Math.toDegrees(o[0].toDouble()).toFloat() + declination
        az = (az % 360f + 360f) % 360f
        if (first) { smooth = az; first = false }
        var d = az - smooth; while (d > 180) d -= 360; while (d < -180) d += 360     // smooth, shortest way round
        smooth = (smooth + d * 0.18f + 360f) % 360f
        dial.azimuth = smooth
        if (!dial.hasQibla) { dial.invalidate(); return }
        val diff = abs(((bearing - smooth + 540) % 360) - 180)
        val ok = diff < 4
        if (ok != dial.aligned) { dial.aligned = ok; status.text = if (ok) "You are facing the Qibla" else "Turn until the Kaaba is at the top."
            if (ok && !buzzed) { Sfx.play("coin"); Sfx.buzz(60); buzzed = true } else if (!ok) buzzed = false }
        dial.invalidate()
    }

    override fun onAccuracyChanged(s: Sensor?, a: Int) {
        if (!isAdded || view == null) return
        warn.visibility = if (a <= SensorManager.SENSOR_STATUS_ACCURACY_LOW) View.VISIBLE else View.GONE
    }
}
