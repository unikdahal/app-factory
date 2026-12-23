package com.inkfernstudio.shiftcalendar

import android.app.Application

/** Also starts before the phone is unlocked, for alarms. So nothing here may touch the roster. */
class ShiftApp : Application() {
    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    companion object {
        lateinit var instance: ShiftApp
            private set
    }
}
