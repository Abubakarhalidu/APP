package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.RadioUiState
import com.example.ui.theme.AlabasterInk
import com.example.ui.theme.ArewaGold
import com.example.ui.theme.BroadcastEmerald
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MutedSteel
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.RadiantAmber
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SoftInk

@Composable
fun StudioSettingsScreen(
    uiState: RadioUiState,
    onBack: () -> Unit,
    onApplyStreamUrl: (String) -> Boolean,
    onResetStreamUrl: () -> Unit,
    onToggleAutoFallback: (Boolean) -> Unit,
    onToggleAutoReconnect: (Boolean) -> Unit,
    onToggleFadeOut: (Boolean) -> Unit,
    onSensitivityChange: (Float) -> Unit,
    onToggleAmbientDim: (Boolean) -> Unit,
    onRequestNotifications: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }

    val scrollState = rememberScrollState()
    var urlDraft by remember(uiState.preferences.streamUrl) {
        mutableStateOf(uiState.preferences.streamUrl)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 20.dp, vertical = 14.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.displayMedium,
                color = AlabasterInk,
            )
            Text(
                text = stringResource(R.string.station_tagline),
                style = MaterialTheme.typography.bodyMedium,
                color = MutedSteel,
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Broadcast Source Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CarbonSurface,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Radio,
                            contentDescription = null,
                            tint = ArewaGold,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.settings_stream_section),
                            style = MaterialTheme.typography.labelSmall,
                            color = SoftInk,
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        if (uiState.audioInfo.usingRelayFallback) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = BroadcastEmerald.copy(alpha = 0.16f),
                            ) {
                                Text(
                                    text = "LIVE RELAY",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldGlow,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = urlDraft,
                        onValueChange = { urlDraft = it },
                        label = { Text(stringResource(R.string.settings_stream_url_label)) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ArewaGold,
                            unfocusedBorderColor = HairlineBorder,
                            focusedLabelColor = ArewaGold,
                            unfocusedLabelColor = MutedSteel,
                            focusedTextColor = AlabasterInk,
                            unfocusedTextColor = SoftInk,
                            cursorColor = ArewaGold,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("stream_url_input"),
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onApplyStreamUrl(urlDraft) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ArewaGold,
                                contentColor = ObsidianBg,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("save_stream_url_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.settings_stream_apply),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                        OutlinedButton(
                            onClick = onResetStreamUrl,
                            border = BorderStroke(1.dp, HairlineBorder),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("reset_stream_url_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Restore,
                                contentDescription = null,
                                tint = SoftInk,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.settings_stream_reset),
                                color = SoftInk,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Playback & Audio Preferences Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CarbonSurface,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = BroadcastEmerald,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "PLAYBACK & VISUALIZER",
                            style = MaterialTheme.typography.labelSmall,
                            color = SoftInk,
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    SettingsToggleRow(
                        title = stringResource(R.string.settings_fallback_title),
                        subtitle = stringResource(R.string.settings_fallback_subtitle),
                        checked = uiState.preferences.autoFallbackRelay,
                        onCheckedChange = onToggleAutoFallback,
                        testTag = "toggle_auto_fallback",
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    SettingsToggleRow(
                        title = stringResource(R.string.settings_reconnect_title),
                        subtitle = stringResource(R.string.settings_reconnect_subtitle),
                        checked = uiState.preferences.autoReconnect,
                        onCheckedChange = onToggleAutoReconnect,
                        testTag = "toggle_auto_reconnect",
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    SettingsToggleRow(
                        title = stringResource(R.string.settings_fadeout_title),
                        subtitle = stringResource(R.string.settings_fadeout_subtitle),
                        checked = uiState.preferences.smoothSleepFadeOut,
                        onCheckedChange = onToggleFadeOut,
                        testTag = "toggle_smooth_fadeout",
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    SettingsToggleRow(
                        title = stringResource(R.string.settings_ambient_dim_title),
                        subtitle = stringResource(R.string.settings_ambient_dim_subtitle),
                        checked = uiState.preferences.ambientDimMode,
                        onCheckedChange = onToggleAmbientDim,
                        testTag = "toggle_ambient_dim",
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = stringResource(R.string.settings_sensitivity_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = AlabasterInk,
                        )
                        Text(
                            text = "%.1fx".format(uiState.preferences.visualizerSensitivity),
                            style = MaterialTheme.typography.labelMedium,
                            color = RadiantAmber,
                        )
                    }
                    Slider(
                        value = uiState.preferences.visualizerSensitivity,
                        onValueChange = onSensitivityChange,
                        valueRange = 0.6f..2.2f,
                        colors = SliderDefaults.colors(
                            thumbColor = ArewaGold,
                            activeTrackColor = ArewaGold,
                            inactiveTrackColor = ElevatedSlate,
                        ),
                        modifier = Modifier.testTag("visualizer_sensitivity_slider"),
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Notification & Lock Screen Controls Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CarbonSurface,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(16.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (uiState.notificationsGranted) {
                            BroadcastEmerald.copy(alpha = 0.16f)
                        } else {
                            ArewaGold.copy(alpha = 0.16f)
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = if (uiState.notificationsGranted) BroadcastEmerald else ArewaGold,
                            modifier = Modifier
                                .padding(10.dp)
                                .size(22.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_notifications_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = AlabasterInk,
                        )
                        Text(
                            text = stringResource(
                                if (uiState.notificationsGranted) {
                                    R.string.settings_notifications_granted
                                } else {
                                    R.string.settings_notifications_denied
                                }
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSteel,
                        )
                    }
                    if (!uiState.notificationsGranted) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = onRequestNotifications,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ArewaGold,
                                contentColor = ObsidianBg,
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("enable_notifications_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.settings_notifications_enable),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // About Voice of Arewa Card with Twilight Transmission Tower Artwork
            val previewBanner = if (LocalInspectionMode.current) painterResource(R.drawable.img_about_banner) else null
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = SlateCard,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 7.5f),
                    ) {
                        AsyncImage(
                            model = R.drawable.img_about_banner,
                            contentDescription = stringResource(R.string.cd_about_banner),
                            placeholder = previewBanner,
                            error = previewBanner,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            ObsidianBg.copy(alpha = 0.1f),
                                            SlateCard,
                                        )
                                    )
                                ),
                        )
                    }
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = stringResource(R.string.settings_about_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = AlabasterInk,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.settings_about_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = SoftInk.copy(alpha = 0.85f),
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = onShare,
                            border = BorderStroke(1.dp, ArewaGold.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_share_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = null,
                                tint = ArewaGold,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.cd_share_stream),
                                color = RadiantAmber,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = AlabasterInk,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MutedSteel,
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianBg,
                checkedTrackColor = BroadcastEmerald,
                uncheckedThumbColor = MutedSteel,
                uncheckedTrackColor = ElevatedSlate,
            ),
            modifier = Modifier.testTag(testTag),
        )
    }
}
