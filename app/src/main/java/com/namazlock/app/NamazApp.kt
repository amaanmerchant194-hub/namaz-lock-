package com.namazlock.app

import android.app.Application

class NamazApp : Application() {
    /** In-memory only: true once the user has passed the login screen in this app run. */
    var loggedIn = false
    override fun onCreate() { super.onCreate(); Store.init(this); Fonts.init(this); Sfx.init(this)
        if (Store.onboarded && !Store.welcomed) Store.welcomed = true
        // existing users who update: start counting missed prayers from now on
        if (Store.onboarded && Store.sp.getLong("penalty_since", 0) == 0L) Store.sp.edit().putLong("penalty_since", System.currentTimeMillis()).apply()
    }
}
