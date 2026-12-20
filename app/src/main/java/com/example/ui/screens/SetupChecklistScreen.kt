package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.AlarmOn
import androidx.compose.material.icons.outlined.BatterySaver
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.SettingsAccessibility
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.PowerRescueUiState
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.UtilityCard
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.theme.MonoReadoutStyle

@Composable
fun SetupChecklistScreen(
    uiState: PowerRescueUiState,
    onOpenAccessibility: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onOpenAutostart: () -> Unit,
    onOpenBatteryOpt: () -> Unit,
    onOpenDisplaySettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onToggleAutostartDone: () -> Unit,
    onToggleRecentsDone: () -> Unit,
    onToggleWakeDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalSemanticColors.current
    var showRestrictedNote by remember { mutableStateOf(!uiState.isServiceBound) }

    val completed = uiState.completedChecklistCount
    val total = uiState.totalChecklistCount
    val progress = (completed.toFloat() / total.coerceAtLeast(1)).coerceIn(0f, 1f)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            UtilityCard(
                borderColor = if (completed >= total) {
                    semantic.active.copy(alpha = 0.45f)
                } else {
                    semantic.caution.copy(alpha = 0.35f)
                },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.setup_header_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (completed >= total) semantic.activeContainer else semantic.cautionContainer,
                    ) {
                        Text(
                            text = "$completed / $total",
                            style = MonoReadoutStyle,
                            color = if (completed >= total) semantic.active else semantic.caution,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.setup_header_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = if (completed >= total) semantic.active else semantic.caution,
                    trackColor = semantic.subtleSurface,
                    strokeCap = StrokeCap.Round,
                )
            }
        }

        // Step 1: Accessibility Service + Expandable Android 13 Restricted Setting Note
        item {
            ChecklistCard(
                icon = Icons.Outlined.SettingsAccessibility,
                title = stringResource(R.string.checklist_a11y_title),
                description = stringResource(R.string.checklist_a11y_desc),
                isDone = uiState.isServiceBound,
                onToggleManual = null,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = onOpenAccessibility,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("checklist_open_accessibility_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (uiState.isServiceBound) {
                                semantic.subtleSurface
                            } else {
                                semantic.active
                            },
                            contentColor = if (uiState.isServiceBound) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onPrimary
                            },
                        ),
                    ) {
                        Text(text = stringResource(R.string.checklist_a11y_action))
                    }
                    OutlinedButton(
                        onClick = onOpenAppInfo,
                        modifier = Modifier.testTag("checklist_open_app_info_button"),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text(text = stringResource(R.string.checklist_a11y_open_app_info))
                    }
                }

                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = semantic.cautionContainer.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, semantic.caution.copy(alpha = 0.30f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showRestrictedNote = !showRestrictedNote }
                        .testTag("checklist_restricted_note_toggle"),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.WarningAmber,
                                    contentDescription = null,
                                    tint = semantic.caution,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = stringResource(R.string.checklist_a11y_note_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = semantic.onCautionContainer,
                                )
                            }
                            Icon(
                                imageVector = if (showRestrictedNote) {
                                    Icons.Filled.ExpandLess
                                } else {
                                    Icons.Filled.ExpandMore
                                },
                                contentDescription = stringResource(R.string.cd_expand_note),
                                tint = semantic.caution,
                            )
                        }
                        AnimatedVisibility(visible = showRestrictedNote) {
                            Text(
                                text = stringResource(R.string.checklist_a11y_note_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = semantic.onCautionContainer.copy(alpha = 0.9f),
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        }
                    }
                }
            }
        }

        // Step 2: MIUI Autostart
        item {
            ChecklistCard(
                icon = Icons.Outlined.PlayCircleOutline,
                title = stringResource(R.string.checklist_autostart_title),
                description = stringResource(R.string.checklist_autostart_desc),
                isDone = uiState.settings.checklistAutostartDone,
                onToggleManual = onToggleAutostartDone,
                checkTestTag = "checklist_autostart_check",
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onOpenAutostart,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("checklist_open_autostart_button"),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text(text = stringResource(R.string.checklist_autostart_action))
                    }
                    TextButton(
                        onClick = onToggleAutostartDone,
                        modifier = Modifier.testTag("checklist_mark_autostart_done_button"),
                    ) {
                        Text(
                            text = if (uiState.settings.checklistAutostartDone) {
                                stringResource(R.string.setup_step_badge_done)
                            } else {
                                stringResource(R.string.checklist_recents_mark_done)
                            },
                        )
                    }
                }
            }
        }

        // Step 3: Battery Saver: No Restrictions
        item {
            ChecklistCard(
                icon = Icons.Outlined.BatterySaver,
                title = stringResource(R.string.checklist_battery_title),
                description = stringResource(R.string.checklist_battery_desc),
                isDone = uiState.isBatteryUnrestricted,
                onToggleManual = null,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onOpenBatteryOpt,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("checklist_open_battery_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (uiState.isBatteryUnrestricted) {
                                semantic.subtleSurface
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            contentColor = if (uiState.isBatteryUnrestricted) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onPrimary
                            },
                        ),
                    ) {
                        Text(text = stringResource(R.string.checklist_battery_action))
                    }
                    OutlinedButton(
                        onClick = onOpenAppInfo,
                        modifier = Modifier.testTag("checklist_battery_app_info_button"),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text(text = stringResource(R.string.checklist_a11y_open_app_info))
                    }
                }
            }
        }

        // Step 4: Lock App in Recents
        item {
            ChecklistCard(
                icon = Icons.Outlined.Lock,
                title = stringResource(R.string.checklist_recents_title),
                description = stringResource(R.string.checklist_recents_desc),
                isDone = uiState.settings.checklistRecentsDone,
                onToggleManual = onToggleRecentsDone,
                checkTestTag = "checklist_recents_check",
            ) {
                OutlinedButton(
                    onClick = onToggleRecentsDone,
                    modifier = Modifier.testTag("checklist_recents_done_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.dp,
                        if (uiState.settings.checklistRecentsDone) semantic.active else semantic.cardBorder,
                    ),
                ) {
                    Text(
                        text = stringResource(
                            if (uiState.settings.checklistRecentsDone) {
                                R.string.checklist_recents_done
                            } else {
                                R.string.checklist_recents_mark_done
                            },
                        ),
                        color = if (uiState.settings.checklistRecentsDone) {
                            semantic.active
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    )
                }
            }
        }

        // Step 5: Wake & Anti-Shutdown Safeguards
        item {
            ChecklistCard(
                icon = Icons.Outlined.AlarmOn,
                title = stringResource(R.string.checklist_wake_title),
                description = stringResource(R.string.checklist_wake_desc),
                isDone = uiState.settings.checklistWakeDone,
                onToggleManual = onToggleWakeDone,
                checkTestTag = "checklist_wake_check",
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onOpenDisplaySettings,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("checklist_open_display_button"),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.checklist_wake_display_action),
                            maxLines = 1,
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenBatterySettings,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("checklist_open_schedule_button"),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.checklist_wake_battery_action),
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(8.dp)) }
    }
}

