package com.example.service

import com.example.data.TriggerSource

data class VolumeTriggerConfig(
    val doublePressEnabled: Boolean,
    val doublePressTimeoutMs: Int,
    val longPressEnabled: Boolean,
    val longPressDurationMs: Int,
    val volumeComboEnabled: Boolean,
)

enum class VolumeKeyEvent {
    VOL_DOWN_DOWN,
    VOL_DOWN_UP,
    VOL_UP_DOWN,
    VOL_UP_UP,
}

interface GestureScheduler {
    fun schedule(delayMs: Long, action: () -> Unit): Any
    fun cancel(token: Any)
}

/**
 * Pure, deterministic state machine for hardware volume button interception.
 * Handles:
 * - Double-Press Volume Down -> Lock Screen (adjustable timeout 250ms–550ms)
 * - Long-Press Volume Down -> Power Menu (adjustable duration 450ms–1000ms)
 * - Optional Zero-Delay Combo (Vol Up + Vol Down together) -> Lock Screen
 * - Smart Single-Press Pass-Through -> adjusts active audio stream cleanly
 */
class VolumeTriggerStateMachine(
    private val scheduler: GestureScheduler,
    private val onLockScreen: (TriggerSource) -> Unit,
    private val onPowerMenu: (TriggerSource) -> Unit,
    private val onSingleVolumeDown: () -> Unit,
    private val onSingleVolumeUp: () -> Unit,
) {
    private var isVolDownHeld = false
    private var isVolUpHeld = false

    private var comboTriggeredDuringHold = false
    private var longPressTriggeredDuringHold = false
    private var doublePressTriggeredDuringHold = false
    private var awaitingSecondPress = false
    private var volUpPassedThrough = false

    private var pendingLongPressToken: Any? = null
    private var pendingDoublePressToken: Any? = null
    private var pendingVolUpPassThroughToken: Any? = null

    fun onKeyEvent(
        event: VolumeKeyEvent,
        isRepeat: Boolean,
        config: VolumeTriggerConfig,
    ): Boolean {
        val anyEnabled = config.doublePressEnabled ||
            config.longPressEnabled ||
            config.volumeComboEnabled
        if (!anyEnabled) {
            reset()
            return false
        }

        return when (event) {
            VolumeKeyEvent.VOL_DOWN_DOWN -> handleVolDownDown(isRepeat, config)
            VolumeKeyEvent.VOL_DOWN_UP -> handleVolDownUp(config)
            VolumeKeyEvent.VOL_UP_DOWN -> handleVolUpDown(isRepeat, config)
            VolumeKeyEvent.VOL_UP_UP -> handleVolUpUp(config)
        }
    }

    private fun handleVolDownDown(isRepeat: Boolean, config: VolumeTriggerConfig): Boolean {
        if (!config.doublePressEnabled && !config.longPressEnabled && !config.volumeComboEnabled) {
            return false
        }
        if (isRepeat) {
            return isVolDownHeld
        }

        // If user only enabled combo mode and wasn't holding Vol Up, let Vol Down wait
        // for Vol Up only during the active press (no double-press delay after release).
        isVolDownHeld = true

        if (config.volumeComboEnabled && isVolUpHeld) {
            cancelAllPending()
            awaitingSecondPress = false
            comboTriggeredDuringHold = true
            onLockScreen(TriggerSource.COMBO_VOL)
            return true
        }

        if (config.doublePressEnabled && awaitingSecondPress) {
            cancelDoublePress()
            cancelLongPress()
            awaitingSecondPress = false
            doublePressTriggeredDuringHold = true
            onLockScreen(TriggerSource.DOUBLE_VOL_DOWN)
            return true
        }

        if (config.longPressEnabled) {
            scheduleLongPress(config.longPressDurationMs.toLong())
        }
        return true
    }

    private fun handleVolDownUp(config: VolumeTriggerConfig): Boolean {
        cancelLongPress()
        if (!isVolDownHeld) return false
        isVolDownHeld = false

        if (comboTriggeredDuringHold) {
            if (!isVolUpHeld) comboTriggeredDuringHold = false
            return true
        }
        if (doublePressTriggeredDuringHold) {
            doublePressTriggeredDuringHold = false
            return true
        }
        if (longPressTriggeredDuringHold) {
            longPressTriggeredDuringHold = false
            return true
        }

        if (config.doublePressEnabled) {
            awaitingSecondPress = true
            scheduleDoublePressTimeout(config.doublePressTimeoutMs.toLong())
        } else {
            onSingleVolumeDown()
        }
        return true
    }

    private fun handleVolUpDown(isRepeat: Boolean, config: VolumeTriggerConfig): Boolean {
        if (!config.volumeComboEnabled) return false
        if (isRepeat) return isVolUpHeld

        isVolUpHeld = true
        volUpPassedThrough = false

        if (isVolDownHeld) {
            cancelAllPending()
            awaitingSecondPress = false
            comboTriggeredDuringHold = true
            onLockScreen(TriggerSource.COMBO_VOL)
            return true
        }

        // Small thumb-chord grace period so pressing Vol Up slightly before Vol Down still fires combo.
        scheduleVolUpPassThrough(CHORD_GRACE_MS)
        return true
    }

    private fun handleVolUpUp(config: VolumeTriggerConfig): Boolean {
        if (!isVolUpHeld && !config.volumeComboEnabled) return false
        val hadPendingVolUp = pendingVolUpPassThroughToken != null
        cancelVolUpPassThrough()

        val wasPassedThrough = volUpPassedThrough
        volUpPassedThrough = false
        isVolUpHeld = false

        if (comboTriggeredDuringHold) {
            if (!isVolDownHeld) comboTriggeredDuringHold = false
            return true
        }

        if (hadPendingVolUp && !wasPassedThrough) {
            onSingleVolumeUp()
        }
        return true
    }

    private fun scheduleLongPress(delayMs: Long) {
        cancelLongPress()
        pendingLongPressToken = scheduler.schedule(delayMs) {
            pendingLongPressToken = null
            if (isVolDownHeld && !comboTriggeredDuringHold && !doublePressTriggeredDuringHold) {
                longPressTriggeredDuringHold = true
                awaitingSecondPress = false
                cancelDoublePress()
                onPowerMenu(TriggerSource.LONG_VOL_DOWN)
            }
        }
    }

    private fun scheduleDoublePressTimeout(delayMs: Long) {
        cancelDoublePress()
        pendingDoublePressToken = scheduler.schedule(delayMs) {
            pendingDoublePressToken = null
            if (awaitingSecondPress) {
                awaitingSecondPress = false
                onSingleVolumeDown()
            }
        }
    }

    private fun scheduleVolUpPassThrough(delayMs: Long) {
        cancelVolUpPassThrough()
        pendingVolUpPassThroughToken = scheduler.schedule(delayMs) {
            pendingVolUpPassThroughToken = null
            if (!comboTriggeredDuringHold) {
                volUpPassedThrough = true
                onSingleVolumeUp()
            }
        }
    }

    private fun cancelLongPress() {
        pendingLongPressToken?.let(scheduler::cancel)
        pendingLongPressToken = null
    }

    private fun cancelDoublePress() {
        pendingDoublePressToken?.let(scheduler::cancel)
        pendingDoublePressToken = null
    }

    private fun cancelVolUpPassThrough() {
        pendingVolUpPassThroughToken?.let(scheduler::cancel)
        pendingVolUpPassThroughToken = null
    }

    private fun cancelAllPending() {
        cancelLongPress()
        cancelDoublePress()
        cancelVolUpPassThrough()
    }

    fun reset() {
        cancelAllPending()
        isVolDownHeld = false
        isVolUpHeld = false
        comboTriggeredDuringHold = false
        longPressTriggeredDuringHold = false
        doublePressTriggeredDuringHold = false
        awaitingSecondPress = false
        volUpPassedThrough = false
    }

    companion object {
        const val CHORD_GRACE_MS = 90L
    }
}
