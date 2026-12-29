package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.RadioConstants
import com.example.model.RadioPreferences
import com.example.model.VisualizerStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.voaDataStore: DataStore<Preferences> by preferencesDataStore(name = "voa_radio_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val STREAM_URL = stringPreferencesKey("stream_url")
        val AUTO_FALLBACK = booleanPreferencesKey("auto_fallback_relay")
        val AUTO_RECONNECT = booleanPreferencesKey("auto_reconnect")
        val SMOOTH_FADEOUT = booleanPreferencesKey("smooth_sleep_fadeout")
        val VISUALIZER_STYLE = stringPreferencesKey("visualizer_style")
        val VISUALIZER_SENSITIVITY = floatPreferencesKey("visualizer_sensitivity")
        val AMBIENT_DIM = booleanPreferencesKey("ambient_dim_mode")
        val LAST_SLEEP_MINUTES = intPreferencesKey("last_sleep_minutes")
    }

    val preferences: Flow<RadioPreferences> = context.voaDataStore.data.map { prefs ->
        RadioPreferences(
            streamUrl = prefs[Keys.STREAM_URL] ?: RadioConstants.DEFAULT_STREAM_URL,
            autoFallbackRelay = prefs[Keys.AUTO_FALLBACK] ?: true,
            autoReconnect = prefs[Keys.AUTO_RECONNECT] ?: true,
            smoothSleepFadeOut = prefs[Keys.SMOOTH_FADEOUT] ?: true,
            visualizerStyle = VisualizerStyle.fromId(prefs[Keys.VISUALIZER_STYLE]),
            visualizerSensitivity = (prefs[Keys.VISUALIZER_SENSITIVITY] ?: 1.25f).coerceIn(0.6f, 2.2f),
            ambientDimMode = prefs[Keys.AMBIENT_DIM] ?: false,
            lastSleepMinutes = (prefs[Keys.LAST_SLEEP_MINUTES] ?: 30).coerceIn(5, 180),
        )
    }

    suspend fun setStreamUrl(url: String) {
        context.voaDataStore.edit { it[Keys.STREAM_URL] = url.trim() }
    }

    suspend fun setAutoFallbackRelay(enabled: Boolean) {
        context.voaDataStore.edit { it[Keys.AUTO_FALLBACK] = enabled }
    }

    suspend fun setAutoReconnect(enabled: Boolean) {
        context.voaDataStore.edit { it[Keys.AUTO_RECONNECT] = enabled }
    }

    suspend fun setSmoothSleepFadeOut(enabled: Boolean) {
        context.voaDataStore.edit { it[Keys.SMOOTH_FADEOUT] = enabled }
    }

    suspend fun setVisualizerStyle(style: VisualizerStyle) {
        context.voaDataStore.edit { it[Keys.VISUALIZER_STYLE] = style.id }
    }

    suspend fun setVisualizerSensitivity(sensitivity: Float) {
        context.voaDataStore.edit { it[Keys.VISUALIZER_SENSITIVITY] = sensitivity.coerceIn(0.6f, 2.2f) }
    }

    suspend fun setAmbientDimMode(enabled: Boolean) {
        context.voaDataStore.edit { it[Keys.AMBIENT_DIM] = enabled }
    }

    suspend fun setLastSleepMinutes(minutes: Int) {
        context.voaDataStore.edit { it[Keys.LAST_SLEEP_MINUTES] = minutes.coerceIn(5, 180) }
    }
}