@Composable
private fun ChecklistCard(
    icon: ImageVector,
    title: String,
    description: String,
    isDone: Boolean,
    onToggleManual: (() -> Unit)?,
    checkTestTag: String? = null,
    actions: @Composable () -> Unit,
) {
    val semantic = LocalSemanticColors.current
    val borderColor = if (isDone) semantic.active.copy(alpha = 0.4f) else semantic.cardBorder

    UtilityCard(borderColor = borderColor) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isDone) semantic.activeContainer else semantic.subtleSurface),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isDone) semantic.active else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(4.dp))
                    StatusPillBadge(
                        label = stringResource(
                            if (isDone) R.string.setup_step_badge_done else R.string.setup_step_badge_action,
                        ),
                        accentColor = if (isDone) semantic.active else semantic.caution,
                        containerColor = if (isDone) semantic.activeContainer else semantic.cautionContainer,
                    )
                }
            }
            if (onToggleManual != null) {
                IconButton(
                    onClick = onToggleManual,
                    modifier = if (checkTestTag != null) Modifier.testTag(checkTestTag) else Modifier,
                ) {
                    Icon(
                        imageVector = if (isDone) Icons.Filled.CheckCircle else Icons.Outlined.Circle,
                        contentDescription = stringResource(R.string.cd_check_step),
                        tint = if (isDone) semantic.active else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp),
                    )
                }
            } else if (isDone) {
                Box(
                    modifier = Modifier.size(48.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = stringResource(R.string.setup_step_badge_done),
                        tint = semantic.active,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))
        actions()
    }
}
