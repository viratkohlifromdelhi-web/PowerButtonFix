package com.example.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import com.example.data.PowerRescueRepository
import com.example.data.TriggerAction
import com.example.data.TriggerSource
import com.example.utils.HapticsHelper
import java.lang.ref.WeakReference

/**
 * Core AccessibilityService replacing a broken hardware power button.
 * Uses GLOBAL_ACTION_LOCK_SCREEN (preserving MIUI fingerprint unlock)
 * and GLOBAL_ACTION_POWER_DIALOG (MIUI native Reboot / Power Off slider).
 */
class PowerKeyAccessibilityService : AccessibilityService() {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var audioManager: AudioManager? = null
    private var powerManager: PowerManager? = null
    private var stateMachine: VolumeTriggerStateMachine? = null

    override fun onCreate() {
        super.onCreate()
        audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
        PowerRescueRepository.ensureInitialized(this)

        val scheduler = object : GestureScheduler {
            override fun schedule(delayMs: Long, action: () -> Unit): Any {
                val runnable = Runnable { action() }
                mainHandler.postDelayed(runnable, delayMs)
                return runnable
            }

            override fun cancel(token: Any) {
                if (token is Runnable) {
                    mainHandler.removeCallbacks(token)
                }
            }
        }

        stateMachine = VolumeTriggerStateMachine(
            scheduler = scheduler,
            onLockScreen = { source ->
                executeLockScreen(source)
            },
            onPowerMenu = { source ->
                executePowerMenu(source)
            },
            onSingleVolumeDown = {
                adjustVolume(AudioManager.ADJUST_LOWER)
            },
            onSingleVolumeUp = {
                adjustVolume(AudioManager.ADJUST_RAISE)
            },
        )
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instanceRef = WeakReference(this)
        PowerRescueRepository.setServiceBound(true)

        // Reinforce FLAG_REQUEST_FILTER_KEY_EVENTS programmatically for MIUI compatibility.
        runCatching {
            val info = serviceInfo ?: AccessibilityServiceInfo()
            info.flags = info.flags or AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS
            info.feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
            serviceInfo = info
        }

        // Restore persistent notification / floating pill if user enabled them.
        ControlForegroundService.sync(this)
        PowerTileService.requestRefresh(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Intentionally unused: PowerRescue never reads window or screen content.
    }

    override fun onInterrupt() {
        stateMachine?.reset()
    }

    override fun onUnbind(intent: Intent?): Boolean {
        stateMachine?.reset()
        instanceRef = null
        PowerRescueRepository.setServiceBound(false)
        ControlForegroundService.updateNotificationIfRunning(this)
        PowerTileService.requestRefresh(this)
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        stateMachine?.reset()
        mainHandler.removeCallbacksAndMessages(null)
        if (instanceRef?.get() === this) {
            instanceRef = null
        }
        PowerRescueRepository.setServiceBound(false)
        ControlForegroundService.updateNotificationIfRunning(this)
        PowerTileService.requestRefresh(this)
        super.onDestroy()
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        val gestureEvent = when (event.keyCode) {
            KeyEvent.KEYCODE_VOLUME_DOWN -> when (event.action) {
                KeyEvent.ACTION_DOWN -> VolumeKeyEvent.VOL_DOWN_DOWN
                KeyEvent.ACTION_UP -> VolumeKeyEvent.VOL_DOWN_UP
                else -> return false
            }
            KeyEvent.KEYCODE_VOLUME_UP -> when (event.action) {
                KeyEvent.ACTION_DOWN -> VolumeKeyEvent.VOL_UP_DOWN
                KeyEvent.ACTION_UP -> VolumeKeyEvent.VOL_UP_UP
                else -> return false
            }
            else -> return false
        }

        // When screen is already off, pass volume events through naturally (e.g., music/calls in pocket).
        if (powerManager?.isInteractive == false) {
            stateMachine?.reset()
            return false
        }

        val settings = PowerRescueRepository.currentSettings(this)
        val config = VolumeTriggerConfig(
            doublePressEnabled = settings.doublePressEnabled,
            doublePressTimeoutMs = settings.doublePressTimeoutMs,
            longPressEnabled = settings.longPressEnabled,
            longPressDurationMs = settings.longPressDurationMs,
            volumeComboEnabled = settings.volumeComboEnabled,
        )

        val machine = stateMachine ?: return false
        return machine.onKeyEvent(
            event = gestureEvent,
            isRepeat = event.repeatCount > 0,
            config = config,
        )
    }

    private fun adjustVolume(direction: Int) {
        runCatching {
            audioManager?.adjustSuggestedStreamVolume(
                direction,
                AudioManager.USE_DEFAULT_STREAM_TYPE,
                AudioManager.FLAG_SHOW_UI or AudioManager.FLAG_PLAY_SOUND,
            )
        }
    }

    fun executeLockScreen(source: TriggerSource, dismissShadeFirst: Boolean = false): Boolean {
        if (dismissShadeFirst && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching { performGlobalAction(GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE) }
        }
        val performed = performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
        if (performed) {
            HapticsHelper.triggerIfEnabled(this)
            PowerRescueRepository.recordTrigger(TriggerAction.LOCK_SCREEN, source)
        }
        return performed
    }

    fun executePowerMenu(source: TriggerSource, dismissShadeFirst: Boolean = false): Boolean {
        if (dismissShadeFirst && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching { performGlobalAction(GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE) }
        }
        val performed = performGlobalAction(GLOBAL_ACTION_POWER_DIALOG)
        if (performed) {
            HapticsHelper.triggerIfEnabled(this)
            PowerRescueRepository.recordTrigger(TriggerAction.POWER_MENU, source)
        }
        return performed
    }

    companion object {
        @Volatile
        private var instanceRef: WeakReference<PowerKeyAccessibilityService>? = null

        fun isBound(): Boolean = instanceRef?.get() != null

        fun triggerLockScreen(
            source: TriggerSource,
            dismissShadeFirst: Boolean = false,
        ): Boolean {
            return instanceRef?.get()?.executeLockScreen(source, dismissShadeFirst) ?: false
        }

        fun triggerPowerMenu(
            source: TriggerSource,
            dismissShadeFirst: Boolean = false,
        ): Boolean {
            return instanceRef?.get()?.executePowerMenu(source, dismissShadeFirst) ?: false
        }
    }
}
