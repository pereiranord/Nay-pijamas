package com.pereira.music

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.pereira.music.ui.Root
import com.pereira.music.ui.theme.MusicTheme
import com.pereira.music.update.UpdateState
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var action by mutableStateOf<String?>(null)
    private var shared by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        read(intent)
        val app = application as App
        setContent { MusicTheme { Root(app, action, shared) } }
        lifecycleScope.launch { backgroundChecks(app) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        read(intent)
    }

    private fun read(i: Intent?) {
        action = i?.getStringExtra("open")
        shared = if (i?.action == Intent.ACTION_SEND) i.getStringExtra(Intent.EXTRA_TEXT) else null
    }

    /** Uma vez por dia procura APK novo; uma vez por semana atualiza o yt-dlp. */
    private suspend fun backgroundChecks(app: App) {
        val s = app.prefs.current()
        val prefs = getSharedPreferences("checks", MODE_PRIVATE)
        val now = System.currentTimeMillis()
        if (s.autoUpdateCheck && now - prefs.getLong("app", 0) > 24 * 3600_000L) {
            prefs.edit().putLong("app", now).apply()
            if (app.updater.check() is UpdateState.Available) {
                // o aviso aparece em Ajustes > Atualizacoes; sem dialogo no meio da musica
            }
        }
        if (s.autoUpdateYtDlp && now - s.ytDlpLastUpdate > 7 * 24 * 3600_000L) {
            runCatching { app.ytdl.update() }
            app.prefs.setYtDlpUpdated(now)
        }
    }
}
