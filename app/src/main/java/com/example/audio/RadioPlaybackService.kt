package com.example.audio

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Metadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.extractor.metadata.icy.IcyHeaders
import androidx.media3.extractor.metadata.icy.IcyInfo
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.MainActivity
import com.example.R
import com.example.model.PlaybackStatus
import com.example.model.RadioConstants
import com.example.model.SleepTimerState
import com.example.model.StreamAudioInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.min

/**
 * Foreground MediaSessionService powering uninterrupted background streaming, lock screen &
 * Bluetooth controls, real-time PCM FFT analysis, smart relay failover, and a service-owned
 * sleep timer with smooth volume fade-out.
 */
@OptIn(UnstableApi::class)
class RadioPlaybackService : MediaSessionService() {

    companion object {
        private const val CHANNEL_ID = "voa_playback_channel"
        private const val NOTIFICATION_ID = 4101
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var player: ExoPlayer
    private var mediaSession: MediaSession? = null
    private lateinit var spectrumProcessor: SpectrumAudioProcessor

    private var coverArtworkBytes: ByteArray? = null
    private var primaryStreamUrl: String = RadioConstants.DEFAULT_STREAM_URL
    private var activeStreamUrl: String = RadioConstants.DEFAULT_STREAM_URL
    private var autoFallbackRelay: Boolean = true
    private var autoReconnect: Boolean = true
    private var smoothSleepFadeOut: Boolean = true
    private var userTargetVolume: Float = 1f
    private var isMuted: Boolean = false
    private var hasTriedFallback: Boolean = false
    private var reconnectAttempts: Int = 0
    private var stoppedBySleepTimer: Boolean = false

    private var sleepTimerJob: Job? = null
    private var sleepEndElapsedMs: Long = 0L
    private var sleepTotalSeconds: Long = 0L
    private var lastSelectedTimerMinutes: Int = 30
    private var sessionTimerJob: Job? = null
    private var reconnectJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()

        spectrumProcessor = SpectrumAudioProcessor { frame ->
            PlaybackStateHub.emitSpectrum(frame)
        }

        val httpDataSourceFactory = DefaultHttpDataSource.Factory()
            .setUserAgent("VoiceOfArewaRadio/1.0 (Android)")
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(12_000)
            .setReadTimeoutMs(18_000)

        val renderersFactory = object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean,
            ): AudioSink {
                return DefaultAudioSink.Builder(context)
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .setAudioProcessors(arrayOf(spectrumProcessor))
                    .build()
            }
        }

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs = */ 15_000,
                /* maxBufferMs = */ 50_000,
                /* bufferForPlaybackMs = */ 1_500,
                /* bufferForPlaybackAfterRebufferMs = */ 3_000,
            )
            .build()

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        player = ExoPlayer.Builder(this, renderersFactory)
            .setMediaSourceFactory(DefaultMediaSourceFactory(httpDataSourceFactory))
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()

        player.addListener(playerListener)
        player.setMediaItem(buildMediaItem(activeStreamUrl, RadioConstants.STATION_DEFAULT_SHOW))

        val sessionActivityIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivityIntent)
            .build()

        val notificationProvider = DefaultMediaNotificationProvider.Builder(this)
            .setChannelId(CHANNEL_ID)
            .setNotificationId(NOTIFICATION_ID)
            .build()
            .apply {
                setSmallIcon(R.drawable.ic_notification_radio)
            }
        setMediaNotificationProvider(notificationProvider)

        // Decode lock-screen artwork once off the main thread.
        serviceScope.launch {
            val bytes = withContext(Dispatchers.IO) { loadStationArtworkBytes() }
            coverArtworkBytes = bytes
            if (bytes != null) {
                updateCurrentMediaMetadata(
                    title = PlaybackStateHub.state.value.programTitle,
                    subtitle = PlaybackStateHub.state.value.programSubtitle,
                )
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        intent?.let { handleActionIntent(it) }
        return START_STICKY
    }

    private fun handleActionIntent(intent: Intent) {
        when (intent.action) {
            RadioConstants.ACTION_START_PLAY -> {
                intent.getStringExtra(RadioConstants.EXTRA_URL)?.takeIf { it.isNotBlank() }?.let { url ->
                    if (url != primaryStreamUrl) {
                        primaryStreamUrl = url
                        activeStreamUrl = url
                        hasTriedFallback = false
                    }
                }
                if (intent.hasExtra(RadioConstants.EXTRA_USE_FALLBACK)) {
                    autoFallbackRelay = intent.getBooleanExtra(RadioConstants.EXTRA_USE_FALLBACK, true)
                }
                if (intent.hasExtra(RadioConstants.EXTRA_AUTO_RECONNECT)) {
                    autoReconnect = intent.getBooleanExtra(RadioConstants.EXTRA_AUTO_RECONNECT, true)
                }
                if (intent.hasExtra(RadioConstants.EXTRA_SMOOTH_FADEOUT)) {
                    smoothSleepFadeOut = intent.getBooleanExtra(RadioConstants.EXTRA_SMOOTH_FADEOUT, true)
                }
                if (intent.hasExtra(RadioConstants.EXTRA_SENSITIVITY)) {
                    spectrumProcessor.sensitivity = intent.getFloatExtra(RadioConstants.EXTRA_SENSITIVITY, 1.25f)
                }
                startLivePlayback(resetToPrimary = false)
            }

            RadioConstants.ACTION_STOP_PLAY -> {
                reconnectJob?.cancel()
                player.pause()
                player.volume = effectiveVolume()
                PlaybackStateHub.resetSpectrum()
                PlaybackStateHub.update {
                    it.copy(
                        status = PlaybackStatus.PAUSED,
                        isPlaying = false,
                        errorMessage = null,
                    )
                }
            }

            RadioConstants.ACTION_RELOAD_STREAM -> {
                val url = intent.getStringExtra(RadioConstants.EXTRA_URL)
                if (!url.isNullOrBlank()) {
                    primaryStreamUrl = url
                }
                autoFallbackRelay = intent.getBooleanExtra(RadioConstants.EXTRA_USE_FALLBACK, autoFallbackRelay)
                autoReconnect = intent.getBooleanExtra(RadioConstants.EXTRA_AUTO_RECONNECT, autoReconnect)
                smoothSleepFadeOut = intent.getBooleanExtra(RadioConstants.EXTRA_SMOOTH_FADEOUT, smoothSleepFadeOut)
                if (intent.hasExtra(RadioConstants.EXTRA_SENSITIVITY)) {
                    spectrumProcessor.sensitivity = intent.getFloatExtra(RadioConstants.EXTRA_SENSITIVITY, 1.25f)
                }
                hasTriedFallback = false
                reconnectAttempts = 0
                startLivePlayback(resetToPrimary = true)
            }

            RadioConstants.ACTION_SET_SLEEP_TIMER -> {
                val minutes = intent.getIntExtra(RadioConstants.EXTRA_MINUTES, 30).coerceIn(1, 240)
                if (intent.hasExtra(RadioConstants.EXTRA_SMOOTH_FADEOUT)) {
                    smoothSleepFadeOut = intent.getBooleanExtra(RadioConstants.EXTRA_SMOOTH_FADEOUT, true)
                }
                startSleepTimer(minutes)
            }

            RadioConstants.ACTION_EXTEND_SLEEP_TIMER -> {
                val addMinutes = intent.getIntExtra(RadioConstants.EXTRA_MINUTES, 5).coerceIn(1, 60)
                extendSleepTimer(addMinutes)
            }

            RadioConstants.ACTION_CANCEL_SLEEP_TIMER -> {
                cancelSleepTimer(restoreVolume = true)
            }
        }
    }

    fun updateSensitivity(sensitivity: Float) {
        spectrumProcessor.sensitivity = sensitivity.coerceIn(0.6f, 2.2f)
    }

    fun setVolumeLevel(volume: Float) {
        userTargetVolume = volume.coerceIn(0f, 1f)
        if (userTargetVolume > 0f && isMuted) {
            isMuted = false
        }
        player.volume = effectiveVolume()
        PlaybackStateHub.update { it.copy(volume = userTargetVolume, isMuted = isMuted) }
    }

    fun toggleMute() {
        isMuted = !isMuted
        player.volume = effectiveVolume()
        PlaybackStateHub.update { it.copy(isMuted = isMuted) }
    }

    private fun effectiveVolume(): Float = if (isMuted) 0f else userTargetVolume

    private fun startLivePlayback(resetToPrimary: Boolean) {
        stoppedBySleepTimer = false
        reconnectJob?.cancel()
        if (resetToPrimary) {
            activeStreamUrl = primaryStreamUrl
            hasTriedFallback = false
        }
        player.volume = effectiveVolume()
        PlaybackStateHub.update {
            it.copy(
                status = PlaybackStatus.CONNECTING,
                activeStreamUrl = activeStreamUrl,
                errorMessage = null,
                audioInfo = it.audioInfo.copy(usingRelayFallback = activeStreamUrl == RadioConstants.RELAY_FALLBACK_URL),
            )
        }
        val title = PlaybackStateHub.state.value.programTitle
        player.setMediaItem(buildMediaItem(activeStreamUrl, title))
        player.prepare()
        player.playWhenReady = true
    }

    private fun startSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        lastSelectedTimerMinutes = minutes
        sleepTotalSeconds = minutes * 60L
        sleepEndElapsedMs = SystemClock.elapsedRealtime() + sleepTotalSeconds * 1000L

        PlaybackStateHub.update {
            it.copy(
                sleepTimer = SleepTimerState(
                    isActive = true,
                    remainingSeconds = sleepTotalSeconds,
                    totalSeconds = sleepTotalSeconds,
                    lastSelectedMinutes = minutes,
                )
            )
        }

        sleepTimerJob = serviceScope.launch {
            while (isActive) {
                val remainingMs = sleepEndElapsedMs - SystemClock.elapsedRealtime()
                if (remainingMs <= 0L) {
                    onSleepTimerExpired()
                    break
                }
                val remainingSec = (remainingMs + 999L) / 1000L
                PlaybackStateHub.update {
                    it.copy(
                        sleepTimer = SleepTimerState(
                            isActive = true,
                            remainingSeconds = remainingSec,
                            totalSeconds = sleepTotalSeconds,
                            lastSelectedMinutes = lastSelectedTimerMinutes,
                        )
                    )
                }

                // Smooth 3-second fade-out just before stopping.
                if (smoothSleepFadeOut && remainingMs <= 3_000L && player.isPlaying) {
                    val fadeFraction = (remainingMs / 3_000f).coerceIn(0f, 1f)
                    player.volume = effectiveVolume() * fadeFraction
                }

                val delayMs = if (remainingMs <= 3_500L) 100L else 500L
                delay(delayMs)
            }
        }
    }

    private fun extendSleepTimer(addMinutes: Int) {
        if (sleepTimerJob?.isActive != true) {
            startSleepTimer(addMinutes)
            return
        }
        val addedMs = addMinutes * 60L * 1000L
        sleepEndElapsedMs += addedMs
        sleepTotalSeconds += addMinutes * 60L
        player.volume = effectiveVolume()
        val remainingSec = ((sleepEndElapsedMs - SystemClock.elapsedRealtime()).coerceAtLeast(0L) + 999L) / 1000L
        PlaybackStateHub.update {
            it.copy(
                sleepTimer = SleepTimerState(
                    isActive = true,
                    remainingSeconds = remainingSec,
                    totalSeconds = sleepTotalSeconds,
                    lastSelectedMinutes = lastSelectedTimerMinutes,
                )
            )
        }
    }

    private fun cancelSleepTimer(restoreVolume: Boolean) {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        sleepEndElapsedMs = 0L
        sleepTotalSeconds = 0L
        if (restoreVolume) {
            player.volume = effectiveVolume()
        }
        PlaybackStateHub.update {
            it.copy(
                sleepTimer = SleepTimerState(
                    isActive = false,
                    remainingSeconds = 0L,
                    totalSeconds = 0L,
                    lastSelectedMinutes = lastSelectedTimerMinutes,
                )
            )
        }
    }

    private fun onSleepTimerExpired() {
        stoppedBySleepTimer = true
        sleepTimerJob = null
        sleepEndElapsedMs = 0L
        sleepTotalSeconds = 0L
        reconnectJob?.cancel()
        player.pause()
        player.stop()
        // Restore user target volume so the next play starts cleanly at normal level.
        player.volume = effectiveVolume()
        PlaybackStateHub.resetSpectrum()
        PlaybackStateHub.update {
            it.copy(
                status = PlaybackStatus.TIMER_STOPPED,
                isPlaying = false,
                errorMessage = null,
                sleepTimer = SleepTimerState(
                    isActive = false,
                    remainingSeconds = 0L,
                    totalSeconds = 0L,
                    lastSelectedMinutes = lastSelectedTimerMinutes,
                ),
            )
        }
    }

    private fun startSessionCounter() {
        if (sessionTimerJob?.isActive == true) return
        sessionTimerJob = serviceScope.launch {
            while (isActive && player.isPlaying) {
                delay(1_000L)
                PlaybackStateHub.update { it.copy(sessionSeconds = it.sessionSeconds + 1L) }
            }
        }
    }

    private fun stopSessionCounter() {
        sessionTimerJob?.cancel()
        sessionTimerJob = null
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (isPlaying) {
                reconnectAttempts = 0
                stoppedBySleepTimer = false
                startSessionCounter()
                extractAudioFormat(player.audioFormat)
                PlaybackStateHub.update {
                    it.copy(
                        status = PlaybackStatus.LIVE,
                        isPlaying = true,
                        errorMessage = null,
                        activeStreamUrl = activeStreamUrl,
                    )
                }
            } else {
                stopSessionCounter()
                val nextStatus = when {
                    stoppedBySleepTimer -> PlaybackStatus.TIMER_STOPPED
                    player.playbackState == Player.STATE_BUFFERING && player.playWhenReady -> PlaybackStatus.CONNECTING
                    player.playerError != null -> PlaybackStatus.ERROR
                    else -> PlaybackStatus.PAUSED
                }
                if (nextStatus != PlaybackStatus.LIVE) {
                    PlaybackStateHub.resetSpectrum()
                }
                PlaybackStateHub.update {
                    it.copy(
                        status = nextStatus,
                        isPlaying = false,
                    )
                }
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            when (playbackState) {
                Player.STATE_BUFFERING -> {
                    if (player.playWhenReady) {
                        PlaybackStateHub.update { it.copy(status = PlaybackStatus.CONNECTING) }
                    }
                }
                Player.STATE_READY -> {
                    extractAudioFormat(player.audioFormat)
                    if (player.isPlaying) {
                        PlaybackStateHub.update {
                            it.copy(status = PlaybackStatus.LIVE, isPlaying = true, errorMessage = null)
                        }
                    }
                }
                Player.STATE_IDLE, Player.STATE_ENDED -> {
                    stopSessionCounter()
                    PlaybackStateHub.resetSpectrum()
                }
            }
        }

        override fun onMetadata(metadata: Metadata) {
            for (i in 0 until metadata.length()) {
                when (val entry = metadata.get(i)) {
                    is IcyInfo -> {
                        val rawTitle = entry.title?.trim().orEmpty()
                        if (rawTitle.isNotEmpty()) {
                            val (trackTitle, artist) = parseIcyTitle(rawTitle)
                            PlaybackStateHub.update {
                                it.copy(
                                    programTitle = trackTitle,
                                    programSubtitle = artist,
                                )
                            }
                            updateCurrentMediaMetadata(trackTitle, artist)
                        }
                    }
                    is IcyHeaders -> {
                        val kbps = if (entry.bitrate > 0) entry.bitrate / 1000 else 0
                        if (kbps > 0) {
                            PlaybackStateHub.update {
                                it.copy(audioInfo = it.audioInfo.copy(bitrateKbps = kbps))
                            }
                        }
                    }
                }
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            stopSessionCounter()
            PlaybackStateHub.resetSpectrum()

            // Automatic seamless failover when a short-lived signed SurferNetwork token expires.
            if (autoFallbackRelay &&
                !hasTriedFallback &&
                activeStreamUrl != RadioConstants.RELAY_FALLBACK_URL
            ) {
                hasTriedFallback = true
                activeStreamUrl = RadioConstants.RELAY_FALLBACK_URL
                PlaybackStateHub.update {
                    it.copy(
                        status = PlaybackStatus.CONNECTING,
                        activeStreamUrl = activeStreamUrl,
                        errorMessage = null,
                        audioInfo = it.audioInfo.copy(usingRelayFallback = true),
                    )
                }
                player.setMediaItem(buildMediaItem(activeStreamUrl, PlaybackStateHub.state.value.programTitle))
                player.prepare()
                player.playWhenReady = true
                return
            }

            if (autoReconnect && reconnectAttempts < 4) {
                reconnectAttempts++
                val backoffMs = min(8_000L, 1_500L * reconnectAttempts)
                PlaybackStateHub.update {
                    it.copy(
                        status = PlaybackStatus.CONNECTING,
                        errorMessage = "Reconnecting ($reconnectAttempts/4)...",
                    )
                }
                reconnectJob?.cancel()
                reconnectJob = serviceScope.launch {
                    delay(backoffMs)
                    if (isActive) {
                        player.setMediaItem(buildMediaItem(activeStreamUrl, PlaybackStateHub.state.value.programTitle))
                        player.prepare()
                        player.playWhenReady = true
                    }
                }
                return
            }

            PlaybackStateHub.update {
                it.copy(
                    status = PlaybackStatus.ERROR,
                    isPlaying = false,
                    errorMessage = "Unable to reach stream right now. Tap play to retry or update stream URL in Studio settings.",
                )
            }
        }
    }

    private fun extractAudioFormat(format: Format?) {
        if (format == null) return
        val codecName = when (format.sampleMimeType) {
            "audio/mp4a-latm", "audio/aac" -> "AAC"
            "audio/mpeg" -> "MP3"
            "audio/opus" -> "Opus"
            "audio/ogg", "audio/vorbis" -> "Ogg"
            else -> format.sampleMimeType?.substringAfter("/")?.uppercase() ?: "AAC / MP3"
        }
        val current = PlaybackStateHub.state.value.audioInfo
        val bitrate = if (format.bitrate > 0) format.bitrate / 1000 else current.bitrateKbps
        val sampleRate = if (format.sampleRate > 0) format.sampleRate else current.sampleRateHz
        val channels = if (format.channelCount > 0) format.channelCount else current.channelCount
        PlaybackStateHub.update {
            it.copy(
                audioInfo = StreamAudioInfo(
                    codec = codecName,
                    bitrateKbps = bitrate,
                    sampleRateHz = sampleRate,
                    channelCount = channels,
                    usingRelayFallback = activeStreamUrl == RadioConstants.RELAY_FALLBACK_URL,
                )
            )
        }
    }

    private fun parseIcyTitle(raw: String): Pair<String, String> {
        val cleaned = raw.replace(Regex("\\s+"), " ").trim()
        val separators = listOf(" - ", " – ", " | ")
        for (sep in separators) {
            val idx = cleaned.indexOf(sep)
            if (idx > 0 && idx < cleaned.length - sep.length) {
                val left = cleaned.substring(0, idx).trim()
                val right = cleaned.substring(idx + sep.length).trim()
                if (left.isNotEmpty() && right.isNotEmpty()) {
                    return right to "$left • Voice of Arewa"
                }
            }
        }
        return cleaned to RadioConstants.STATION_DEFAULT_ARTIST
    }

    private fun buildMediaItem(url: String, title: String): MediaItem {
        val metadata = buildMediaMetadata(title, PlaybackStateHub.state.value.programSubtitle)
        return MediaItem.Builder()
            .setMediaId("voa_live_stream")
            .setUri(Uri.parse(url))
            .setMediaMetadata(metadata)
            .build()
    }

    private fun buildMediaMetadata(title: String, subtitle: String): MediaMetadata {
        val builder = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(RadioConstants.STATION_TITLE)
            .setAlbumTitle(subtitle)
            .setDisplayTitle(title)
            .setSubtitle(subtitle)
            .setIsBrowsable(false)
            .setIsPlayable(true)
        coverArtworkBytes?.let { bytes ->
            builder.setArtworkData(bytes, MediaMetadata.PICTURE_TYPE_FRONT_COVER)
        }
        return builder.build()
    }

    private fun updateCurrentMediaMetadata(title: String, subtitle: String) {
        val current = player.currentMediaItem ?: return
        val updated = current.buildUpon()
            .setMediaMetadata(buildMediaMetadata(title, subtitle))
            .build()
        player.replaceMediaItem(player.currentMediaItemIndex, updated)
    }

    private fun loadStationArtworkBytes(): ByteArray? {
        return try {
            val options = BitmapFactory.Options().apply { inSampleSize = 2 }
            val bitmap = BitmapFactory.decodeResource(resources, R.drawable.img_voa_logo, options)
                ?: return null
            val stream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 88, stream)
            bitmap.recycle()
            stream.toByteArray()
        } catch (_: Exception) {
            null
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = getString(R.string.notification_channel_description)
                setShowBadge(false)
            }
            manager.createNotificationChannel(channel)
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        val currentPlayer = mediaSession?.player
        if (currentPlayer == null || !currentPlayer.playWhenReady || !currentPlayer.isPlaying) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        cancelSleepTimer(restoreVolume = false)
        stopSessionCounter()
        reconnectJob?.cancel()
        serviceScope.cancel()
        mediaSession?.run {
            player.removeListener(playerListener)
            player.release()
            release()
            mediaSession = null
        }
        PlaybackStateHub.resetSpectrum()
        super.onDestroy()
    }
}
