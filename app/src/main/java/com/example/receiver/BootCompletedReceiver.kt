package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.service.ControlForegroundService
import com.example.service.PowerTileService

/**
 * Restores persistent notification controls, floating pill, and Quick Settings tile
 * after device reboot or app update.
 */
class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            ControlForegroundService.sync(context.applicationContext)
            PowerTileService.requestRefresh(context.applicationContext)
        }
    }
}
