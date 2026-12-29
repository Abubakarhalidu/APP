package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.RadioConstants
import com.example.model.SleepTimerState
import com.example.ui.theme.AlabasterInk
import com.example.ui.theme.ArewaGold
import com.example.ui.theme.BroadcastEmerald
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MutedSteel
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.RadiantAmber
import com.example.ui.theme.SlateCard
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleepTimerSheet(
    sleepTimer: SleepTimerState,
    smoothFadeOut: Boolean,
    onSelectMinutes: (Int) -> Unit,
    onExtend5Min: () -> Unit,
    onCancel: () -> Unit,
    onToggleFadeOut: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var customMinutes by remember(sleepTimer.lastSelectedMinutes) {
        mutableFloatStateOf(sleepTimer.lastSelectedMinutes.coerceIn(5, 180).toFloat())
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CarbonSurface,
        contentColor = AlabasterInk,
        dragHandle = {
            Surface(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .size(width = 36.dp, height = 4.dp),
                shape = RoundedCornerShape(2.dp),
                color = HairlineBorder,
            ) {}
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ArewaGold.copy(alpha = 0.16f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bedtime,
                        contentDescription = null,
                        tint = ArewaGold,
                        modifier = Modifier
                            .padding(10.dp)
                            .size(22.dp),
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.sleep_timer_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = AlabasterInk,
                    )
                    Text(
                        text = stringResource(R.string.sleep_timer_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSteel,
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Active countdown ring
            AnimatedVisibility(
                visible = sleepTimer.isActive,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 20.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(148.dp),
                    ) {
                        Canvas(modifier = Modifier.size(148.dp)) {
                            val stroke = 10.dp.toPx()
                            val inset = stroke / 2f
                            val arcSize = Size(size.width - stroke, size.height - stroke)
                            drawArc(
                                color = ElevatedSlate,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = stroke, cap = StrokeCap.Round),
                            )
                            drawArc(
                                color = ArewaGold,
                                startAngle = -90f,
                                sweepAngle = 360f * sleepTimer.progress,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = stroke, cap = StrokeCap.Round),
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = sleepTimer.formattedCountdown(),
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = MaterialTheme.typography.labelMedium.fontFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = RadiantAmber,
                                modifier = Modifier.testTag("sleep_timer_countdown"),
                            )
                            Text(
                                text = "REMAINING",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedSteel,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        OutlinedButton(
                            onClick = onExtend5Min,
                            border = BorderStroke(1.dp, BroadcastEmerald.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("sleep_timer_extend_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = BroadcastEmerald,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.sleep_timer_add_5m),
                                color = BroadcastEmerald,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                        OutlinedButton(
                            onClick = onCancel,
                            border = BorderStroke(1.dp, HairlineBorder),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("sleep_timer_cancel_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = null,
                                tint = MutedSteel,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.sleep_timer_cancel),
                                color = AlabasterInk,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }

            // Preset intervals grid (2 rows of 3)
            Text(
                text = "QUICK INTERVALS",
                style = MaterialTheme.typography.labelSmall,
                color = MutedSteel,
            )
            Spacer(modifier = Modifier.height(10.dp))

            val rows = RadioConstants.SLEEP_TIMER_PRESETS_MINUTES.chunked(3)
            rows.forEach { rowPresets ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                ) {
                    rowPresets.forEach { minutes ->
                        val isSelected = sleepTimer.isActive && sleepTimer.totalSeconds == minutes * 60L
                        Surface(
                            onClick = { onSelectMinutes(minutes) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) ArewaGold else SlateCard,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isSelected) ArewaGold else HairlineBorder,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("sleep_preset_${minutes}m"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = stringResource(R.string.sleep_timer_minutes_label, minutes),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isSelected) ObsidianBg else AlabasterInk,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Custom slider duration
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SlateCard,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = stringResource(R.string.sleep_timer_custom),
                            style = MaterialTheme.typography.titleMedium,
                            color = AlabasterInk,
                        )
                        Text(
                            text = "${customMinutes.roundToInt()} min",
                            style = MaterialTheme.typography.labelMedium,
                            color = ArewaGold,
                        )
                    }
                    Slider(
                        value = customMinutes,
                        onValueChange = { customMinutes = it },
                        valueRange = 5f..180f,
                        steps = 34,
                        colors = SliderDefaults.colors(
                            thumbColor = ArewaGold,
                            activeTrackColor = ArewaGold,
                            inactiveTrackColor = ElevatedSlate,
                        ),
                        modifier = Modifier.testTag("sleep_timer_custom_slider"),
                    )
                    Button(
                        onClick = { onSelectMinutes(customMinutes.roundToInt()) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ArewaGold,
                            contentColor = ObsidianBg,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("sleep_timer_start_custom"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PowerSettingsNew,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Set ${customMinutes.roundToInt()} min Timer",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Smooth 3s fade-out switch
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_fadeout_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = AlabasterInk,
                    )
                    Text(
                        text = stringResource(R.string.settings_fadeout_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSteel,
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = smoothFadeOut,
                    onCheckedChange = onToggleFadeOut,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = ObsidianBg,
                        checkedTrackColor = BroadcastEmerald,
                        uncheckedThumbColor = MutedSteel,
                        uncheckedTrackColor = ElevatedSlate,
                    ),
                    modifier = Modifier.testTag("sleep_timer_fadeout_switch"),
                )
            }
        }
    }
}
