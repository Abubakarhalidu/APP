package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Radio
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.AppTab
import com.example.ui.components.SleepTimerSheet
import com.example.ui.screens.OnAirScreen
import com.example.ui.screens.StudioSettingsScreen
import com.example.ui.screens.VisualizerScreen
import com.example.ui.theme.AlabasterInk
import com.example.ui.theme.ArewaGold
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.MutedSteel
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.VoiceOfArewaTheme
import com.example.ui.theme.WarmGoldDim
import com.example.viewmodel.RadioViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            VoiceOfArewaTheme {
                VoiceOfArewaApp()
            }
        }
    }
}

@Composable
fun VoiceOfArewaApp(
    viewModel: RadioViewModel = viewModel(),
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val spectrumFrame by viewModel.spectrumFlow.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.setNotificationsGranted(granted)
    }

    // Check current POST_NOTIFICATIONS state on Android 13+
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            viewModel.setNotificationsGranted(granted)
        } else {
            viewModel.setNotificationsGranted(true)
        }
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val message = uiState.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.clearSnackbar()
    }

    val requestNotifications: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val shareStream: () -> Unit = {
        val shareText = context.getString(R.string.share_message, uiState.preferences.streamUrl)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        context.startActivity(Intent.createChooser(intent, context.getString(R.string.cd_share_stream)))
    }

    val handlePlayToggle: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !uiState.notificationsGranted && !uiState.isPlaying) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        viewModel.togglePlayPause()
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        if (useRail) {
            Scaffold(
                containerColor = ObsidianBg,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing,
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    NavigationRail(
                        containerColor = CarbonSurface,
                        contentColor = AlabasterInk,
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = uiState.currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = stringResource(tabLabel(tab)),
                                    )
                                },
                                label = { Text(stringResource(tabLabel(tab))) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ArewaGold,
                                    selectedTextColor = ArewaGold,
                                    indicatorColor = WarmGoldDim,
                                    unselectedIconColor = MutedSteel,
                                    unselectedTextColor = MutedSteel,
                                ),
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                            )
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        MainTabContent(
                            uiState = uiState,
                            spectrumFrame = spectrumFrame,
                            viewModel = viewModel,
                            onTogglePlayPause = handlePlayToggle,
                            onRequestNotifications = requestNotifications,
                            onShare = shareStream,
                        )
                    }
                }
            }
        } else {
            Scaffold(
                containerColor = ObsidianBg,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    if (uiState.currentTab != AppTab.VISUALIZER) {
                        NavigationBar(
                            containerColor = CarbonSurface,
                            tonalElevation = 0.dp,
                        ) {
                            AppTab.entries.forEach { tab ->
                                val selected = uiState.currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = {
                                        Icon(
                                            imageVector = tabIcon(tab, selected),
                                            contentDescription = stringResource(tabLabel(tab)),
                                        )
                                    },
                                    label = { Text(stringResource(tabLabel(tab))) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = ArewaGold,
                                        selectedTextColor = ArewaGold,
                                        indicatorColor = WarmGoldDim,
                                        unselectedIconColor = MutedSteel,
                                        unselectedTextColor = MutedSteel,
                                    ),
                                    modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .windowInsetsPadding(WindowInsets(0, 0, 0, 0)),
                ) {
                    MainTabContent(
                        uiState = uiState,
                        spectrumFrame = spectrumFrame,
                        viewModel = viewModel,
                        onTogglePlayPause = handlePlayToggle,
                        onRequestNotifications = requestNotifications,
                        onShare = shareStream,
                        applySafeTop = true,
                        applySafeBottom = uiState.currentTab == AppTab.VISUALIZER,
                    )
                }
            }
        }
    }

    if (uiState.showSleepSheet) {
        SleepTimerSheet(
            sleepTimer = uiState.sleepTimer,
            smoothFadeOut = uiState.preferences.smoothSleepFadeOut,
            onSelectMinutes = { viewModel.setSleepTimer(it) },
            onExtend5Min = { viewModel.extendSleepTimer(5) },
            onCancel = { viewModel.cancelSleepTimer() },
            onToggleFadeOut = { viewModel.setSmoothSleepFadeOut(it) },
            onDismiss = { viewModel.setShowSleepSheet(false) },
        )
    }
}

