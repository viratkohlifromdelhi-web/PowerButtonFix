package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.BubbleChart
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.SettingsAccessibility
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.ViewCompact
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.TriggerAction
import com.example.data.TriggerLogEntry
import com.example.data.TriggerSource
import com.example.ui.PowerRescueUiState
import com.example.ui.components.LabeledSwitchRow
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.UtilityCard
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.theme.MonoBadgeStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun StatusDashboardScreen(
    uiState: PowerRescueUiState,
    onTestLock: () -> Unit,
    onTestPowerMenu: () -> Unit,
    onEnableService: () -> Unit,
    onToggleNotification: (Boolean) -> Unit,
    onToggleFloatingPill: (Boolean) -> Unit,
    onOpenTriggers: () -> Unit,
    onOpenSetup: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalSemanticColors.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            BrandHeaderRow()
        }

        item {
            LiveStatusHeroCard(
                uiState = uiState,
                onTestLock = onTestLock,
                onTestPowerMenu = onTestPowerMenu,
                onEnableService = onEnableService,
            )
        }

        item {
            UtilityCard {
                SectionHeader(
                    title = stringResource(R.string.backup_strip_title),
                    icon = Icons.Outlined.Tune,
                    trailing = {
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onOpenTriggers)
                                .testTag("dashboard_customize_triggers_button"),
                            color = semantic.subtleSurface,
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(R.string.nav_triggers),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    },
                )
                Spacer(Modifier.height(10.dp))

                LabeledSwitchRow(
                    title = stringResource(R.string.control_notif_title),
                    subtitle = stringResource(R.string.control_notif_desc),
                    checked = uiState.settings.persistentNotificationEnabled,
                    onCheckedChange = onToggleNotification,
                    testTag = "dashboard_persistent_notif_switch",
                    icon = Icons.Outlined.NotificationsActive,
                )
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(vertical = 4.dp),
                )
                LabeledSwitchRow(
                    title = stringResource(R.string.control_pill_title),
                    subtitle = if (uiState.hasOverlayPermission) {
                        stringResource(R.string.control_pill_desc)
                    } else {
                        stringResource(R.string.control_pill_permission_needed)
                    },
                    checked = uiState.settings.floatingPillEnabled && uiState.hasOverlayPermission,
                    onCheckedChange = onToggleFloatingPill,
                    testTag = "dashboard_floating_pill_switch",
                    icon = Icons.Outlined.BubbleChart,
                    iconTint = semantic.info,
                )
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(vertical = 4.dp),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, start = 4.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ViewCompact,
                            contentDescription = null,
                            tint = semantic.caution,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = stringResource(R.string.control_tile_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    StatusPillBadge(
                        label = stringResource(
                            if (uiState.settings.tileOpensPowerMenu) {
                                R.string.control_tile_power_menu
                            } else {
                                R.string.control_tile_lock
                            },
                        ),
                        accentColor = semantic.caution,
                        containerColor = semantic.cautionContainer,
                        showDot = false,
                    )
                }
            }
        }

        item {
            MiuiReadinessSummaryCard(
                completed = uiState.completedChecklistCount,
                total = uiState.totalChecklistCount,
                onClick = onOpenSetup,
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Fingerprint,
                    contentDescription = null,
                    tint = semantic.active,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = stringResource(R.string.fingerprint_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item { Spacer(Modifier.height(8.dp)) }
    }
}

@Composable
private fun BrandHeaderRow() {
    val semantic = LocalSemanticColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = stringResource(R.string.app_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        StatusPillBadge(
            label = stringResource(R.string.app_offline_badge),
            accentColor = semantic.info,
            containerColor = semantic.infoContainer,
            showDot = false,
        )
    }
}

@Composable
private fun LiveStatusHeroCard(
    uiState: PowerRescueUiState,
    onTestLock: () -> Unit,
    onTestPowerMenu: () -> Unit,
    onEnableService: () -> Unit,
) {
    val semantic = LocalSemanticColors.current
    val isActive = uiState.isServiceBound
    val isEnabledNotBound = !isActive && uiState.isServiceEnabledInSettings

    val accentColor by animateColorAsState(
        targetValue = when {
            isActive -> semantic.active
            isEnabledNotBound -> semantic.caution
            else -> semantic.danger
        },
        label = "statusAccent",
    )
    val accentContainer by animateColorAsState(
        targetValue = when {
            isActive -> semantic.activeContainer
            isEnabledNotBound -> semantic.cautionContainer
            else -> semantic.dangerContainer
        },
        label = "statusContainer",
    )

    val statusCd = stringResource(R.string.cd_status_indicator)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.45f)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.18f),
                            Color.Transparent,
                        ),
                        center = Offset(220f, 90f),
                        radius = 520f,
                    ),
                )
                .padding(20.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    PowerBeaconRing(
                        active = isActive,
                        accentColor = accentColor,
                        modifier = Modifier
                            .size(72.dp)
                            .semantics { contentDescription = statusCd },
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        val platformLocale = LocalLocale.current.platformLocale
                        StatusPillBadge(
                            label = if (isActive) {
                                stringResource(R.string.status_active_title).uppercase(platformLocale)
                            } else {
                                stringResource(R.string.status_stopped_title).uppercase(platformLocale)
                            },
                            accentColor = accentColor,
                            containerColor = accentContainer,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = when {
                                isActive -> stringResource(R.string.status_active_subtitle)
                                isEnabledNotBound -> stringResource(R.string.status_enabled_not_bound)
                                else -> stringResource(R.string.status_stopped_subtitle)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (!isActive) {
                    Button(
                        onClick = onEnableService,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("hero_enable_service_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = semantic.active,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SettingsAccessibility,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.action_enable_service),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = onTestLock,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("test_lock_screen_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isActive) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                semantic.subtleSurface
                            },
                            contentColor = if (isActive) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_test_lock),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                        )
                    }

                    OutlinedButton(
                        onClick = onTestPowerMenu,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("test_power_menu_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, semantic.caution.copy(alpha = 0.55f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PowerSettingsNew,
                            contentDescription = null,
                            tint = semantic.caution,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_test_power_menu),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                        )
                    }
                }

                LastTriggerTelemetryChip(lastTrigger = uiState.lastTrigger)
            }
        }
    }
}

