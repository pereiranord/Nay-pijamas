package com.pereiranord.ilhadinamica

import android.app.Application
import com.pereiranord.ilhadinamica.data.Prefs
import com.pereiranord.ilhadinamica.island.IslandFeedback

class IlhaApp : Application() {
    override fun onCreate() {
        super.onCreate()
        com.pereiranord.ilhadinamica.util.Diag.init(this)
        Prefs.init(this)
        migrate()
        IslandFeedback.init(this)
    }

    /** 0.1.2: the old look (see-through glass, colour glow, wide compact pill) gives way to the new defaults. */
    private fun migrate() {
        val s = com.pereiranord.ilhadinamica.data.Settings
        if (s.migration.get() >= 102) return
        if (s.effect.get() == com.pereiranord.ilhadinamica.data.IslandEffect.GLOW) s.effect.set(com.pereiranord.ilhadinamica.data.IslandEffect.NONE)
        if (s.glassTint.get() < 0.75f) s.glassTint.set(0.75f)
        if (s.compactWidth.get() == 210f) s.compactWidth.set(176f)
        s.entryColorFlash.set(false)
        s.migration.set(102)
    }
}
