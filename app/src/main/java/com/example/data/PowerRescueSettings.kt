package com.example.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class TriggerAction {
    LOCK_SCREEN,
    POWER_MENU,
}

enum class TriggerSource {
    DOUBLE_VOL_DOWN,
    LONG_VOL_DOWN,
    COMBO_VOL,
    QUICK_TILE,
    NOTIFICATION,
    FLOATING_PILL,
    DASHBOARD_TEST,
}

data class TriggerLogEntry(
    val action: TriggerAction,
    val source: TriggerSource,
    val timestampMs: Long,
)

data class PowerRescueSettings(
    val doublePressEnabled: Boolean = true,
    val doublePressTimeoutMs: Int = DEFAULT_DOUBLE_PRESS_MS,
    val longPressEnabled: Boolean = true,
    val longPressDurationMs: Int = DEFAULT_LONG_PRESS_MS,
    val volumeComboEnabled: Boolean = false,
    val hapticFeedbackEnabled: Boolean = true,
    val persistentNotificationEnabled: Boolean = false,
    val tileOpensPowerMenu: Boolean = false,
    val floatingPillEnabled: Boolean = false,
    val floatingPillOpacity: Float = DEFAULT_PILL_OPACITY,
    val floatingPillSizeDp: Int = DEFAULT_PILL_SIZE_DP,
    val floatingPillEdgeRight: Boolean = true,
    val floatingPillYFraction: Float = DEFAULT_PILL_Y_FRACTION,
    val checklistRecentsDone: Boolean = false,
    val checklistAutostartDone: Boolean = false,
    val checklistWakeDone: Boolean = false,
    val accessibilityDisclosureAccepted: Boolean = false,
) {
    companion object {
        const val MIN_DOUBLE_PRESS_MS = 250
        const val MAX_DOUBLE_PRESS_MS = 550
        const val DEFAULT_DOUBLE_PRESS_MS = 350

        const val MIN_LONG_PRESS_MS = 450
        const val MAX_LONG_PRESS_MS = 1000
        const val DEFAULT_LONG_PRESS_MS = 650

        const val MIN_PILL_OPACITY = 0.20f
        const val MAX_PILL_OPACITY = 0.90f
        const val DEFAULT_PILL_OPACITY = 0.72f

        const val MIN_PILL_SIZE_DP = 44
        const val MAX_PILL_SIZE_DP = 76
        const val DEFAULT_PILL_SIZE_DP = 54

        const val DEFAULT_PILL_Y_FRACTION = 0.52f
    }
}

/**
 * Synchronous SharedPreferences-backed repository with reactive StateFlows.
 * Safe for zero-latency reads inside AccessibilityService.onKeyEvent(), TileService,
 * BroadcastReceivers, and Jetpack Compose ViewModels.
 */
object PowerRescueRepository {
    private const val PREFS_NAME = "power_rescue_prefs"

    private const val KEY_DOUBLE_PRESS_ENABLED = "double_press_enabled"
    private const val KEY_DOUBLE_PRESS_TIMEOUT_MS = "double_press_timeout_ms"
    private const val KEY_LONG_PRESS_ENABLED = "long_press_enabled"
    private const val KEY_LONG_PRESS_DURATION_MS = "long_press_duration_ms"
    private const val KEY_VOLUME_COMBO_ENABLED = "volume_combo_enabled"
    private const val KEY_HAPTIC_ENABLED = "haptic_feedback_enabled"
    private const val KEY_PERSISTENT_NOTIF_ENABLED = "persistent_notif_enabled"
    private const val KEY_TILE_OPENS_POWER_MENU = "tile_opens_power_menu"
    private const val KEY_PILL_ENABLED = "floating_pill_enabled"
    private const val KEY_PILL_OPACITY = "floating_pill_opacity"
    private const val KEY_PILL_SIZE_DP = "floating_pill_size_dp"
    private const val KEY_PILL_EDGE_RIGHT = "floating_pill_edge_right"
    private const val KEY_PILL_Y_FRACTION = "floating_pill_y_fraction"
    private const val KEY_CHECKLIST_RECENTS = "checklist_recents_done"
    private const val KEY_CHECKLIST_AUTOSTART = "checklist_autostart_done"
    private const val KEY_CHECKLIST_WAKE = "checklist_wake_done"
    private const val KEY_DISCLOSURE_ACCEPTED = "a11y_disclosure_accepted"

