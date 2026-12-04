package com.pereiranord.ilhadinamica.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.ui.graphics.Color
import com.pereiranord.ilhadinamica.data.Prefs
import com.pereiranord.ilhadinamica.data.Settings
import com.pereiranord.ilhadinamica.island.EventAlert
import com.pereiranord.ilhadinamica.island.IslandController

/**
 * Lets automation apps (MacroDroid, Tasker...) show a message on the island. Off until the user allows it.
 *
 *   action: com.pereiranord.ilhadinamica.SHOW
 *   extras: text (String), trailing (String, optional), color ("#RRGGBB", optional), duration (ms, optional)
 *   action: com.pereiranord.ilhadinamica.HIDE  -> closes what the island shows
 */
class AutomationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Prefs.init(context)
        if (!Settings.allowAutomation.get()) return
        when (intent.action) {
            ACTION_SHOW -> {
                val text = intent.getStringExtra("text")?.take(80) ?: return
                val color = runCatching { Color(android.graphics.Color.parseColor(intent.getStringExtra("color"))) }.getOrDefault(Color(0xFF8FC3FF))
                val duration = intent.getLongExtra("duration", 3000L).coerceIn(1000L, 30_000L)
                IslandController.alert(EventAlert(null, text, Icons.Rounded.AutoAwesome, color, null, intent.getStringExtra("trailing")?.take(16), duration))
            }
            ACTION_HIDE -> IslandController.dismissAlert()
        }
    }

    companion object {
        const val ACTION_SHOW = "com.pereiranord.ilhadinamica.SHOW"
        const val ACTION_HIDE = "com.pereiranord.ilhadinamica.HIDE"
    }
}
