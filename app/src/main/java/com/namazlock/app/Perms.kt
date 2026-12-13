package com.namazlock.app

import android.Manifest
import android.app.AlarmManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat

/** Everything the app needs from the system, and how to check / request it. */
object Perms {
    class Step(val id: String, val icon: String, val title: String, val required: Boolean)

    val STEPS = listOf(
        Step("location", "pin", "Location", true),
        Step("accessibility", "lock", "App blocking", true),
        Step("alarms", "clock", "Exact alarms", true),
        Step("battery", "shield", "Battery", false)
    )

    fun hasLocationPermission(c: Context) =
        ContextCompat.checkSelfPermission(c, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(c, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    private fun accessibilityOn(c: Context): Boolean {
        val list = Settings.Secure.getString(c.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
        val cn = ComponentName(c, LockService::class.java)
        return list.split(':').any { it.equals(cn.flattenToString(), true) || it.equals(cn.flattenToShortString(), true) }
    }

    fun granted(c: Context, id: String): Boolean = when (id) {
        "location" -> hasLocationPermission(c) && Store.hasLocation
        "accessibility" -> accessibilityOn(c)
        "alarms" -> Build.VERSION.SDK_INT < 31 || (c.getSystemService(Context.ALARM_SERVICE) as AlarmManager).canScheduleExactAlarms()
        "battery" -> (c.getSystemService(Context.POWER_SERVICE) as PowerManager).isIgnoringBatteryOptimizations(c.packageName)
        else -> true
    }

    fun missing(c: Context, requiredOnly: Boolean = true) = STEPS.filter { (!requiredOnly || it.required) && !granted(c, it.id) }

    fun intent(c: Context, id: String): Intent? = when (id) {
        "accessibility" -> Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
        "alarms" -> if (Build.VERSION.SDK_INT >= 31) Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${c.packageName}")) else null
        "battery" -> Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        else -> null
    }

    fun appDetails(c: Context) = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${c.packageName}"))
}
