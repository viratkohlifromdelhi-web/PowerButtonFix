package com.example.service

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.MainActivity
import com.example.R
import com.example.data.PowerRescueRepository
import com.example.data.TriggerSource

/**
 * Quick Settings Tile for the MIUI Control Center.
 * Locks the screen or opens the Power Menu based on user settings.
 */
class PowerTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refreshTile()
    }

    override fun onTileAdded() {
        super.onTileAdded()
        refreshTile()
    }

    override fun onClick() {
        super.onClick()
        val settings = PowerRescueRepository.currentSettings(this)
        val isPowerMenuMode = settings.tileOpensPowerMenu

        val performed = if (isPowerMenuMode) {
            PowerKeyAccessibilityService.triggerPowerMenu(
                source = TriggerSource.QUICK_TILE,
                dismissShadeFirst = true,
            )
        } else {
            PowerKeyAccessibilityService.triggerLockScreen(
                source = TriggerSource.QUICK_TILE,
                dismissShadeFirst = true,
            )
        }

        if (!performed) {
            openAppSafely()
        }
        refreshTile()
    }

    private fun refreshTile() {
        val tile = qsTile ?: return
        val settings = PowerRescueRepository.currentSettings(this)
        val bound = PowerKeyAccessibilityService.isBound()

        tile.label = getString(
            if (settings.tileOpensPowerMenu) R.string.tile_label_power else R.string.tile_label_lock,
        )
        tile.icon = Icon.createWithResource(this, R.drawable.ic_power_tile)
        tile.subtitle = getString(
            if (bound) R.string.status_active_title else R.string.status_stopped_title,
        )
        tile.state = if (bound) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.updateTile()
    }

    private fun openAppSafely() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pendingIntent = PendingIntent.getActivity(
                this,
                REQUEST_CODE_OPEN_APP,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            startActivityAndCollapse(pendingIntent)
        } else {
            openAppLegacy(intent)
        }
    }

    @android.annotation.SuppressLint("StartActivityAndCollapseDeprecated")
    @Suppress("DEPRECATION")
    private fun openAppLegacy(intent: Intent) {
        startActivityAndCollapse(intent)
    }

    companion object {
        private const val REQUEST_CODE_OPEN_APP = 401

        fun requestRefresh(context: Context) {
            runCatching {
                requestListeningState(
                    context,
                    ComponentName(context, PowerTileService::class.java),
                )
            }
        }
    }
}
