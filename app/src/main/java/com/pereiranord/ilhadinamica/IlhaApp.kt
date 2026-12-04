package com.pereiranord.ilhadinamica

import android.app.Application
import com.pereiranord.ilhadinamica.data.Prefs
import com.pereiranord.ilhadinamica.island.IslandFeedback

class IlhaApp : Application() {
    override fun onCreate() {
        super.onCreate()
        com.pereiranord.ilhadinamica.util.Diag.init(this)
        Prefs.init(this)
        IslandFeedback.init(this)
    }
}
