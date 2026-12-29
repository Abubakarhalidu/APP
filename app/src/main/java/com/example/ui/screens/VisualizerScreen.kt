package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.PlaybackStatus
import com.example.model.RadioConstants
import com.example.model.RadioUiState
import com.example.model.SpectrumFrame
import com.example.model.VisualizerStyle
import com.example.ui.components.SpectrumVisualizer
import com.example.ui.theme.AlabasterInk
import com.example.ui.theme.ArewaGold
import com.example.ui.theme.BroadcastEmerald
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MutedSteel
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.RadiantAmber
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SoftInk
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun VisualizerScreen(
    uiState: RadioUiState,
    spectrumFrame: SpectrumFrame,
    onSelectStyle: (VisualizerStyle) -> Unit,
    onToggleDimMode: (Boolean) -> Unit,
    onTogglePlayPause: () -> Unit,
    onOpenSleepSheet: () -> Unit,
    onExitFullscreen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onExitFullscreen() }

    val dimFactor = if (uiState.preferences.ambientDimMode) 0.52f else 1f
    val isHalo = uiState.preferences.visualizerStyle == VisualizerStyle.RADIAL_HALO

    var currentTime by remember { mutableStateOf(formatClock()) }
    LaunchedEffect(Unit) {
        while (true) {
            currentTime = formatClock()
            delay(15_000L)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        ObsidianBg,
                        if (uiState.preferences.ambientDimMode) ObsidianBg else CarbonSurface,
                        ObsidianBg,
                    )
                )
            ),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 14.dp),
        ) {
            // Top bar with clock, sleep timer pill, dim toggle, and back
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = currentTime,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = MaterialTheme.typography.labelMedium.fontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = AlabasterInk.copy(alpha = if (uiState.preferences.ambientDimMode) 0.65f else 1f),
                    )
                    Text(
                        text = "${RadioConstants.STATION_DISPLAY_TITLE} • ${uiState.programTitle}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSteel,
                        maxLines = 1,
                    )
                }

                if (uiState.sleepTimer.isActive) {
                    Surface(
                        onClick = onOpenSleepSheet,
                        shape = RoundedCornerShape(50.dp),
                        color = ArewaGold.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, ArewaGold.copy(alpha = 0.6f)),
                        modifier = Modifier.height(48.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bedtime,
                                contentDescription = null,
                                tint = ArewaGold,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = uiState.sleepTimer.formattedCountdown(),
                                style = MaterialTheme.typography.labelMedium,
                                color = RadiantAmber,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                }

                IconButton(
                    onClick = { onToggleDimMode(!uiState.preferences.ambientDimMode) },
                    modifier = Modifier.testTag("visualizer_dim_toggle"),
                ) {
                    Icon(
                        imageVector = if (uiState.preferences.ambientDimMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = stringResource(R.string.settings_ambient_dim_title),
                        tint = if (uiState.preferences.ambientDimMode) ArewaGold else SoftInk,
                    )
                }
                IconButton(
                    onClick = onExitFullscreen,
                    modifier = Modifier.testTag("visualizer_exit_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloseFullscreen,
                        contentDescription = stringResource(R.string.cd_exit_visualizer),
                        tint = SoftInk,
                    )
                }
            }

            // Immersive Spectrum Canvas
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 20.dp),
            ) {
                SpectrumVisualizer(
                    frame = spectrumFrame,
                    isPlaying = uiState.isPlaying,
                    isConnecting = uiState.status == PlaybackStatus.CONNECTING,
                    style = uiState.preferences.visualizerStyle,
                    dimFactor = dimFactor,
                )

                // Official station logo centered inside Radial Halo mode
                if (isHalo) {
                    val previewCover = if (LocalInspectionMode.current) painterResource(R.drawable.img_voa_logo) else null
                    AsyncImage(
                        model = R.drawable.img_voa_logo,
                        contentDescription = stringResource(R.string.cd_station_cover),
                        placeholder = previewCover,
                        error = previewCover,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(144.dp)
                            .alpha(dimFactor)
                            .clip(CircleShape)
                            .border(2.dp, ArewaGold.copy(alpha = 0.7f * dimFactor), CircleShape),
                    )
                }

                if (!uiState.isPlaying && uiState.status != PlaybackStatus.CONNECTING) {
                    Surface(
                        shape = RoundedCornerShape(50.dp),
                        color = CarbonSurface.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.align(Alignment.BottomCenter),
                    ) {
                        Text(
                            text = stringResource(R.string.viz_idle_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSteel,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                }
            }

            // Style Switcher Pills
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                listOf(
                    VisualizerStyle.BARS to R.string.viz_style_bars,
                    VisualizerStyle.MIRROR_WAVE to R.string.viz_style_mirror,
                    VisualizerStyle.LED_MATRIX to R.string.viz_style_matrix,
                    VisualizerStyle.RADIAL_HALO to R.string.viz_style_radial,
                ).forEach { (style, labelRes) ->
                    val selected = uiState.preferences.visualizerStyle == style
                    Surface(
                        onClick = { onSelectStyle(style) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) ArewaGold else SlateCard,
                        border = BorderStroke(1.dp, if (selected) ArewaGold else HairlineBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("full_viz_style_${style.id}"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = stringResource(labelRes),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) ObsidianBg else SoftInk,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Compact bottom transport bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Surface(
                    onClick = onOpenSleepSheet,
                    shape = RoundedCornerShape(14.dp),
                    color = SlateCard,
                    border = BorderStroke(1.dp, if (uiState.sleepTimer.isActive) ArewaGold else HairlineBorder),
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("full_viz_sleep_button"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bedtime,
                            contentDescription = stringResource(R.string.cd_sleep_timer),
                            tint = if (uiState.sleepTimer.isActive) ArewaGold else SoftInk,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (uiState.sleepTimer.isActive) {
                                uiState.sleepTimer.formattedCountdown()
                            } else {
                                stringResource(R.string.sleep_timer_title)
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = if (uiState.sleepTimer.isActive) RadiantAmber else AlabasterInk,
                        )
                    }
                }

                Surface(
                    onClick = onTogglePlayPause,
                    shape = CircleShape,
                    color = ArewaGold,
                    modifier = Modifier
                        .size(62.dp)
                        .testTag("full_viz_play_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (uiState.isPlaying || uiState.status == PlaybackStatus.CONNECTING) {
                                Icons.Rounded.Pause
                            } else {
                                Icons.Rounded.PlayArrow
                            },
                            contentDescription = stringResource(
                                if (uiState.isPlaying) R.string.cd_pause else R.string.cd_play
                            ),
                            tint = ObsidianBg,
                            modifier = Modifier.size(32.dp),
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CarbonSurface,
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.height(52.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 14.dp),
                    ) {
                        Text(
                            text = if (uiState.isPlaying) "LIVE" else "IDLE",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (uiState.isPlaying) BroadcastEmerald else MutedSteel,
                        )
                    }
                }
            }
        }
    }
}

private fun formatClock(): String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
