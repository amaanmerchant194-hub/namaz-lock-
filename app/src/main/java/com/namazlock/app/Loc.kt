package com.namazlock.app

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource

object Loc {
    /** Gets the current position, saves it, and re-plans prayer alarms. */
    @SuppressLint("MissingPermission")
    fun refresh(c: Context, done: (Boolean) -> Unit) {
        if (!Perms.hasLocationPermission(c)) { done(false); return }
        val client = LocationServices.getFusedLocationProviderClient(c)
        fun save(l: Location?) {
            if (l == null) { done(false); return }
            Store.lat = l.latitude; Store.lon = l.longitude
            Scheduler.scheduleAll(c); done(true)
        }
        client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, CancellationTokenSource().token)
            .addOnSuccessListener { l -> if (l != null) save(l) else client.lastLocation.addOnSuccessListener { save(it) }.addOnFailureListener { done(false) } }
            .addOnFailureListener { done(false) }
    }
}