@Composable
private fun PowerBeaconRing(
    active: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "beaconPulse")
    val pulseProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulseProgress",
    )

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val baseRadius = size.minDimension * 0.36f
            if (active) {
                val outerRadius = baseRadius + (size.minDimension * 0.14f) * pulseProgress
                drawCircle(
                    color = accentColor.copy(alpha = (1f - pulseProgress) * 0.42f),
                    radius = outerRadius,
                    center = center,
                    style = Stroke(width = 2.dp.toPx()),
                )
            }
            drawCircle(
                color = accentColor.copy(alpha = 0.14f),
                radius = baseRadius,
                center = center,
            )
            drawCircle(
                color = accentColor,
                radius = baseRadius,
                center = center,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
            )
        }
        Icon(
            imageVector = Icons.Filled.PowerSettingsNew,
            contentDescription = stringResource(R.string.cd_power_icon),
            tint = accentColor,
            modifier = Modifier.size(26.dp),
        )
    }
}

@Composable
private fun LastTriggerTelemetryChip(lastTrigger: TriggerLogEntry?) {
    val semantic = LocalSemanticColors.current
    val timeText = remember(lastTrigger?.timestampMs) {
        lastTrigger?.let {
            SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(it.timestampMs))
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = semantic.subtleSurface.copy(alpha = 0.65f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.History,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            if (lastTrigger == null) {
                Text(
                    text = stringResource(R.string.last_trigger_none),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                val actionLabel = stringResource(
                    if (lastTrigger.action == TriggerAction.LOCK_SCREEN) {
                        R.string.action_label_lock
                    } else {
                        R.string.action_label_power_menu
                    },
                )
                val sourceLabel = stringResource(
                    when (lastTrigger.source) {
                        TriggerSource.DOUBLE_VOL_DOWN -> R.string.trigger_src_double_vol
                        TriggerSource.LONG_VOL_DOWN -> R.string.trigger_src_long_vol
                        TriggerSource.COMBO_VOL -> R.string.trigger_src_combo_vol
                        TriggerSource.QUICK_TILE -> R.string.trigger_src_tile
                        TriggerSource.NOTIFICATION -> R.string.trigger_src_notification
                        TriggerSource.FLOATING_PILL -> R.string.trigger_src_pill
                        TriggerSource.DASHBOARD_TEST -> R.string.trigger_src_test
                    },
                )
                Text(
                    text = "$actionLabel · $sourceLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = timeText.orEmpty(),
                    style = MonoBadgeStyle,
                    color = semantic.active,
                )
            }
        }
    }
}

@Composable
private fun MiuiReadinessSummaryCard(
    completed: Int,
    total: Int,
    onClick: () -> Unit,
) {
    val semantic = LocalSemanticColors.current
    val progress = (completed.toFloat() / total.coerceAtLeast(1)).coerceIn(0f, 1f)
    val allReady = completed >= total
    val accent = if (allReady) semantic.active else semantic.caution

    UtilityCard(
        modifier = Modifier
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick)
            .testTag("miui_readiness_card"),
        borderColor = accent.copy(alpha = 0.35f),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (allReady) semantic.activeContainer else semantic.cautionContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column {
                    Text(
                        text = stringResource(R.string.miui_readiness_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.miui_readiness_subtitle, completed, total),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = stringResource(R.string.miui_readiness_cta),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(12.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = accent,
            trackColor = semantic.subtleSurface,
            strokeCap = StrokeCap.Round,
        )
    }
}
