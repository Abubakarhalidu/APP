package com.example.viewmodel

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.audio.PlaybackStateHub
import com.example.audio.RadioPlaybackService
import com.example.data.PreferencesRepository
import com.example.model.AppTab
import com.example.model.PlaybackStatus
import com.example.model.RadioConstants
import com.example.model.RadioPreferences
import com.example.model.RadioUiState
import com.example.model.SpectrumFrame
import com.example.model.VisualizerStyle
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * MVVM ViewModel connecting Compose UI to RadioPlaybackService (via MediaController + PlaybackStateHub)
 * and persisting station/visualizer/timer preferences with DataStore.
 */
class RadioViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val preferencesRepository = PreferencesRepository(appContext)

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null

    private val localUi = MutableStateFlow(LocalUiState())

    val spectrumFlow: StateFlow<SpectrumFrame> = PlaybackStateHub.spectrum

    val uiState: StateFlow<RadioUiState> = combine(
        PlaybackStateHub.state,
        preferencesRepository.preferences,
        localUi,
    ) { service, prefs, local ->
        val mergedSleep = service.sleepTimer.copy(
            lastSelectedMinutes = if (service.sleepTimer.isActive) {
                service.sleepTimer.lastSelectedMinutes
            } else {
                prefs.lastSleepMinutes
            }
        )
        RadioUiState(
            status = service.status,
            isPlaying = service.isPlaying,
            programTitle = service.programTitle,
            programSubtitle = service.programSubtitle,
            activeStreamUrl = service.activeStreamUrl,
            audioInfo = service.audioInfo,
            errorMessage = service.errorMessage,
            sessionSeconds = service.sessionSeconds,
            isMuted = service.isMuted,
            volume = service.volume,
            sleepTimer = mergedSleep,
            preferences = prefs,
            currentTab = local.currentTab,
            showSleepSheet = local.showSleepSheet,
            notificationsGranted = local.notificationsGranted,
            snackbarMessage = local.snackbarMessage,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RadioUiState(),
    )

    init {
        connectController()
    }

    private fun connectController() {
        val token = SessionToken(appContext, ComponentName(appContext, RadioPlaybackService::class.java))
        controllerFuture = MediaController.Builder(appContext, token).buildAsync().also { future ->
            future.addListener(
                {
                    try {
                        mediaController = future.get()
                    } catch (_: Exception) {
                        // Service actions will start the service on demand.
                    }
                },
                MoreExecutors.directExecutor(),
            )
        }
    }

    fun selectTab(tab: AppTab) {
        localUi.update { it.copy(currentTab = tab) }
    }

    fun setShowSleepSheet(show: Boolean) {
        localUi.update { it.copy(showSleepSheet = show) }
    }

    fun setNotificationsGranted(granted: Boolean) {
        localUi.update { it.copy(notificationsGranted = granted) }
    }

    fun clearSnackbar() {
        localUi.update { it.copy(snackbarMessage = null) }
    }

    fun togglePlayPause() {
        val state = uiState.value
        val active = state.status == PlaybackStatus.LIVE || state.status == PlaybackStatus.CONNECTING
        if (active) {
            sendServiceAction(RadioConstants.ACTION_STOP_PLAY)
        } else {
            val prefs = state.preferences
            sendServiceAction(RadioConstants.ACTION_START_PLAY) {
                putExtra(RadioConstants.EXTRA_URL, prefs.streamUrl)
                putExtra(RadioConstants.EXTRA_USE_FALLBACK, prefs.autoFallbackRelay)
                putExtra(RadioConstants.EXTRA_AUTO_RECONNECT, prefs.autoReconnect)
                putExtra(RadioConstants.EXTRA_SMOOTH_FADEOUT, prefs.smoothSleepFadeOut)
                putExtra(RadioConstants.EXTRA_SENSITIVITY, prefs.visualizerSensitivity)
            }
        }
    }

    fun reconnectStream() {
        val prefs = uiState.value.preferences
        sendServiceAction(RadioConstants.ACTION_RELOAD_STREAM) {
            putExtra(RadioConstants.EXTRA_URL, prefs.streamUrl)
            putExtra(RadioConstants.EXTRA_USE_FALLBACK, prefs.autoFallbackRelay)
            putExtra(RadioConstants.EXTRA_AUTO_RECONNECT, prefs.autoReconnect)
            putExtra(RadioConstants.EXTRA_SMOOTH_FADEOUT, prefs.smoothSleepFadeOut)
            putExtra(RadioConstants.EXTRA_SENSITIVITY, prefs.visualizerSensitivity)
        }
    }

    fun toggleMute() {
        val current = PlaybackStateHub.state.value
        val nextMuted = !current.isMuted
        PlaybackStateHub.update { it.copy(isMuted = nextMuted) }
        mediaController?.volume = if (nextMuted) 0f else current.volume
    }

    fun setVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        val nextMuted = clamped <= 0.001f
        PlaybackStateHub.update { it.copy(volume = clamped, isMuted = nextMuted) }
        mediaController?.volume = clamped
    }

    fun setSleepTimer(minutes: Int) {
        val safeMinutes = minutes.coerceIn(5, 180)
        viewModelScope.launch {
            preferencesRepository.setLastSleepMinutes(safeMinutes)
        }
        sendServiceAction(RadioConstants.ACTION_SET_SLEEP_TIMER) {
            putExtra(RadioConstants.EXTRA_MINUTES, safeMinutes)
            putExtra(RadioConstants.EXTRA_SMOOTH_FADEOUT, uiState.value.preferences.smoothSleepFadeOut)
        }
        localUi.update {
            it.copy(
                showSleepSheet = false,
                snackbarMessage = "Sleep timer set for $safeMinutes minutes",
            )
        }
    }

    fun extendSleepTimer(addMinutes: Int = 5) {
        sendServiceAction(RadioConstants.ACTION_EXTEND_SLEEP_TIMER) {
            putExtra(RadioConstants.EXTRA_MINUTES, addMinutes)
        }
        localUi.update { it.copy(snackbarMessage = "Added $addMinutes min to sleep timer") }
    }

    fun cancelSleepTimer() {
        sendServiceAction(RadioConstants.ACTION_CANCEL_SLEEP_TIMER)
        localUi.update {
            it.copy(
                showSleepSheet = false,
                snackbarMessage = "Sleep timer turned off",
            )
        }
    }

    fun updateStreamUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (!trimmed.startsWith("https://", ignoreCase = true) || trimmed.length < 12) {
            localUi.update { it.copy(snackbarMessage = "Enter a valid HTTPS streaming URL") }
            return false
        }
        viewModelScope.launch {
            preferencesRepository.setStreamUrl(trimmed)
        }
        sendServiceAction(RadioConstants.ACTION_RELOAD_STREAM) {
            putExtra(RadioConstants.EXTRA_URL, trimmed)
            putExtra(RadioConstants.EXTRA_USE_FALLBACK, uiState.value.preferences.autoFallbackRelay)
            putExtra(RadioConstants.EXTRA_AUTO_RECONNECT, uiState.value.preferences.autoReconnect)
            putExtra(RadioConstants.EXTRA_SMOOTH_FADEOUT, uiState.value.preferences.smoothSleepFadeOut)
            putExtra(RadioConstants.EXTRA_SENSITIVITY, uiState.value.preferences.visualizerSensitivity)
        }
        localUi.update { it.copy(snackbarMessage = "Stream URL updated and tuning live") }
        return true
    }

    fun resetStreamUrl() {
        viewModelScope.launch {
            preferencesRepository.setStreamUrl(RadioConstants.DEFAULT_STREAM_URL)
        }
        sendServiceAction(RadioConstants.ACTION_RELOAD_STREAM) {
            putExtra(RadioConstants.EXTRA_URL, RadioConstants.DEFAULT_STREAM_URL)
            putExtra(RadioConstants.EXTRA_USE_FALLBACK, uiState.value.preferences.autoFallbackRelay)
            putExtra(RadioConstants.EXTRA_AUTO_RECONNECT, uiState.value.preferences.autoReconnect)
            putExtra(RadioConstants.EXTRA_SMOOTH_FADEOUT, uiState.value.preferences.smoothSleepFadeOut)
            putExtra(RadioConstants.EXTRA_SENSITIVITY, uiState.value.preferences.visualizerSensitivity)
        }
        localUi.update { it.copy(snackbarMessage = "Restored default Voice of Arewa stream") }
    }

    fun setAutoFallbackRelay(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setAutoFallbackRelay(enabled) }
    }

    fun setAutoReconnect(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setAutoReconnect(enabled) }
    }

    fun setSmoothSleepFadeOut(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setSmoothSleepFadeOut(enabled) }
    }

    fun setVisualizerStyle(style: VisualizerStyle) {
        viewModelScope.launch { preferencesRepository.setVisualizerStyle(style) }
    }

    fun setVisualizerSensitivity(sensitivity: Float) {
        val clamped = sensitivity.coerceIn(0.6f, 2.2f)
        PlaybackStateHub.visualizerSensitivity = clamped
        viewModelScope.launch { preferencesRepository.setVisualizerSensitivity(clamped) }
    }

    fun setAmbientDimMode(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setAmbientDimMode(enabled) }
    }

    private fun sendServiceAction(action: String, extras: Intent.() -> Unit = {}) {
        val intent = Intent(appContext, RadioPlaybackService::class.java).apply {
            this.action = action
            extras()
        }
        try {
            if (action == RadioConstants.ACTION_START_PLAY || action == RadioConstants.ACTION_RELOAD_STREAM) {
                ContextCompat.startForegroundService(appContext, intent)
            } else {
                appContext.startService(intent)
            }
        } catch (_: Exception) {
            try {
                appContext.startService(intent)
            } catch (_: Exception) {
                // Swallow rare background-start restrictions; UI stays responsive.
            }
        }
    }

    override fun onCleared() {
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        mediaController = null
        super.onCleared()
    }

    private data class LocalUiState(
        val currentTab: AppTab = AppTab.ON_AIR,
        val showSleepSheet: Boolean = false,
        val notificationsGranted: Boolean = true,
        val snackbarMessage: String? = null,
    )
}
