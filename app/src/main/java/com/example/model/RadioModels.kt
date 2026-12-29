package com.example.model

/**
 * Core broadcast configuration and immutable UI state models for Voice of Arewa (VOA).
 */
object RadioConstants {
    const val STATION_TITLE = "Voice of Arewa (VOA)"
    const val STATION_DISPLAY_TITLE = "VOICE OF AREWA"
    const val STATION_CALLSIGN = "VOA"
    const val STATION_DEFAULT_SHOW = "Live Global Broadcast"
    const val STATION_DEFAULT_ARTIST = "Voice of Arewa • Northern Nigeria"

    // Exact stream URL provided for Voice of Arewa (VOA).
    const val DEFAULT_STREAM_URL =
        "https://stream-176.surfernetwork.com/5fp1dhgu908uv?zt=eyJhbGciOiJIUzI1NiJ9.eyJzdHJlYW0iOiI1ZnAxZGhndTkwOHV2IiwiaG9zdCI6InN0cmVhbS0xNzYuc3VyZmVybmV0d29yay5jb20iLCJydHRsIjo1LCJqdGkiOiJoc0lzakQ2UlNycXZ0d1pKSmFTNFVRIiwiaWF0IjoxNzk4NTQ1MDkwLCJleHAiOjE3OTg1NDUxNTB9.FeD-6gVqsJ2qwA3XzDFVppwL0PXzET-t85SqUBP_gVM"

    // Persistent Zeno.fm relay URL for mount 5fp1dhgu908uv that issues fresh signed tokens.
    const val RELAY_FALLBACK_URL = "https://stream.zeno.fm/5fp1dhgu908uv"

    const val SPECTRUM_BANDS = 32
    val SLEEP_TIMER_PRESETS_MINUTES = listOf(15, 30, 45, 60, 90, 120)

    const val ACTION_START_PLAY = "com.example.action.START_PLAY"
    const val ACTION_STOP_PLAY = "com.example.action.STOP_PLAY"
    const val ACTION_SET_SLEEP_TIMER = "com.example.action.SET_SLEEP_TIMER"
    const val ACTION_EXTEND_SLEEP_TIMER = "com.example.action.EXTEND_SLEEP_TIMER"
    const val ACTION_CANCEL_SLEEP_TIMER = "com.example.action.CANCEL_SLEEP_TIMER"
    const val ACTION_RELOAD_STREAM = "com.example.action.RELOAD_STREAM"
    const val EXTRA_MINUTES = "extra_minutes"
    const val EXTRA_URL = "extra_url"
    const val EXTRA_USE_FALLBACK = "extra_use_fallback"
    const val EXTRA_AUTO_RECONNECT = "extra_auto_reconnect"
    const val EXTRA_SMOOTH_FADEOUT = "extra_smooth_fadeout"
    const val EXTRA_SENSITIVITY = "extra_sensitivity"
}

enum class AppTab {
    ON_AIR,
    VISUALIZER,
    SETTINGS,
}

enum class PlaybackStatus {
    PAUSED,
    CONNECTING,
    LIVE,
    ERROR,
    TIMER_STOPPED,
}

enum class VisualizerStyle(val id: String) {
    BARS("bars"),
    MIRROR_WAVE("mirror"),
    LED_MATRIX("matrix"),
    RADIAL_HALO("radial");

    companion object {
        fun fromId(id: String?): VisualizerStyle =
            entries.firstOrNull { it.id == id } ?: BARS
    }
}

data class StreamAudioInfo(
    val codec: String = "AAC / MP3",
    val bitrateKbps: Int = 0,
    val sampleRateHz: Int = 0,
    val channelCount: Int = 2,
    val usingRelayFallback: Boolean = false,
) {
    fun formatSummary(): String {
        val parts = mutableListOf<String>()
        if (bitrateKbps > 0) parts += "${bitrateKbps} kbps"
        if (sampleRateHz > 0) {
            val khz = sampleRateHz / 1000f
            parts += if (sampleRateHz % 1000 == 0) "${khz.toInt()} kHz" else "%.1f kHz".format(khz)
        }
        if (channelCount == 1) parts += "Mono" else if (channelCount >= 2) parts += "Stereo"
        return if (parts.isEmpty()) codec else parts.joinToString(" • ")
    }
}

data class SpectrumFrame(
    val bands: FloatArray = FloatArray(RadioConstants.SPECTRUM_BANDS),
    val peaks: FloatArray = FloatArray(RadioConstants.SPECTRUM_BANDS),
    val rmsLevel: Float = 0f,
    val isLiveAudio: Boolean = false,
    val timestampMs: Long = 0L,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is SpectrumFrame) return false
        return timestampMs == other.timestampMs &&
            isLiveAudio == other.isLiveAudio &&
            rmsLevel == other.rmsLevel &&
            bands.contentEquals(other.bands) &&
            peaks.contentEquals(other.peaks)
    }

    override fun hashCode(): Int {
        var result = bands.contentHashCode()
        result = 31 * result + peaks.contentHashCode()
        result = 31 * result + rmsLevel.hashCode()
        result = 31 * result + isLiveAudio.hashCode()
        result = 31 * result + timestampMs.hashCode()
        return result
    }
}

data class SleepTimerState(
    val isActive: Boolean = false,
    val remainingSeconds: Long = 0L,
    val totalSeconds: Long = 0L,
    val lastSelectedMinutes: Int = 30,
) {
    val progress: Float
        get() = if (totalSeconds > 0L) (remainingSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f) else 0f

    fun formattedCountdown(): String {
        val total = remainingSeconds.coerceAtLeast(0L)
        val hours = total / 3600L
        val minutes = (total % 3600L) / 60L
        val seconds = total % 60L
        return if (hours > 0L) {
            "%d:%02d:%02d".format(hours, minutes, seconds)
        } else {
            "%02d:%02d".format(minutes, seconds)
        }
    }
}

data class RadioPreferences(
    val streamUrl: String = RadioConstants.DEFAULT_STREAM_URL,
    val autoFallbackRelay: Boolean = true,
    val autoReconnect: Boolean = true,
    val smoothSleepFadeOut: Boolean = true,
    val visualizerStyle: VisualizerStyle = VisualizerStyle.BARS,
    val visualizerSensitivity: Float = 1.25f,
    val ambientDimMode: Boolean = false,
    val lastSleepMinutes: Int = 30,
)

data class RadioUiState(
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
    val preferences: RadioPreferences = RadioPreferences(),
    val currentTab: AppTab = AppTab.ON_AIR,
    val showSleepSheet: Boolean = false,
    val notificationsGranted: Boolean = true,
    val snackbarMessage: String? = null,
) {
    fun formattedSessionTime(): String {
        val total = sessionSeconds.coerceAtLeast(0L)
        val h = total / 3600L
        val m = (total % 3600L) / 60L
        val s = total % 60L
        return if (h > 0L) "%02d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
    }
}
