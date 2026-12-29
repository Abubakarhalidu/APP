package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.example.ui.theme.CrimsonDim
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MutedSteel
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OnAirCrimson
import com.example.ui.theme.RadiantAmber
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SoftInk
import com.example.ui.theme.WarmGoldDim

@Composable
fun OnAirScreen(
    uiState: RadioUiState,
    spectrumFrame: SpectrumFrame,
    onTogglePlayPause: () -> Unit,
    onToggleMute: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onSelectVizStyle: (VisualizerStyle) -> Unit,
    onExpandVisualizer: () -> Unit,
    onOpenSleepSheet: () -> Unit,
    onQuickSleepPreset: (Int) -> Unit,
    onCancelSleep: () -> Unit,
    onReconnect: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    val pulseTransition = rememberInfiniteTransition(label = "tally_pulse")
    val tallyAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "tally_alpha",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        if (uiState.isPlaying) WarmGoldDim.copy(alpha = 0.42f) else ElevatedSlate.copy(alpha = 0.3f),
                        ObsidianBg,
                    ),
                    radius = 900f,
                )
            ),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            // Top Studio Status Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                StatusTallyPill(status = uiState.status, pulseAlpha = tallyAlpha)

                // Active sleep timer pill or trigger
                Surface(
                    onClick = onOpenSleepSheet,
                    shape = RoundedCornerShape(50.dp),
                    color = if (uiState.sleepTimer.isActive) ArewaGold.copy(alpha = 0.16f) else CarbonSurface,
                    border = BorderStroke(
                        1.dp,
                        if (uiState.sleepTimer.isActive) ArewaGold.copy(alpha = 0.7f) else HairlineBorder,
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("top_sleep_timer_pill"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bedtime,
                            contentDescription = stringResource(R.string.cd_sleep_timer),
                            tint = if (uiState.sleepTimer.isActive) ArewaGold else MutedSteel,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (uiState.sleepTimer.isActive) {
                                uiState.sleepTimer.formattedCountdown()
                            } else {
                                "Sleep"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (uiState.sleepTimer.isActive) RadiantAmber else SoftInk,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Brand wordmark with official circular VOA emblem
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                val logoPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_voa_logo) else null
                AsyncImage(
                    model = R.drawable.img_voa_logo,
                    contentDescription = stringResource(R.string.cd_station_cover),
                    placeholder = logoPreview,
                    error = logoPreview,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, ArewaGold.copy(alpha = 0.7f), CircleShape),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = RadioConstants.STATION_DISPLAY_TITLE,
                    style = MaterialTheme.typography.displayMedium.copy(
                        letterSpacing = 1.2.sp,
                        fontSize = 22.sp,
                    ),
                    color = AlabasterInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = BroadcastEmerald.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, BroadcastEmerald.copy(alpha = 0.5f)),
                ) {
                    Text(
                        text = RadioConstants.STATION_CALLSIGN,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = EmeraldGlow,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Atmospheric Hero Broadcast Card
            BroadcastHeroCard(
                uiState = uiState,
                onShare = onShare,
                onReconnect = onReconnect,
            )

            // Inline error banner when signal drops
            if (!uiState.errorMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CrimsonDim,
                    border = BorderStroke(1.dp, OnAirCrimson.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = uiState.errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = AlabasterInk,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = onReconnect,
                            modifier = Modifier.testTag("error_retry_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.cd_reconnect),
                                tint = OnAirCrimson,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Embedded Live FFT Spectrum Analyzer Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = CarbonSurface,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = ArewaGold,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.viz_title),
                            style = MaterialTheme.typography.labelSmall,
                            color = SoftInk,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (uiState.isPlaying && spectrumFrame.isLiveAudio) {
                                BroadcastEmerald.copy(alpha = 0.16f)
                            } else {
                                ElevatedSlate
                            },
                        ) {
                            Text(
                                text = if (uiState.isPlaying && spectrumFrame.isLiveAudio) {
                                    stringResource(R.string.viz_source_live)
                                } else {
                                    stringResource(R.string.viz_source_standby)
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = if (uiState.isPlaying && spectrumFrame.isLiveAudio) {
                                    EmeraldGlow
                                } else {
                                    MutedSteel
                                },
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        IconButton(
                            onClick = onExpandVisualizer,
                            modifier = Modifier.testTag("expand_visualizer_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.OpenInFull,
                                contentDescription = stringResource(R.string.cd_expand_visualizer),
                                tint = MutedSteel,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    // Compact mode switcher row
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp),
                    ) {
                        listOf(
                            VisualizerStyle.BARS to R.string.viz_style_bars,
                            VisualizerStyle.MIRROR_WAVE to R.string.viz_style_mirror,
                            VisualizerStyle.LED_MATRIX to R.string.viz_style_matrix,
                        ).forEach { (style, labelRes) ->
                            val selected = uiState.preferences.visualizerStyle == style
                            Surface(
                                onClick = { onSelectVizStyle(style) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) ArewaGold.copy(alpha = 0.18f) else SlateCard,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) ArewaGold.copy(alpha = 0.65f) else HairlineBorder,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("viz_chip_${style.id}"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = stringResource(labelRes),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) RadiantAmber else MutedSteel,
                                    )
                                }
                            }
                        }
                    }

                    // Spectrum Canvas
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(132.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(ObsidianBg)
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                    ) {
                        SpectrumVisualizer(
                            frame = spectrumFrame,
                            isPlaying = uiState.isPlaying,
                            isConnecting = uiState.status == PlaybackStatus.CONNECTING,
                            style = if (uiState.preferences.visualizerStyle == VisualizerStyle.RADIAL_HALO) {
                                VisualizerStyle.BARS
                            } else {
                                uiState.preferences.visualizerStyle
                            },
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Frequency axis & live RMS meter bar
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        listOf("60Hz", "250Hz", "1kHz", "4kHz", "16kHz").forEach { freq ->
                            Text(
                                text = freq,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = MutedSteel,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Stereo peak level indicator
                    val rms = if (uiState.isPlaying) spectrumFrame.rmsLevel.coerceIn(0f, 1f) else 0f
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(ElevatedSlate),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(rms)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(BroadcastEmerald, ArewaGold, OnAirCrimson)
                                    )
                                ),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Primary Studio Transport Controls
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
                modifier = Modifier.fillMaxWidth(),
            ) {
                // Mute button
                Surface(
                    onClick = onToggleMute,
                    shape = CircleShape,
                    color = if (uiState.isMuted) CrimsonDim else SlateCard,
                    border = BorderStroke(
                        1.dp,
                        if (uiState.isMuted) OnAirCrimson.copy(alpha = 0.55f) else HairlineBorder,
                    ),
                    modifier = Modifier
                        .size(56.dp)
                        .testTag("mute_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (uiState.isMuted || uiState.volume <= 0.001f) {
                                Icons.AutoMirrored.Rounded.VolumeOff
                            } else {
                                Icons.AutoMirrored.Rounded.VolumeUp
                            },
                            contentDescription = stringResource(
                                if (uiState.isMuted) R.string.cd_unmute else R.string.cd_mute
                            ),
                            tint = if (uiState.isMuted) OnAirCrimson else AlabasterInk,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }

                // Radiant Main Play/Pause Studio Dial
                StudioPlayButton(
                    status = uiState.status,
                    onClick = onTogglePlayPause,
                )

                // Sleep Timer button
                Surface(
                    onClick = onOpenSleepSheet,
                    shape = CircleShape,
                    color = if (uiState.sleepTimer.isActive) WarmGoldDim else SlateCard,
                    border = BorderStroke(
                        1.dp,
                        if (uiState.sleepTimer.isActive) ArewaGold else HairlineBorder,
                    ),
                    modifier = Modifier
                        .size(56.dp)
                        .testTag("sleep_timer_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Bedtime,
                            contentDescription = stringResource(R.string.cd_sleep_timer),
                            tint = if (uiState.sleepTimer.isActive) RadiantAmber else AlabasterInk,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Smooth Stream Volume Slider
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.VolumeOff,
                    contentDescription = null,
                    tint = MutedSteel,
                    modifier = Modifier.size(16.dp),
                )
                Slider(
                    value = if (uiState.isMuted) 0f else uiState.volume,
                    onValueChange = onVolumeChange,
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = ArewaGold,
                        activeTrackColor = ArewaGold,
                        inactiveTrackColor = ElevatedSlate,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                        .testTag("volume_slider"),
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = null,
                    tint = SoftInk,
                    modifier = Modifier.size(18.dp),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // One-tap Sleep Timer Quick Strip
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Surface(
                    onClick = onCancelSleep,
                    shape = RoundedCornerShape(12.dp),
                    color = if (!uiState.sleepTimer.isActive) ElevatedSlate else CarbonSurface,
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("quick_sleep_off"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(R.string.sleep_timer_off),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (!uiState.sleepTimer.isActive) AlabasterInk else MutedSteel,
                        )
                    }
                }
                listOf(15, 30, 60).forEach { mins ->
                    val selected = uiState.sleepTimer.isActive && uiState.sleepTimer.totalSeconds == mins * 60L
                    Surface(
                        onClick = { onQuickSleepPreset(mins) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) ArewaGold else CarbonSurface,
                        border = BorderStroke(
                            1.dp,
                            if (selected) ArewaGold else HairlineBorder,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("quick_sleep_${mins}m"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = stringResource(R.string.sleep_timer_minutes_short, mins),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) ObsidianBg else SoftInk,
                            )
                        }
                    }
                }
                Surface(
                    onClick = onOpenSleepSheet,
                    shape = RoundedCornerShape(12.dp),
                    color = CarbonSurface,
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier
                        .weight(1.1f)
                        .height(48.dp)
                        .testTag("quick_sleep_custom"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(R.string.sleep_timer_custom),
                            style = MaterialTheme.typography.labelMedium,
                            color = ArewaGold,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun BroadcastHeroCard(
    uiState: RadioUiState,
    onShare: () -> Unit,
    onReconnect: () -> Unit,
) {
    val previewHero = if (LocalInspectionMode.current) painterResource(R.drawable.img_studio_hero) else null
    val previewCover = if (LocalInspectionMode.current) painterResource(R.drawable.img_voa_logo) else null

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = CarbonSurface,
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9.2f),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = R.drawable.img_studio_hero,
                contentDescription = stringResource(R.string.cd_station_hero),
                placeholder = previewHero,
                error = previewHero,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            // Rich atmospheric dark scrim for crisp contrast
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                ObsidianBg.copy(alpha = 0.25f),
                                ObsidianBg.copy(alpha = 0.62f),
                                ObsidianBg.copy(alpha = 0.94f),
                            )
                        )
                    ),
            )

            // Top-right quick actions
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp),
            ) {
                IconButton(
                    onClick = onReconnect,
                    modifier = Modifier.testTag("hero_reconnect_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.cd_reconnect),
                        tint = AlabasterInk.copy(alpha = 0.9f),
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(
                    onClick = onShare,
                    modifier = Modifier.testTag("hero_share_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = stringResource(R.string.cd_share_stream),
                        tint = AlabasterInk.copy(alpha = 0.9f),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            // Bottom station metadata overlay
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(16.dp),
            ) {
                AsyncImage(
                    model = R.drawable.img_voa_logo,
                    contentDescription = stringResource(R.string.cd_station_cover),
                    placeholder = previewCover,
                    error = previewCover,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, ArewaGold.copy(alpha = 0.72f), CircleShape),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = uiState.programTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = AlabasterInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = uiState.programSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SoftInk.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = uiState.audioInfo.formatSummary(),
                            style = MaterialTheme.typography.labelSmall,
                            color = ArewaGold,
                        )
                        if (uiState.sessionSeconds > 0L) {
                            Text(
                                text = "• ${uiState.formattedSessionTime()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldGlow,
                            )
                        }
                        if (uiState.audioInfo.usingRelayFallback) {
                            Text(
                                text = "• RELAY",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedSteel,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusTallyPill(
    status: PlaybackStatus,
    pulseAlpha: Float,
) {
    val (labelRes, dotColor, bgColor) = when (status) {
        PlaybackStatus.LIVE -> Triple(R.string.status_live, OnAirCrimson, CrimsonDim)
        PlaybackStatus.CONNECTING -> Triple(R.string.status_buffering, ArewaGold, WarmGoldDim)
        PlaybackStatus.ERROR -> Triple(R.string.status_error, OnAirCrimson, CrimsonDim)
        PlaybackStatus.TIMER_STOPPED -> Triple(R.string.status_timer_stopped, BroadcastEmerald, CarbonSurface)
        PlaybackStatus.PAUSED -> Triple(R.string.status_paused, MutedSteel, CarbonSurface)
    }

    val animatedBg by animateColorAsState(bgColor, label = "tally_bg")
    val animatedDot by animateColorAsState(dotColor, label = "tally_dot")

    Surface(
        shape = RoundedCornerShape(50.dp),
        color = animatedBg,
        border = BorderStroke(1.dp, animatedDot.copy(alpha = 0.55f)),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .alpha(if (status == PlaybackStatus.LIVE || status == PlaybackStatus.CONNECTING) pulseAlpha else 1f)
                    .clip(CircleShape)
                    .background(animatedDot),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(labelRes),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = AlabasterInk,
            )
        }
    }
}

@Composable
private fun StudioPlayButton(
    status: PlaybackStatus,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = 420f),
        label = "play_scale",
    )
    val isLive = status == PlaybackStatus.LIVE
    val isConnecting = status == PlaybackStatus.CONNECTING

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(92.dp)
            .scale(scale),
    ) {
        // Subtle outer glow halo
        Box(
            modifier = Modifier
                .size(92.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            (if (isLive) ArewaGold else BroadcastEmerald).copy(alpha = if (isLive) 0.42f else 0.18f),
                            Color.Transparent,
                        )
                    )
                ),
        )
        if (isConnecting) {
            CircularProgressIndicator(
                color = RadiantAmber,
                trackColor = HairlineBorder,
                strokeWidth = 3.dp,
                modifier = Modifier.size(84.dp),
            )
        }
        Surface(
            shape = CircleShape,
            color = ArewaGold,
            shadowElevation = 10.dp,
            modifier = Modifier
                .size(74.dp)
                .clip(CircleShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick,
                )
                .testTag("play_pause_button"),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isLive || isConnecting) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(if (isLive || isConnecting) R.string.cd_pause else R.string.cd_play),
                    tint = ObsidianBg,
                    modifier = Modifier.size(38.dp),
                )
            }
        }
    }
}