    @Volatile
    private var prefs: SharedPreferences? = null

    private val _settings = MutableStateFlow(PowerRescueSettings())
    val settings: StateFlow<PowerRescueSettings> = _settings.asStateFlow()

    private val _isServiceBound = MutableStateFlow(false)
    val isServiceBound: StateFlow<Boolean> = _isServiceBound.asStateFlow()

    private val _lastTrigger = MutableStateFlow<TriggerLogEntry?>(null)
    val lastTrigger: StateFlow<TriggerLogEntry?> = _lastTrigger.asStateFlow()

    fun ensureInitialized(context: Context): SharedPreferences {
        prefs?.let { return it }
        return synchronized(this) {
            prefs ?: context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .also { sp ->
                    prefs = sp
                    _settings.value = readSettings(sp)
                }
        }
    }

    fun currentSettings(context: Context): PowerRescueSettings {
        val sp = ensureInitialized(context)
        val loaded = readSettings(sp)
        if (_settings.value != loaded) {
            _settings.value = loaded
        }
        return loaded
    }

    private fun readSettings(sp: SharedPreferences): PowerRescueSettings {
        return PowerRescueSettings(
            doublePressEnabled = sp.getBoolean(KEY_DOUBLE_PRESS_ENABLED, true),
            doublePressTimeoutMs = sp.getInt(
                KEY_DOUBLE_PRESS_TIMEOUT_MS,
                PowerRescueSettings.DEFAULT_DOUBLE_PRESS_MS,
            ).coerceIn(
                PowerRescueSettings.MIN_DOUBLE_PRESS_MS,
                PowerRescueSettings.MAX_DOUBLE_PRESS_MS,
            ),
            longPressEnabled = sp.getBoolean(KEY_LONG_PRESS_ENABLED, true),
            longPressDurationMs = sp.getInt(
                KEY_LONG_PRESS_DURATION_MS,
                PowerRescueSettings.DEFAULT_LONG_PRESS_MS,
            ).coerceIn(
                PowerRescueSettings.MIN_LONG_PRESS_MS,
                PowerRescueSettings.MAX_LONG_PRESS_MS,
            ),
            volumeComboEnabled = sp.getBoolean(KEY_VOLUME_COMBO_ENABLED, false),
            hapticFeedbackEnabled = sp.getBoolean(KEY_HAPTIC_ENABLED, true),
            persistentNotificationEnabled = sp.getBoolean(KEY_PERSISTENT_NOTIF_ENABLED, false),
            tileOpensPowerMenu = sp.getBoolean(KEY_TILE_OPENS_POWER_MENU, false),
            floatingPillEnabled = sp.getBoolean(KEY_PILL_ENABLED, false),
            floatingPillOpacity = sp.getFloat(
                KEY_PILL_OPACITY,
                PowerRescueSettings.DEFAULT_PILL_OPACITY,
            ).coerceIn(
                PowerRescueSettings.MIN_PILL_OPACITY,
                PowerRescueSettings.MAX_PILL_OPACITY,
            ),
            floatingPillSizeDp = sp.getInt(
                KEY_PILL_SIZE_DP,
                PowerRescueSettings.DEFAULT_PILL_SIZE_DP,
            ).coerceIn(
                PowerRescueSettings.MIN_PILL_SIZE_DP,
                PowerRescueSettings.MAX_PILL_SIZE_DP,
            ),
            floatingPillEdgeRight = sp.getBoolean(KEY_PILL_EDGE_RIGHT, true),
            floatingPillYFraction = sp.getFloat(
                KEY_PILL_Y_FRACTION,
                PowerRescueSettings.DEFAULT_PILL_Y_FRACTION,
            ).coerceIn(0.08f, 0.90f),
            checklistRecentsDone = sp.getBoolean(KEY_CHECKLIST_RECENTS, false),
            checklistAutostartDone = sp.getBoolean(KEY_CHECKLIST_AUTOSTART, false),
            checklistWakeDone = sp.getBoolean(KEY_CHECKLIST_WAKE, false),
            accessibilityDisclosureAccepted = sp.getBoolean(KEY_DISCLOSURE_ACCEPTED, false),
        )
    }

