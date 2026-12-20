package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.PowerRescueRepository
import com.example.data.PowerRescueSettings
import com.example.data.TriggerSource

/**
 * Foreground service keeping the silent persistent notification controls and/or
 * the optional floating power pill alive against aggressive MIUI background kills.
 */
class ControlForegroundService : Service() {

    private var floatingPillManager: FloatingPillManager? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        PowerRescueRepository.ensureInitialized(this)
        floatingPillManager = FloatingPillManager(this)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: ACTION_SYNC
        val settings = PowerRescueRepository.currentSettings(this)

        when (action) {
            ACTION_TRIGGER_LOCK -> {
                promoteToForeground(settings)
                mainHandler.postDelayed({
                    val ok = PowerKeyAccessibilityService.triggerLockScreen(
                        source = TriggerSource.NOTIFICATION,
                        dismissShadeFirst = true,
                    )
                    if (!ok) openApp()
                }, SHADE_DISMISS_DELAY_MS)
                return START_STICKY
            }

            ACTION_TRIGGER_POWER_MENU -> {
                promoteToForeground(settings)
                mainHandler.postDelayed({
                    val ok = PowerKeyAccessibilityService.triggerPowerMenu(
                        source = TriggerSource.NOTIFICATION,
                        dismissShadeFirst = true,
                    )
                    if (!ok) openApp()
                }, SHADE_DISMISS_DELAY_MS)
                return START_STICKY
            }

            ACTION_STOP -> {
                floatingPillManager?.remove()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }

            else -> {
                val wantsNotif = settings.persistentNotificationEnabled
                val wantsPill = settings.floatingPillEnabled && Settings.canDrawOverlays(this)
                if (!wantsNotif && !wantsPill) {
                    floatingPillManager?.remove()
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                    return START_NOT_STICKY
                }
                promoteToForeground(settings)
                if (wantsPill) {
                    floatingPillManager?.showOrUpdate(settings)
                } else {
                    floatingPillManager?.remove()
                }
                return START_STICKY
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        mainHandler.removeCallbacksAndMessages(null)
        floatingPillManager?.remove()
        floatingPillManager = null
        isRunning = false
        super.onDestroy()
    }

    private fun promoteToForeground(settings: PowerRescueSettings) {
        val notification = buildNotification(settings)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun createNotificationChannel() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notif_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = getString(R.string.notif_channel_desc)
            setShowBadge(false)
            enableLights(false)
            enableVibration(false)
            setSound(null, null)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(settings: PowerRescueSettings): Notification {
        val bound = PowerKeyAccessibilityService.isBound()
        val openIntent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val openPendingIntent = PendingIntent.getActivity(
            this,
            REQ_OPEN,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val lockPendingIntent = PendingIntent.getService(
            this,
            REQ_LOCK,
            Intent(this, ControlForegroundService::class.java).setAction(ACTION_TRIGGER_LOCK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val powerMenuPendingIntent = PendingIntent.getService(
            this,
            REQ_POWER_MENU,
            Intent(this, ControlForegroundService::class.java).setAction(ACTION_TRIGGER_POWER_MENU),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val text = getString(
            if (bound) R.string.notif_text_active else R.string.notif_text_inactive,
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_power_tile)
            .setContentTitle(getString(R.string.notif_title))
            .setContentText(text)
            .setContentIntent(openPendingIntent)
            .setOngoing(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(
                R.drawable.ic_lock_action,
                getString(R.string.notif_action_lock),
                lockPendingIntent,
            )
            .addAction(
                R.drawable.ic_power_tile,
                getString(R.string.notif_action_power_menu),
                powerMenuPendingIntent,
            )
            .build()
    }

    private fun openApp() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        runCatching { startActivity(intent) }
    }

    companion object {
        private const val CHANNEL_ID = "power_rescue_controls"
        private const val NOTIFICATION_ID = 1001
        private const val REQ_OPEN = 200
        private const val REQ_LOCK = 201
        private const val REQ_POWER_MENU = 202
        private const val SHADE_DISMISS_DELAY_MS = 120L

        const val ACTION_SYNC = "com.example.action.SYNC_CONTROLS"
        const val ACTION_TRIGGER_LOCK = "com.example.action.TRIGGER_LOCK"
        const val ACTION_TRIGGER_POWER_MENU = "com.example.action.TRIGGER_POWER_MENU"
        const val ACTION_STOP = "com.example.action.STOP_CONTROLS"

        @Volatile
        private var isRunning = false

        fun sync(context: Context) {
            val settings = PowerRescueRepository.currentSettings(context)
            val shouldRun = settings.persistentNotificationEnabled ||
                (settings.floatingPillEnabled && Settings.canDrawOverlays(context))
            val intent = Intent(context, ControlForegroundService::class.java).apply {
                action = if (shouldRun) ACTION_SYNC else ACTION_STOP
            }
            if (shouldRun) {
                runCatching { context.startForegroundService(intent) }
            } else if (isRunning) {
                runCatching { context.startService(intent) }
            }
        }

        fun updateNotificationIfRunning(context: Context) {
            if (!isRunning) return
            sync(context)
        }
    }
}
