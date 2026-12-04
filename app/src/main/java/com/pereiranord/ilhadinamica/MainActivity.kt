package com.pereiranord.ilhadinamica

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.pereiranord.ilhadinamica.data.Prefs
import com.pereiranord.ilhadinamica.service.IslandOverlayService
import com.pereiranord.ilhadinamica.ui.AppRoot
import com.pereiranord.ilhadinamica.ui.theme.IlhaTheme
import com.pereiranord.ilhadinamica.util.AppLocale

class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        Prefs.init(newBase)
        super.attachBaseContext(AppLocale.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        setContent { IlhaTheme { AppRoot() } }
    }

    override fun onResume() {
        super.onResume()
        // the island keeps running in the background once the permissions are there
        IslandOverlayService.startIfAllowed(this)
        window.decorView.postDelayed({ com.pereiranord.ilhadinamica.island.IslandRuntime.sanityCheckFullscreen() }, 800)
    }
}