    fun update(context: Context, transform: (PowerRescueSettings) -> PowerRescueSettings) {
        val sp = ensureInitialized(context)
        val updated = transform(_settings.value)
        val clamped = updated.copy(
            doublePressTimeoutMs = updated.doublePressTimeoutMs.coerceIn(
                PowerRescueSettings.MIN_DOUBLE_PRESS_MS,
                PowerRescueSettings.MAX_DOUBLE_PRESS_MS,
            ),
            longPressDurationMs = updated.longPressDurationMs.coerceIn(
                PowerRescueSettings.MIN_LONG_PRESS_MS,
                PowerRescueSettings.MAX_LONG_PRESS_MS,
            ),
            floatingPillOpacity = updated.floatingPillOpacity.coerceIn(
                PowerRescueSettings.MIN_PILL_OPACITY,
                PowerRescueSettings.MAX_PILL_OPACITY,
            ),
            floatingPillSizeDp = updated.floatingPillSizeDp.coerceIn(
                PowerRescueSettings.MIN_PILL_SIZE_DP,
                PowerRescueSettings.MAX_PILL_SIZE_DP,
            ),
            floatingPillYFraction = updated.floatingPillYFraction.coerceIn(0.08f, 0.90f),
        )
        sp.edit()
            .putBoolean(KEY_DOUBLE_PRESS_ENABLED, clamped.doublePressEnabled)
            .putInt(KEY_DOUBLE_PRESS_TIMEOUT_MS, clamped.doublePressTimeoutMs)
            .putBoolean(KEY_LONG_PRESS_ENABLED, clamped.longPressEnabled)
            .putInt(KEY_LONG_PRESS_DURATION_MS, clamped.longPressDurationMs)
            .putBoolean(KEY_VOLUME_COMBO_ENABLED, clamped.volumeComboEnabled)
            .putBoolean(KEY_HAPTIC_ENABLED, clamped.hapticFeedbackEnabled)
            .putBoolean(KEY_PERSISTENT_NOTIF_ENABLED, clamped.persistentNotificationEnabled)
            .putBoolean(KEY_TILE_OPENS_POWER_MENU, clamped.tileOpensPowerMenu)
            .putBoolean(KEY_PILL_ENABLED, clamped.floatingPillEnabled)
            .putFloat(KEY_PILL_OPACITY, clamped.floatingPillOpacity)
            .putInt(KEY_PILL_SIZE_DP, clamped.floatingPillSizeDp)
            .putBoolean(KEY_PILL_EDGE_RIGHT, clamped.floatingPillEdgeRight)
            .putFloat(KEY_PILL_Y_FRACTION, clamped.floatingPillYFraction)
            .putBoolean(KEY_CHECKLIST_RECENTS, clamped.checklistRecentsDone)
            .putBoolean(KEY_CHECKLIST_AUTOSTART, clamped.checklistAutostartDone)
            .putBoolean(KEY_CHECKLIST_WAKE, clamped.checklistWakeDone)
            .putBoolean(KEY_DISCLOSURE_ACCEPTED, clamped.accessibilityDisclosureAccepted)
            .apply()
        _settings.value = clamped
    }

    fun setServiceBound(bound: Boolean) {
        _isServiceBound.value = bound
    }

    fun recordTrigger(action: TriggerAction, source: TriggerSource) {
        _lastTrigger.value = TriggerLogEntry(
            action = action,
            source = source,
            timestampMs = System.currentTimeMillis(),
        )
    }
}