@Composable
private fun MainTabContent(
    uiState: com.example.model.RadioUiState,
    spectrumFrame: com.example.model.SpectrumFrame,
    viewModel: RadioViewModel,
    onTogglePlayPause: () -> Unit,
    onRequestNotifications: () -> Unit,
    onShare: () -> Unit,
    applySafeTop: Boolean = false,
    applySafeBottom: Boolean = false,
) {
    val contentModifier = Modifier.let { base ->
        if (applySafeTop || applySafeBottom) {
            base.windowInsetsPadding(
                WindowInsets(
                    left = 0,
                    top = if (applySafeTop) WindowInsets.safeDrawing.getTop(androidx.compose.ui.platform.LocalDensity.current) else 0,
                    right = 0,
                    bottom = if (applySafeBottom) WindowInsets.safeDrawing.getBottom(androidx.compose.ui.platform.LocalDensity.current) else 0,
                )
            )
        } else {
            base
        }
    }

    Crossfade(
        targetState = uiState.currentTab,
        animationSpec = tween(220),
        label = "main_tab_crossfade",
    ) { tab ->
        when (tab) {
            AppTab.ON_AIR -> OnAirScreen(
                uiState = uiState,
                spectrumFrame = spectrumFrame,
                onTogglePlayPause = onTogglePlayPause,
                onToggleMute = viewModel::toggleMute,
                onVolumeChange = viewModel::setVolume,
                onSelectVizStyle = viewModel::setVisualizerStyle,
                onExpandVisualizer = { viewModel.selectTab(AppTab.VISUALIZER) },
                onOpenSleepSheet = { viewModel.setShowSleepSheet(true) },
                onQuickSleepPreset = viewModel::setSleepTimer,
                onCancelSleep = viewModel::cancelSleepTimer,
                onReconnect = viewModel::reconnectStream,
                onShare = onShare,
                modifier = contentModifier,
            )

            AppTab.VISUALIZER -> VisualizerScreen(
                uiState = uiState,
                spectrumFrame = spectrumFrame,
                onSelectStyle = viewModel::setVisualizerStyle,
                onToggleDimMode = viewModel::setAmbientDimMode,
                onTogglePlayPause = onTogglePlayPause,
                onOpenSleepSheet = { viewModel.setShowSleepSheet(true) },
                onExitFullscreen = { viewModel.selectTab(AppTab.ON_AIR) },
                modifier = contentModifier,
            )

            AppTab.SETTINGS -> StudioSettingsScreen(
                uiState = uiState,
                onBack = { viewModel.selectTab(AppTab.ON_AIR) },
                onApplyStreamUrl = viewModel::updateStreamUrl,
                onResetStreamUrl = viewModel::resetStreamUrl,
                onToggleAutoFallback = viewModel::setAutoFallbackRelay,
                onToggleAutoReconnect = viewModel::setAutoReconnect,
                onToggleFadeOut = viewModel::setSmoothSleepFadeOut,
                onSensitivityChange = viewModel::setVisualizerSensitivity,
                onToggleAmbientDim = viewModel::setAmbientDimMode,
                onRequestNotifications = onRequestNotifications,
                onShare = onShare,
                modifier = contentModifier,
            )
        }
    }
}

private fun tabLabel(tab: AppTab): Int = when (tab) {
    AppTab.ON_AIR -> R.string.nav_on_air
    AppTab.VISUALIZER -> R.string.nav_visualizer
    AppTab.SETTINGS -> R.string.nav_settings
}

private fun tabIcon(tab: AppTab, selected: Boolean) = when (tab) {
    AppTab.ON_AIR -> if (selected) Icons.Rounded.Radio else Icons.Outlined.Radio
    AppTab.VISUALIZER -> if (selected) Icons.Rounded.GraphicEq else Icons.Outlined.GraphicEq
    AppTab.SETTINGS -> if (selected) Icons.Rounded.Tune else Icons.Outlined.Tune
}
