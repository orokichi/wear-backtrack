package com.orokichi.backtrack

import android.app.Application
import com.orokichi.backtrack.data.BacktrackRepository

class BacktrackApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        BacktrackRepository.get(this)
    }
}
