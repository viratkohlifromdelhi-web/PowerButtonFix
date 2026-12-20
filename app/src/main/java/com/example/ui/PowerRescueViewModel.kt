package com.example.ui

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.PowerRescueRepository
import com.example.data.PowerRescueSettings
import com.example.data.TriggerLogEntry
import com.example.data.TriggerSource
import com.example.service.ControlForegroundService
import com.example.service.PowerKeyAccessibilityService
import com.example.service.PowerTileService
import com.example.utils.HapticsHelper
import com.example.utils.MiuiSettingsNavigator
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PowerRescueUiState(
    val settings: PowerRescueSettings = PowerRescueSettings(),
    val isServiceBound: Boolean = false,
    val isServiceEnabledInSettings: Boolean = false,
    val isBatteryUnrestricted: Boolean = false,
    val hasOverlayPermission: Boolean = false,
    val hasNotificationPermission: Boolean = true,
    val isMiuiDevice: Boolean = false,
    val lastTrigger: TriggerLogEntry? = null,
    val showAccessibilityDisclosure: Boolean = false,
) {
    val completedChecklistCount: Int
        get() {
            var count = 0
            if (isServiceBound) count++
            if (settings.checklistAutostartDone) count++
            if (isBatteryUnrestricted) count++
            if (settings.checklistRecentsDone) count++
            if (settings.checklistWakeDone) count++
            return count
        }

    val totalChecklistCount: Int = 5
}

sealed class UiMessageEvent {
    data class Snackbar(val messageResId: Int) : UiMessageEvent()
    data object RequestNotificationPermission : UiMessageEvent()
}

class PowerRescueViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext

    private val _systemSnapshot = MutableStateFlow(readSystemSnapshot())
    private val _showDisclosure = MutableStateFlow(false)
    private val _uiState = MutableStateFlow(PowerRescueUiState())
    val uiState: StateFlow<PowerRescueUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<UiMessageEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<UiMessageEvent> = _events.asSharedFlow()

    init {
        PowerRescueRepository.ensureInitialized(appContext)
        PowerRescueRepository.setServiceBound(PowerKeyAccessibilityService.isBound())

        viewModelScope.launch {
            combine(
                PowerRescueRepository.settings,
                PowerRescueRepository.isServiceBound,
                PowerRescueRepository.lastTrigger,
                _systemSnapshot,
                _showDisclosure,
            ) { settings, bound, lastTrigger, snapshot, showDisclosure ->
                PowerRescueUiState(
                    settings = settings,
                    isServiceBound = bound,
                    isServiceEnabledInSettings = snapshot.accessibilityEnabled,
                    isBatteryUnrestricted = snapshot.batteryUnrestricted,
                    hasOverlayPermission = snapshot.overlayGranted,
                    hasNotificationPermission = snapshot.notificationGranted,
                    isMiuiDevice = snapshot.isMiui,
                    lastTrigger = lastTrigger,
                    showAccessibilityDisclosure = showDisclosure,
                )
            }.collect { combined ->
                _uiState.value = combined
            }
        }
    }

    fun refreshLiveStatus() {
        PowerRescueRepository.setServiceBound(PowerKeyAccessibilityService.isBound())
        PowerRescueRepository.currentSettings(appContext)
        _systemSnapshot.value = readSystemSnapshot()
        ControlForegroundService.sync(appContext)
        PowerTileService.requestRefresh(appContext)
    }

    fun testLockScreen() {
        val ok = PowerKeyAccessibilityService.triggerLockScreen(TriggerSource.DASHBOARD_TEST)
        if (ok) {
            emitMessage(R.string.msg_lock_triggered)
        } else {
            emitMessage(R.string.msg_service_required)
        }
    }

    fun testPowerMenu() {
        val ok = PowerKeyAccessibilityService.triggerPowerMenu(TriggerSource.DASHBOARD_TEST)
        if (ok) {
            emitMessage(R.string.msg_power_menu_triggered)
        } else {
            emitMessage(R.string.msg_service_required)
        }
    }

    fun testHapticPulse() {
        HapticsHelper.triggerConfirmation(appContext)
    }

    fun setDoublePressEnabled(enabled: Boolean) {
        PowerRescueRepository.update(appContext) { it.copy(doublePressEnabled = enabled) }
    }

    fun setDoublePressTimeoutMs(ms: Int) {
        PowerRescueRepository.update(appContext) { it.copy(doublePressTimeoutMs = ms) }
    }

    fun setLongPressEnabled(enabled: Boolean) {
        PowerRescueRepository.update(appContext) { it.copy(longPressEnabled = enabled) }
    }

    fun setLongPressDurationMs(ms: Int) {
        PowerRescueRepository.update(appContext) { it.copy(longPressDurationMs = ms) }
    }

    fun setVolumeComboEnabled(enabled: Boolean) {
        PowerRescueRepository.update(appContext) { it.copy(volumeComboEnabled = enabled) }
    }

    fun setHapticFeedbackEnabled(enabled: Boolean) {
        PowerRescueRepository.update(appContext) { it.copy(hapticFeedbackEnabled = enabled) }
        if (enabled) HapticsHelper.triggerConfirmation(appContext)
    }

    fun setTileOpensPowerMenu(powerMenu: Boolean) {
        PowerRescueRepository.update(appContext) { it.copy(tileOpensPowerMenu = powerMenu) }
        PowerTileService.requestRefresh(appContext)
    }

    fun setPersistentNotificationEnabled(enabled: Boolean) {
        if (enabled && !hasNotificationPermission()) {
            _events.tryEmit(UiMessageEvent.RequestNotificationPermission)
            return
        }
        PowerRescueRepository.update(appContext) { it.copy(persistentNotificationEnabled = enabled) }
        ControlForegroundService.sync(appContext)
    }

    fun onNotificationPermissionResult(granted: Boolean) {
        _systemSnapshot.update { it.copy(notificationGranted = granted) }
        if (granted) {
            PowerRescueRepository.update(appContext) { it.copy(persistentNotificationEnabled = true) }
            ControlForegroundService.sync(appContext)
        } else {
            PowerRescueRepository.update(appContext) { it.copy(persistentNotificationEnabled = false) }
            emitMessage(R.string.msg_notif_permission_denied)
        }
    }

    fun setFloatingPillEnabled(enabled: Boolean) {
        if (enabled && !MiuiSettingsNavigator.canDrawOverlays(appContext)) {
            emitMessage(R.string.msg_overlay_required)
            openOverlaySettings()
            return
        }
        PowerRescueRepository.update(appContext) { it.copy(floatingPillEnabled = enabled) }
        ControlForegroundService.sync(appContext)
    }

    fun setFloatingPillOpacity(opacity: Float) {
        PowerRescueRepository.update(appContext) { it.copy(floatingPillOpacity = opacity) }
        if (_uiState.value.settings.floatingPillEnabled && MiuiSettingsNavigator.canDrawOverlays(appContext)) {
            ControlForegroundService.sync(appContext)
        }
    }

    fun setFloatingPillSizeDp(sizeDp: Int) {
        PowerRescueRepository.update(appContext) { it.copy(floatingPillSizeDp = sizeDp) }
        if (_uiState.value.settings.floatingPillEnabled && MiuiSettingsNavigator.canDrawOverlays(appContext)) {
            ControlForegroundService.sync(appContext)
        }
    }

    fun toggleAutostartDone() {
        PowerRescueRepository.update(appContext) { it.copy(checklistAutostartDone = !it.checklistAutostartDone) }
    }

    fun toggleRecentsDone() {
        PowerRescueRepository.update(appContext) { it.copy(checklistRecentsDone = !it.checklistRecentsDone) }
    }

    fun toggleWakeDone() {
        PowerRescueRepository.update(appContext) { it.copy(checklistWakeDone = !it.checklistWakeDone) }
    }

    fun requestOpenAccessibilitySettings() {
        if (!_uiState.value.settings.accessibilityDisclosureAccepted) {
            _showDisclosure.value = true
        } else {
            handleLaunchResult(MiuiSettingsNavigator.openAccessibilitySettings(appContext))
        }
    }

    fun confirmAccessibilityDisclosure() {
        _showDisclosure.value = false
        PowerRescueRepository.update(appContext) { it.copy(accessibilityDisclosureAccepted = true) }
        handleLaunchResult(MiuiSettingsNavigator.openAccessibilitySettings(appContext))
    }

    fun dismissAccessibilityDisclosure() {
        _showDisclosure.value = false
    }

    fun openMiuiAutostart() {
        handleLaunchResult(MiuiSettingsNavigator.openMiuiAutostart(appContext))
    }

    fun openBatteryOptimization() {
        handleLaunchResult(MiuiSettingsNavigator.openBatteryOptimization(appContext))
    }

    fun openAppInfo() {
        handleLaunchResult(MiuiSettingsNavigator.openAppInfo(appContext))
    }

    fun openOverlaySettings() {
        handleLaunchResult(MiuiSettingsNavigator.openOverlaySettings(appContext))
    }

    fun openDisplaySettings() {
        handleLaunchResult(MiuiSettingsNavigator.openDisplaySettings(appContext))
    }

    fun openBatterySettings() {
        handleLaunchResult(MiuiSettingsNavigator.openBatterySettings(appContext))
    }

    private fun handleLaunchResult(result: MiuiSettingsNavigator.LaunchResult) {
        when (result) {
            MiuiSettingsNavigator.LaunchResult.FellBackToAppInfo ->
                emitMessage(R.string.msg_settings_fallback)
            MiuiSettingsNavigator.LaunchResult.Failed ->
                emitMessage(R.string.msg_action_failed)
            MiuiSettingsNavigator.LaunchResult.OpenedTarget -> Unit
        }
    }

    private fun emitMessage(messageResId: Int) {
        _events.tryEmit(UiMessageEvent.Snackbar(messageResId))
    }

    private fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun readSystemSnapshot(): SystemSnapshot {
        return SystemSnapshot(
            accessibilityEnabled = MiuiSettingsNavigator.isAccessibilityEnabledInSettings(appContext),
            batteryUnrestricted = MiuiSettingsNavigator.isIgnoringBatteryOptimizations(appContext),
            overlayGranted = MiuiSettingsNavigator.canDrawOverlays(appContext),
            notificationGranted = hasNotificationPermission(),
            isMiui = MiuiSettingsNavigator.isMiuiDevice(),
        )
    }

    private data class SystemSnapshot(
        val accessibilityEnabled: Boolean,
        val batteryUnrestricted: Boolean,
        val overlayGranted: Boolean,
        val notificationGranted: Boolean,
        val isMiui: Boolean,
    )
}
