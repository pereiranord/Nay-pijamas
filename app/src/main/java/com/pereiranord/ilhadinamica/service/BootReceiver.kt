package com.pereiranord.ilhadinamica.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Brings the island back after the phone restarts or the app is updated. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_LOCKED_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED ->
                IslandOverlayService.startIfAllowed(context)
        }
    }
}
