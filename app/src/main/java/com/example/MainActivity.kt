package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.PowerRescueViewModel
import com.example.ui.UiMessageEvent
import com.example.ui.components.AccessibilityDisclosureDialog
import com.example.ui.screens.SetupChecklistScreen
import com.example.ui.screens.StatusDashboardScreen
import com.example.ui.screens.TriggersScreen
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.theme.PowerRescueTheme

private enum class AppDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    STATUS(
        route = "status",
        labelRes = R.string.nav_status,
        selectedIcon = Icons.Filled.Speed,
        unselectedIcon = Icons.Outlined.Speed,
        testTag = "nav_tab_status",
    ),
    TRIGGERS(
        route = "triggers",
        labelRes = R.string.nav_triggers,
        selectedIcon = Icons.Filled.Tune,
        unselectedIcon = Icons.Outlined.Tune,
        testTag = "nav_tab_triggers",
    ),
    SETUP(
        route = "setup",
        labelRes = R.string.nav_setup,
        selectedIcon = Icons.Filled.Shield,
        unselectedIcon = Icons.Outlined.Shield,
        testTag = "nav_tab_setup",
    ),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PowerRescueTheme(darkTheme = true) {
                PowerRescueApp()
            }
        }
    }
}

@Composable
private fun PowerRescueApp(
    viewModel: PowerRescueViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val resources = LocalResources.current
    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by rememberSaveable { mutableStateOf(AppDestination.STATUS) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.onNotificationPermissionResult(granted)
    }

    // Refresh live AccessibilityService binding, overlay, battery, and notification states on resume.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshLiveStatus()
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is UiMessageEvent.Snackbar -> {
                    snackbarHostState.showSnackbar(resources.getString(event.messageResId))
                }
                UiMessageEvent.RequestNotificationPermission -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        viewModel.onNotificationPermissionResult(true)
                    }
                }
            }
        }
    }

    if (currentTab != AppDestination.STATUS) {
        BackHandler { currentTab = AppDestination.STATUS }
    }

    if (uiState.showAccessibilityDisclosure) {
        AccessibilityDisclosureDialog(
            onConfirm = viewModel::confirmAccessibilityDisclosure,
            onDismiss = viewModel::dismissAccessibilityDisclosure,
        )
    }

    val semantic = LocalSemanticColors.current

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp,
                    ) {
                        AppDestination.entries.forEach { dest ->
                            val selected = currentTab == dest
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = dest },
                                modifier = Modifier.testTag(dest.testTag),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = { Text(text = stringResource(dest.labelRes)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = semantic.active,
                                    selectedTextColor = semantic.active,
                                    indicatorColor = semantic.activeContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavRail) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        Spacer(Modifier.weight(1f))
                        AppDestination.entries.forEach { dest ->
                            val selected = currentTab == dest
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = dest },
                                modifier = Modifier.testTag(dest.testTag),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = { Text(text = stringResource(dest.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = semantic.active,
                                    selectedTextColor = semantic.active,
                                    indicatorColor = semantic.activeContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                            )
                        }
                        Spacer(Modifier.weight(1f))
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Box(modifier = Modifier.widthIn(max = 680.dp).fillMaxSize()) {
                        when (currentTab) {
                            AppDestination.STATUS -> StatusDashboardScreen(
                                uiState = uiState,
                                onTestLock = viewModel::testLockScreen,
                                onTestPowerMenu = viewModel::testPowerMenu,
                                onEnableService = viewModel::requestOpenAccessibilitySettings,
                                onToggleNotification = viewModel::setPersistentNotificationEnabled,
                                onToggleFloatingPill = viewModel::setFloatingPillEnabled,
                                onOpenTriggers = { currentTab = AppDestination.TRIGGERS },
                                onOpenSetup = { currentTab = AppDestination.SETUP },
                            )

                            AppDestination.TRIGGERS -> TriggersScreen(
                                uiState = uiState,
                                onDoublePressChanged = viewModel::setDoublePressEnabled,
                                onDoublePressTimeoutChanged = viewModel::setDoublePressTimeoutMs,
                                onLongPressChanged = viewModel::setLongPressEnabled,
                                onLongPressDurationChanged = viewModel::setLongPressDurationMs,
                                onVolumeComboChanged = viewModel::setVolumeComboEnabled,
                                onHapticChanged = viewModel::setHapticFeedbackEnabled,
                                onTestHaptic = viewModel::testHapticPulse,
                                onTileModeChanged = viewModel::setTileOpensPowerMenu,
                                onPersistentNotifChanged = viewModel::setPersistentNotificationEnabled,
                                onFloatingPillChanged = viewModel::setFloatingPillEnabled,
                                onPillOpacityChanged = viewModel::setFloatingPillOpacity,
                                onPillSizeChanged = viewModel::setFloatingPillSizeDp,
                                onGrantOverlay = viewModel::openOverlaySettings,
                            )

                            AppDestination.SETUP -> SetupChecklistScreen(
                                uiState = uiState,
                                onOpenAccessibility = viewModel::requestOpenAccessibilitySettings,
                                onOpenAppInfo = viewModel::openAppInfo,
                                onOpenAutostart = viewModel::openMiuiAutostart,
                                onOpenBatteryOpt = viewModel::openBatteryOptimization,
                                onOpenDisplaySettings = viewModel::openDisplaySettings,
                                onOpenBatterySettings = viewModel::openBatterySettings,
                                onToggleAutostartDone = viewModel::toggleAutostartDone,
                                onToggleRecentsDone = viewModel::toggleRecentsDone,
                                onToggleWakeDone = viewModel::toggleWakeDone,
                            )
                        }
                    }
                }
            }
        }
    }
}
