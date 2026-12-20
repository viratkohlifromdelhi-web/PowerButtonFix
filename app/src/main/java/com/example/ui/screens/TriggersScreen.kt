package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeDown
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.outlined.BubbleChart
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.ViewCompact
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PowerRescueSettings
import com.example.ui.PowerRescueUiState
import com.example.ui.components.LabeledSwitchRow
import com.example.ui.components.PrecisionSliderBlock
import com.example.ui.components.SectionHeader
import com.example.ui.components.UtilityCard
import com.example.ui.components.snapToStep
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.theme.MonoBadgeStyle
import kotlin.math.roundToInt

@Composable
fun TriggersScreen(
    uiState: PowerRescueUiState,
    onDoublePressChanged: (Boolean) -> Unit,
    onDoublePressTimeoutChanged: (Int) -> Unit,
    onLongPressChanged: (Boolean) -> Unit,
    onLongPressDurationChanged: (Int) -> Unit,
    onVolumeComboChanged: (Boolean) -> Unit,
    onHapticChanged: (Boolean) -> Unit,
    onTestHaptic: () -> Unit,
    onTileModeChanged: (Boolean) -> Unit,
    onPersistentNotifChanged: (Boolean) -> Unit,
    onFloatingPillChanged: (Boolean) -> Unit,
    onPillOpacityChanged: (Float) -> Unit,
    onPillSizeChanged: (Int) -> Unit,
    onGrantOverlay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val settings = uiState.settings
    val semantic = LocalSemanticColors.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text(
                text = stringResource(R.string.section_volume_triggers),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(10.dp))
            GestureSummaryRow(settings = settings)
        }

        item {
            UtilityCard {
                SectionHeader(
                    title = stringResource(R.string.section_volume_triggers),
                    icon = Icons.Outlined.TouchApp,
                )
                Spacer(Modifier.height(10.dp))

                // Double-Press Volume Down
                LabeledSwitchRow(
                    title = stringResource(R.string.trigger_double_press_title),
                    subtitle = stringResource(R.string.trigger_double_press_desc),
                    checked = settings.doublePressEnabled,
                    onCheckedChange = onDoublePressChanged,
                    testTag = "switch_double_press",
                    icon = Icons.AutoMirrored.Outlined.VolumeDown,
                    iconTint = semantic.active,
                )
                AnimatedVisibility(visible = settings.doublePressEnabled) {
                    Column {
                        Spacer(Modifier.height(4.dp))
                        PrecisionSliderBlock(
                            label = stringResource(R.string.trigger_double_press_window),
                            valueText = "${settings.doublePressTimeoutMs} ms",
                            value = settings.doublePressTimeoutMs.toFloat(),
                            valueRange = PowerRescueSettings.MIN_DOUBLE_PRESS_MS.toFloat()..
                                PowerRescueSettings.MAX_DOUBLE_PRESS_MS.toFloat(),
                            minLabel = "${PowerRescueSettings.MIN_DOUBLE_PRESS_MS} ms",
                            maxLabel = "${PowerRescueSettings.MAX_DOUBLE_PRESS_MS} ms",
                            onValueChange = { raw ->
                                onDoublePressTimeoutChanged(snapToStep(raw, 10))
                            },
                            testTag = "slider_double_press_timeout",
                        )
                    }
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(vertical = 10.dp),
                )

                // Long-Press Volume Down
                LabeledSwitchRow(
                    title = stringResource(R.string.trigger_long_press_title),
                    subtitle = stringResource(R.string.trigger_long_press_desc),
                    checked = settings.longPressEnabled,
                    onCheckedChange = onLongPressChanged,
                    testTag = "switch_long_press",
                    icon = Icons.Filled.PowerSettingsNew,
                    iconTint = semantic.caution,
                )
                AnimatedVisibility(visible = settings.longPressEnabled) {
                    Column {
                        Spacer(Modifier.height(4.dp))
                        PrecisionSliderBlock(
                            label = stringResource(R.string.trigger_long_press_duration),
                            valueText = "${settings.longPressDurationMs} ms",
                            value = settings.longPressDurationMs.toFloat(),
                            valueRange = PowerRescueSettings.MIN_LONG_PRESS_MS.toFloat()..
                                PowerRescueSettings.MAX_LONG_PRESS_MS.toFloat(),
                            minLabel = "${PowerRescueSettings.MIN_LONG_PRESS_MS} ms",
                            maxLabel = "${PowerRescueSettings.MAX_LONG_PRESS_MS} ms",
                            onValueChange = { raw ->
                                onLongPressDurationChanged(snapToStep(raw, 25))
                            },
                            testTag = "slider_long_press_duration",
                        )
                    }
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(vertical = 10.dp),
                )

                // Optional Zero-Delay Combo Mode
                LabeledSwitchRow(
                    title = stringResource(R.string.trigger_combo_title),
                    subtitle = stringResource(R.string.trigger_combo_desc),
                    checked = settings.volumeComboEnabled,
                    onCheckedChange = onVolumeComboChanged,
                    testTag = "switch_volume_combo",
                    icon = Icons.AutoMirrored.Outlined.VolumeUp,
                    iconTint = semantic.info,
                )

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(vertical = 10.dp),
                )

                // Haptic Confirmation
                LabeledSwitchRow(
                    title = stringResource(R.string.trigger_haptic_title),
                    subtitle = stringResource(R.string.trigger_haptic_desc),
                    checked = settings.hapticFeedbackEnabled,
                    onCheckedChange = onHapticChanged,
                    testTag = "switch_haptic_feedback",
                    icon = Icons.Outlined.Vibration,
                    iconTint = semantic.active,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = stringResource(R.string.trigger_passthrough_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = onTestHaptic,
                        modifier = Modifier.testTag("test_haptic_button"),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.trigger_haptic_test),
                            style = MonoBadgeStyle,
                        )
                    }
                }
            }
        }

        item {
            UtilityCard {
                SectionHeader(
                    title = stringResource(R.string.section_backup_controls),
                    icon = Icons.Outlined.ViewCompact,
                )
                Spacer(Modifier.height(12.dp))

                Text(
                    text = stringResource(R.string.control_tile_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.control_tile_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))

                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tile_mode_segmented_row"),
                ) {
                    SegmentedButton(
                        selected = !settings.tileOpensPowerMenu,
                        onClick = { onTileModeChanged(false) },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        modifier = Modifier.testTag("tile_mode_lock_button"),
                        icon = {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                    ) {
                        Text(text = stringResource(R.string.control_tile_lock))
                    }
                    SegmentedButton(
                        selected = settings.tileOpensPowerMenu,
                        onClick = { onTileModeChanged(true) },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        modifier = Modifier.testTag("tile_mode_power_menu_button"),
                        icon = {
                            Icon(
                                imageVector = Icons.Filled.PowerSettingsNew,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                    ) {
                        Text(text = stringResource(R.string.control_tile_power_menu))
                    }
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(vertical = 12.dp),
                )

                LabeledSwitchRow(
                    title = stringResource(R.string.control_notif_title),
                    subtitle = stringResource(R.string.control_notif_desc),
                    checked = settings.persistentNotificationEnabled,
                    onCheckedChange = onPersistentNotifChanged,
                    testTag = "switch_persistent_notif",
                    icon = Icons.Outlined.NotificationsActive,
                )

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(vertical = 12.dp),
                )

                LabeledSwitchRow(
                    title = stringResource(R.string.control_pill_title),
                    subtitle = stringResource(R.string.control_pill_desc),
                    checked = settings.floatingPillEnabled && uiState.hasOverlayPermission,
                    onCheckedChange = onFloatingPillChanged,
                    testTag = "switch_floating_pill",
                    icon = Icons.Outlined.BubbleChart,
                    iconTint = semantic.info,
                )

                if (!uiState.hasOverlayPermission) {
                    Spacer(Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = semantic.cautionContainer,
                        border = BorderStroke(1.dp, semantic.caution.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(R.string.control_pill_permission_needed),
                                style = MaterialTheme.typography.bodySmall,
                                color = semantic.onCautionContainer,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedButton(
                                onClick = onGrantOverlay,
                                modifier = Modifier.testTag("grant_overlay_button"),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, semantic.caution),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = semantic.caution,
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            ) {
                                Text(text = stringResource(R.string.control_pill_grant))
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                FloatingPillPreviewStage(
                    opacity = settings.floatingPillOpacity,
                    sizeDp = settings.floatingPillSizeDp,
                )

                Spacer(Modifier.height(10.dp))
                PrecisionSliderBlock(
                    label = stringResource(R.string.control_pill_opacity),
                    valueText = "${(settings.floatingPillOpacity * 100).roundToInt()}%",
                    value = settings.floatingPillOpacity,
                    valueRange = PowerRescueSettings.MIN_PILL_OPACITY..
                        PowerRescueSettings.MAX_PILL_OPACITY,
                    minLabel = "20%",
                    maxLabel = "90%",
                    onValueChange = onPillOpacityChanged,
                    testTag = "slider_pill_opacity",
                )

                Spacer(Modifier.height(10.dp))
                PrecisionSliderBlock(
                    label = stringResource(R.string.control_pill_size),
                    valueText = "${settings.floatingPillSizeDp} dp",
                    value = settings.floatingPillSizeDp.toFloat(),
                    valueRange = PowerRescueSettings.MIN_PILL_SIZE_DP.toFloat()..
                        PowerRescueSettings.MAX_PILL_SIZE_DP.toFloat(),
                    minLabel = "${PowerRescueSettings.MIN_PILL_SIZE_DP} dp",
                    maxLabel = "${PowerRescueSettings.MAX_PILL_SIZE_DP} dp",
                    onValueChange = { raw ->
                        onPillSizeChanged(snapToStep(raw, 2))
                    },
                    testTag = "slider_pill_size",
                )
            }
        }

        item { Spacer(Modifier.height(8.dp)) }
    }
}

@Composable
private fun GestureSummaryRow(settings: PowerRescueSettings) {
    val semantic = LocalSemanticColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        GestureChip(
            keyLabel = "VOL− ×2",
            actionLabel = "Lock",
            active = settings.doublePressEnabled,
            accent = semantic.active,
            modifier = Modifier.weight(1f),
        )
        GestureChip(
            keyLabel = "VOL− HOLD",
            actionLabel = "Menu",
            active = settings.longPressEnabled,
            accent = semantic.caution,
            modifier = Modifier.weight(1f),
        )
        GestureChip(
            keyLabel = "VOL+ / −",
            actionLabel = "Combo",
            active = settings.volumeComboEnabled,
            accent = semantic.info,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun GestureChip(
    keyLabel: String,
    actionLabel: String,
    active: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalSemanticColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = if (active) accent.copy(alpha = 0.14f) else semantic.subtleSurface.copy(alpha = 0.55f),
        border = BorderStroke(
            width = 1.dp,
            color = if (active) accent.copy(alpha = 0.45f) else semantic.cardBorder,
        ),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = keyLabel,
                style = MonoBadgeStyle,
                color = if (active) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelMedium,
                color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun FloatingPillPreviewStage(
    opacity: Float,
    sizeDp: Int,
) {
    val semantic = LocalSemanticColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(98.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.background)
            .border(1.dp, semantic.cardBorder, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp),
    ) {
        Text(
            text = stringResource(R.string.control_pill_preview_label).uppercase(),
            style = MonoBadgeStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(top = 10.dp),
        )
        Text(
            text = "Edge-snapping · Tap Lock / Hold Menu",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(bottom = 12.dp),
        )
        // Simulated right edge floating pill
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .size(sizeDp.dp)
                .alpha(opacity)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(2.dp, semantic.active, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.PowerSettingsNew,
                contentDescription = stringResource(R.string.cd_floating_pill_preview),
                tint = semantic.active,
                modifier = Modifier.size((sizeDp * 0.48f).dp),
            )
        }
    }
}
