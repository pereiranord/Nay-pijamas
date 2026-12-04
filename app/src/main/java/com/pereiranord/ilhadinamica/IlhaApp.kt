package com.pereiranord.ilhadinamica

import android.app.Application
import com.pereiranord.ilhadinamica.data.Prefs
import com.pereiranord.ilhadinamica.island.IslandFeedback

class IlhaApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Prefs.init(this)
        IslandFeedback.init(this)
    }
}
