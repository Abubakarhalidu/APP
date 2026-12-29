package com.example.audio

import com.example.model.PlaybackStatus
import com.example.model.RadioConstants
import com.example.model.SleepTimerState
import com.example.model.SpectrumFrame
import com.example.model.StreamAudioInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * In-process reactive state hub shared between RadioPlaybackService and RadioViewModel
 * for instant UI synchronization of playback state, live FFT frames, and sleep timer countdowns.
 */
data class ServiceSnapshot(
    val status: PlaybackStatus = PlaybackStatus.PAUSED,
    val isPlaying: Boolean = false,
    val programTitle: String = RadioConstants.STATION_DEFAULT_SHOW,
    val programSubtitle: String = RadioConstants.STATION_DEFAULT_ARTIST,
    val activeStreamUrl: String = RadioConstants.DEFAULT_STREAM_URL,
    val audioInfo: StreamAudioInfo = StreamAudioInfo(),
    val errorMessage: String? = null,
    val sessionSeconds: Long = 0L,
    val isMuted: Boolean = false,
    val volume: Float = 1f,
    val sleepTimer: SleepTimerState = SleepTimerState(),
)

object PlaybackStateHub {
    private val _state = MutableStateFlow(ServiceSnapshot())
    val state: StateFlow<ServiceSnapshot> = _state.asStateFlow()

    private val _spectrum = MutableStateFlow(SpectrumFrame())
    val spectrum: StateFlow<SpectrumFrame> = _spectrum.asStateFlow()

    @Volatile
    var visualizerSensitivity: Float = 1.25f

    fun update(transform: (ServiceSnapshot) -> ServiceSnapshot) {
        _state.update(transform)
    }

    fun emitSpectrum(frame: SpectrumFrame) {
        _spectrum.value = frame
    }

    fun resetSpectrum() {
        _spectrum.value = SpectrumFrame()
    }
}
